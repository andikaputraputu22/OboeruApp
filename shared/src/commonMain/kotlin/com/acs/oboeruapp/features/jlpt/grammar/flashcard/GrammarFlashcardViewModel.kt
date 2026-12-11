package com.acs.oboeruapp.features.jlpt.grammar.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.SrsCalculator
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.core.domain.srs.SrsState
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.grammar.flashcard.ui.GrammarFlashcardUiState
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GrammarFlashcardViewModel(
    private val unitId: String,
    private val grammarRepository: GrammarRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _sessionState = MutableStateFlow(GrammarFlashcardUiState())

    val uiState: StateFlow<GrammarFlashcardUiState> = combine(
        _sessionState,
        studyPreferencesStore.showFurigana,
    ) { session, showFurigana ->
        session.copy(showFurigana = showFurigana)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GrammarFlashcardUiState(),
    )

    private var queue: ArrayDeque<GrammarItemWithProgress> = ArrayDeque()
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private val isProcessingRating = MutableStateFlow(false)

    init {
        loadSession(filter = GrammarFlashcardFilter.ALL)
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onFilterSelected(filter: GrammarFlashcardFilter) {
        if (isProcessingRating.value) return
        val current = _sessionState.value
        if (current.selectedFilter == filter && !current.isSessionComplete) return
        loadSession(filter = filter)
    }

    fun onFlipCard() {
        val current = _sessionState.value
        if (
            isProcessingRating.value ||
            loadJob?.isActive == true ||
            current.isLoading ||
            current.isSessionComplete ||
            current.isEmptyFilter ||
            current.currentCard == null
        ) return
        _sessionState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun onRateCard(rating: SrsRating) {
        val state = _sessionState.value
        val activeCard = state.currentCard ?: return
        if (loadJob?.isActive == true || state.isLoading || state.isSessionComplete || !state.isFlipped) return
        if (!isProcessingRating.compareAndSet(expect = false, update = true)) return

        val capturedGeneration = sessionLoadGeneration
        _sessionState.update { it.copy(isSubmittingRating = true) }

        viewModelScope.launch {
            try {
                progressRepository.recordReview(
                    itemType = StudyItemType.GRAMMAR,
                    itemId = activeCard.item.id,
                    rating = rating,
                )

                val passedCard = rating != SrsRating.AGAIN
                if (passedCard) {
                    deckRepository.incrementDailyActivity(
                        topic = DeckTopic.N5_GRAMMAR,
                        activityType = DeckActivityType.FLASHCARD,
                        delta = 1,
                    )
                }

                // Ignore stale completion if user switched filter or restarted mid-write.
                if (capturedGeneration != sessionLoadGeneration) return@launch

                if (queue.isNotEmpty()) {
                    queue.removeFirst()
                }

                if (!passedCard) {
                    val updatedSrs = SrsCalculator.calculateNext(
                        current = SrsState(
                            status = activeCard.status,
                            srsStage = activeCard.srsStage,
                            nextReviewAt = activeCard.nextReviewAt,
                            correctCount = activeCard.correctCount,
                            wrongCount = activeCard.wrongCount,
                        ),
                        rating = SrsRating.AGAIN,
                        nowEpochMillis = timeProvider.nowEpochMillis(),
                    )
                    val updatedCard = activeCard.copy(
                        status = updatedSrs.status,
                        srsStage = updatedSrs.srsStage,
                        nextReviewAt = updatedSrs.nextReviewAt,
                        correctCount = updatedSrs.correctCount,
                        wrongCount = updatedSrs.wrongCount,
                    )
                    val requeued = GrammarFlashcardQueueBuilder.requeueAfterAgain(
                        remainingQueue = queue.toList(),
                        missedCard = updatedCard,
                    )
                    queue = ArrayDeque(requeued)
                }

                val nextCard = queue.firstOrNull()
                transitionCounter++

                _sessionState.update { current ->
                    current.copy(
                        currentCard = nextCard,
                        cardTransitionKey = transitionCounter,
                        isFlipped = false,
                        isSubmittingRating = false,
                        intervalHints = nextCard?.let { GrammarFlashcardQueueBuilder.intervalHintsFor(it) },
                        completedCards = if (passedCard) current.completedCards + 1 else current.completedCards,
                        againCount = if (rating == SrsRating.AGAIN) current.againCount + 1 else current.againCount,
                        goodCount = if (rating == SrsRating.GOOD) current.goodCount + 1 else current.goodCount,
                        easyCount = if (rating == SrsRating.EASY) current.easyCount + 1 else current.easyCount,
                        isSessionComplete = nextCard == null,
                    )
                }
            } finally {
                isProcessingRating.value = false
                if (capturedGeneration == sessionLoadGeneration) {
                    _sessionState.update { it.copy(isSubmittingRating = false) }
                }
            }
        }
    }

    fun onRestartSession() {
        if (isProcessingRating.value) return
        loadSession(filter = _sessionState.value.selectedFilter)
    }

    private fun loadSession(filter: GrammarFlashcardFilter) {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        val isInitialColdLoad = _sessionState.value.unit == null && _sessionState.value.currentCard == null
        _sessionState.update {
            it.copy(
                isLoading = isInitialColdLoad,
                selectedFilter = filter,
                isFlipped = false,
                isSubmittingRating = false,
                isSessionComplete = false,
                isEmptyFilter = false,
            )
        }

        loadJob = viewModelScope.launch {
            val unit = grammarRepository.observeUnit(unitId).first()
            val allItems = grammarRepository.getItemsByUnit(unitId)
            if (generation != sessionLoadGeneration) return@launch

            val nowMillis = timeProvider.nowEpochMillis()
            val counts = GrammarFlashcardQueueBuilder.countByFilter(
                items = allItems,
                nowEpochMillis = nowMillis,
            )
            val builtQueue = GrammarFlashcardQueueBuilder.buildQueue(
                items = allItems,
                filter = filter,
                nowEpochMillis = nowMillis,
            )

            queue = ArrayDeque(builtQueue)
            val firstCard = queue.firstOrNull()
            transitionCounter++

            _sessionState.value = GrammarFlashcardUiState(
                isLoading = false,
                unit = unit,
                selectedFilter = filter,
                filterCounts = counts,
                currentCard = firstCard,
                cardTransitionKey = transitionCounter,
                isFlipped = false,
                isSubmittingRating = false,
                intervalHints = firstCard?.let { GrammarFlashcardQueueBuilder.intervalHintsFor(it) },
                completedCards = 0,
                totalCards = builtQueue.size,
                againCount = 0,
                goodCount = 0,
                easyCount = 0,
                isSessionComplete = false,
                isEmptyFilter = firstCard == null,
            )
        }
    }
}
