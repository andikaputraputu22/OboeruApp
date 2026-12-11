package com.acs.oboeruapp.features.jlpt.kanji.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.KanjiQuizUiState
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

class KanjiQuizViewModel(
    private val unitId: String,
    private val kanjiRepository: KanjiRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val _sessionState = MutableStateFlow(KanjiQuizUiState())

    val uiState: StateFlow<KanjiQuizUiState> = combine(
        _sessionState,
        studyPreferencesStore.showFurigana,
    ) { session, showFurigana ->
        session.copy(showFurigana = showFurigana)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanjiQuizUiState(),
    )

    private var questions: List<KanjiQuizQuestion> = emptyList()
    private var currentIndex: Int = 0
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private var pendingWriteJob: Job? = null
    private var cachedUnitItems: List<KanjiItemWithProgress> = emptyList()

    init {
        loadSession(direction = KanjiQuizDirection.KANJI_TO_MEANING)
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onDirectionSelected(direction: KanjiQuizDirection) {
        val current = _sessionState.value
        if (current.direction == direction && !current.isSessionComplete && !current.isMissedReviewMode) return
        loadSession(direction = direction)
    }

    fun onOptionSelected(option: KanjiQuizOption) {
        val state = _sessionState.value
        val question = state.currentQuestion ?: return
        if (loadJob?.isActive == true || state.isLoading || state.isSessionComplete || state.selectedOptionId != null) return

        val isCorrect = option.isCorrect
        val correctLabel = KanjiQuizGenerator.correctLabelFor(question.target, question.direction)

        _sessionState.update { current ->
            current.copy(
                selectedOptionId = option.itemId,
                completedCount = current.completedCount + 1,
                correctCount = if (isCorrect) current.correctCount + 1 else current.correctCount,
                missedItems = if (isCorrect) {
                    current.missedItems
                } else {
                    current.missedItems + KanjiQuizMissedItem(
                        target = question.target,
                        chosenLabel = option.primaryLabel,
                        correctLabel = correctLabel,
                    )
                },
            )
        }

        val previousWrite = pendingWriteJob
        pendingWriteJob = viewModelScope.launch {
            previousWrite?.join()
            progressRepository.recordReview(
                itemType = StudyItemType.KANJI,
                itemId = question.target.item.id,
                rating = if (isCorrect) SrsRating.GOOD else SrsRating.AGAIN,
            )
            deckRepository.incrementDailyActivity(
                topic = DeckTopic.N5_KANJI,
                activityType = DeckActivityType.QUIZ,
                delta = 1,
            )
        }
    }

    fun onNextQuestion() {
        val state = _sessionState.value
        if (loadJob?.isActive == true || state.isLoading || state.isSessionComplete || state.selectedOptionId == null) return

        val nextIndex = currentIndex + 1
        if (nextIndex >= questions.size) {
            _sessionState.update {
                it.copy(
                    currentQuestion = null,
                    selectedOptionId = null,
                    isSessionComplete = true,
                )
            }
            return
        }

        currentIndex = nextIndex
        transitionCounter++
        val nextQuestion = questions[nextIndex]

        _sessionState.update {
            it.copy(
                currentQuestion = nextQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = nextIndex == questions.lastIndex,
            )
        }
    }

    fun onPracticeMissed() {
        val state = _sessionState.value
        val missedTargets = state.missedItems
            .map { it.target }
            .distinctBy { it.item.id }
        if (missedTargets.isEmpty()) return

        val currentDirection = state.direction
        val currentUnit = state.unit
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val pool = cachedUnitItems.ifEmpty {
                kanjiRepository.getItemsByUnit(unitId).also { cachedUnitItems = it }
            }
            if (generation != sessionLoadGeneration) return@launch

            val builtQuestions = KanjiQuizGenerator.buildQuestionsForTargets(
                targets = missedTargets.shuffled(),
                primaryDistractorPool = pool,
                direction = currentDirection,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            _sessionState.value = KanjiQuizUiState(
                isLoading = false,
                unit = currentUnit,
                direction = currentDirection,
                isMissedReviewMode = true,
                currentQuestion = firstQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = questions.size <= 1,
                completedCount = 0,
                totalCount = questions.size,
                correctCount = 0,
                missedItems = emptyList(),
                isSessionComplete = false,
                isEmptyUnit = firstQuestion == null,
            )
        }
    }

    fun onRestartSession() {
        loadSession(direction = _sessionState.value.direction)
    }

    private fun loadSession(direction: KanjiQuizDirection) {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        val isInitialColdLoad = _sessionState.value.unit == null && _sessionState.value.currentQuestion == null
        _sessionState.update {
            it.copy(
                isLoading = isInitialColdLoad,
                direction = direction,
                isMissedReviewMode = false,
                selectedOptionId = null,
                isSessionComplete = false,
                isEmptyUnit = false,
            )
        }

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val unit = kanjiRepository.observeUnit(unitId).first()
            val unitItems = kanjiRepository.getItemsByUnit(unitId)
            if (generation != sessionLoadGeneration) return@launch
            cachedUnitItems = unitItems

            val builtQuestions = KanjiQuizGenerator.generateQuestions(
                unitItems = unitItems,
                direction = direction,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            _sessionState.value = KanjiQuizUiState(
                isLoading = false,
                unit = unit,
                direction = direction,
                isMissedReviewMode = false,
                currentQuestion = firstQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = builtQuestions.size <= 1,
                completedCount = 0,
                totalCount = builtQuestions.size,
                correctCount = 0,
                missedItems = emptyList(),
                isSessionComplete = false,
                isEmptyUnit = firstQuestion == null,
            )
        }
    }
}
