package com.acs.oboeruapp.features.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.SrsCalculator
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import com.acs.oboeruapp.features.review.ui.ReviewUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReviewViewModel(
    private val blockId: String?,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _sessionState = MutableStateFlow(ReviewUiState())

    val uiState: StateFlow<ReviewUiState> = combine(
        _sessionState,
        studyPreferencesStore.showFurigana,
    ) { session, showFurigana ->
        session.copy(showFurigana = showFurigana)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReviewUiState(),
    )

    private var queue: ArrayDeque<ReviewCard> = ArrayDeque()
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private val isProcessingRating = MutableStateFlow(false)

    init {
        loadDueItems()
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onRefreshDueItems() {
        if (isProcessingRating.value) return
        loadDueItems()
    }

    fun onFlipCard() {
        val current = _sessionState.value
        if (
            isProcessingRating.value ||
            loadJob?.isActive == true ||
            current.isLoading ||
            current.isAllCaughtUp ||
            current.isSessionComplete ||
            current.currentCard == null
        ) {
            return
        }
        _sessionState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun onRateCard(rating: SrsRating) {
        val state = _sessionState.value
        val activeCard = state.currentCard ?: return
        if (
            loadJob?.isActive == true ||
            state.isLoading ||
            state.isAllCaughtUp ||
            state.isSessionComplete ||
            !state.isFlipped
        ) return
        if (!isProcessingRating.compareAndSet(expect = false, update = true)) return

        val capturedGeneration = sessionLoadGeneration
        _sessionState.update { it.copy(isSubmittingRating = true) }

        viewModelScope.launch {
            try {
                progressRepository.recordReview(
                    itemType = activeCard.itemType,
                    itemId = activeCard.itemId,
                    rating = rating,
                )

                val passedCard = rating != SrsRating.AGAIN
                if (passedCard) {
                    deckRepository.incrementDailyActivity(
                        topic = DeckTopic.ALL_REVIEW,
                        activityType = DeckActivityType.REVIEW,
                        blockId = blockId,
                        delta = 1,
                    )
                }

                if (capturedGeneration != sessionLoadGeneration) return@launch

                if (queue.isNotEmpty()) {
                    queue.removeFirst()
                }

                if (!passedCard) {
                    val updatedSrs = SrsCalculator.calculateNext(
                        current = activeCard.srsState,
                        rating = SrsRating.AGAIN,
                        nowEpochMillis = timeProvider.nowEpochMillis(),
                    )
                    val updatedCard = activeCard.withUpdatedSrs(updatedSrs)
                    val requeued = ReviewQueueBuilder.requeueAfterAgain(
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
                        intervalHints = nextCard?.let { ReviewQueueBuilder.intervalHintsFor(it) },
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

    private fun loadDueItems() {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        _sessionState.update {
            it.copy(
                isLoading = true,
                isFlipped = false,
                isSubmittingRating = false,
                isAllCaughtUp = false,
                isSessionComplete = false,
            )
        }

        loadJob = viewModelScope.launch {
            val dueCards = progressRepository.getDueReviewCards()
            if (generation != sessionLoadGeneration) return@launch

            val builtQueue = ReviewQueueBuilder.buildDueQueue(dueItems = dueCards)
            queue = ArrayDeque(builtQueue)
            val firstCard = queue.firstOrNull()
            transitionCounter++

            _sessionState.value = ReviewUiState(
                isLoading = false,
                currentCard = firstCard,
                cardTransitionKey = transitionCounter,
                isFlipped = false,
                isSubmittingRating = false,
                intervalHints = firstCard?.let { ReviewQueueBuilder.intervalHintsFor(it) },
                completedCards = 0,
                totalDueCards = builtQueue.size,
                againCount = 0,
                goodCount = 0,
                easyCount = 0,
                isAllCaughtUp = firstCard == null,
                isSessionComplete = false,
            )
        }
    }
}
