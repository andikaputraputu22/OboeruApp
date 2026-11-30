package com.acs.oboeruapp.features.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.domain.srs.SrsCalculator
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.core.domain.srs.SrsState
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.review.ui.ReviewUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReviewViewModel(
    private val blockId: String?,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private var queue: ArrayDeque<KanaItemWithProgress> = ArrayDeque()
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private val isProcessingRating = MutableStateFlow(false)

    init {
        loadDueItems()
    }

    fun onRefreshDueItems() {
        if (isProcessingRating.value) return
        loadDueItems()
    }

    fun onFlipCard() {
        val current = _uiState.value
        if (current.isLoading || current.isAllCaughtUp || current.isSessionComplete || current.currentCard == null) {
            return
        }
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun onRateCard(rating: SrsRating) {
        val state = _uiState.value
        val activeCard = state.currentCard ?: return
        if (state.isLoading || state.isAllCaughtUp || state.isSessionComplete || !state.isFlipped) return
        if (!isProcessingRating.compareAndSet(expect = false, update = true)) return

        val capturedGeneration = sessionLoadGeneration
        _uiState.update { it.copy(isSubmittingRating = true) }

        viewModelScope.launch {
            try {
                progressRepository.recordReview(
                    itemType = StudyItemType.KANA,
                    itemId = activeCard.item.id,
                    rating = rating,
                )

                val passedCard = rating != SrsRating.AGAIN
                if (passedCard && blockId != null) {
                    deckRepository.incrementDailyLog(blockId = blockId, delta = 1)
                }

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
                    val requeued = ReviewQueueBuilder.requeueAfterAgain(
                        remainingQueue = queue.toList(),
                        missedCard = updatedCard,
                    )
                    queue = ArrayDeque(requeued)
                }

                val nextCard = queue.firstOrNull()
                transitionCounter++

                _uiState.update { current ->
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
                    _uiState.update { it.copy(isSubmittingRating = false) }
                }
            }
        }
    }

    private fun loadDueItems() {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = true,
                isFlipped = false,
                isSubmittingRating = false,
                isAllCaughtUp = false,
                isSessionComplete = false,
            )
        }

        loadJob = viewModelScope.launch {
            val dueItems = progressRepository.getDueKanaItems()
            if (generation != sessionLoadGeneration) return@launch

            val builtQueue = ReviewQueueBuilder.buildDueQueue(dueItems = dueItems)
            queue = ArrayDeque(builtQueue)
            val firstCard = queue.firstOrNull()
            transitionCounter++

            _uiState.value = ReviewUiState(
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
