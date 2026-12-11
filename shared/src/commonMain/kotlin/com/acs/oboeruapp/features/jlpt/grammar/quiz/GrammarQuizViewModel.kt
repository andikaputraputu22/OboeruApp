package com.acs.oboeruapp.features.jlpt.grammar.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.grammar.quiz.ui.GrammarQuizUiState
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

class GrammarQuizViewModel(
    private val unitId: String,
    private val grammarRepository: GrammarRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val _sessionState = MutableStateFlow(GrammarQuizUiState())

    val uiState: StateFlow<GrammarQuizUiState> = combine(
        _sessionState,
        studyPreferencesStore.showFurigana,
    ) { session, showFurigana ->
        session.copy(showFurigana = showFurigana)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GrammarQuizUiState(),
    )

    private var questions: List<GrammarQuizQuestion> = emptyList()
    private var currentIndex: Int = 0
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private var pendingWriteJob: Job? = null
    private var cachedUnitItems: List<GrammarItemWithProgress> = emptyList()

    init {
        loadSession(mode = GrammarQuizMode.FILL_BLANK)
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onModeSelected(mode: GrammarQuizMode) {
        val current = _sessionState.value
        if (current.mode == mode && !current.isSessionComplete && !current.isMissedReviewMode) return
        loadSession(mode = mode)
    }

    fun onOptionSelected(option: GrammarQuizOption) {
        val state = _sessionState.value
        val question = state.currentQuestion ?: return
        if (loadJob?.isActive == true || state.isLoading || state.isSessionComplete || state.selectedOptionId != null) return

        val isCorrect = option.isCorrect
        val correctLabel = GrammarQuizGenerator.correctLabelFor(question)

        _sessionState.update { current ->
            current.copy(
                selectedOptionId = option.optionId,
                completedCount = current.completedCount + 1,
                correctCount = if (isCorrect) current.correctCount + 1 else current.correctCount,
                missedItems = if (isCorrect) {
                    current.missedItems
                } else {
                    current.missedItems + GrammarQuizMissedItem(
                        target = question.target,
                        chosenLabel = option.label,
                        correctLabel = correctLabel,
                    )
                },
            )
        }

        val previousWrite = pendingWriteJob
        pendingWriteJob = viewModelScope.launch {
            previousWrite?.join()
            progressRepository.recordReview(
                itemType = StudyItemType.GRAMMAR,
                itemId = question.target.item.id,
                rating = if (isCorrect) SrsRating.GOOD else SrsRating.AGAIN,
            )
            deckRepository.incrementDailyActivity(
                topic = DeckTopic.N5_GRAMMAR,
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

        val currentMode = state.mode
        val currentUnit = state.unit
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val pool = cachedUnitItems.ifEmpty {
                grammarRepository.getItemsByUnit(unitId).also { cachedUnitItems = it }
            }
            if (generation != sessionLoadGeneration) return@launch

            val builtQuestions = GrammarQuizGenerator.buildQuestionsForTargets(
                targets = missedTargets.shuffled(),
                primaryDistractorPool = pool,
                mode = currentMode,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            _sessionState.value = GrammarQuizUiState(
                isLoading = false,
                unit = currentUnit,
                mode = currentMode,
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
        loadSession(mode = _sessionState.value.mode)
    }

    private fun loadSession(mode: GrammarQuizMode) {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        val isInitialColdLoad = _sessionState.value.unit == null && _sessionState.value.currentQuestion == null
        _sessionState.update {
            it.copy(
                isLoading = isInitialColdLoad,
                mode = mode,
                isMissedReviewMode = false,
                selectedOptionId = null,
                isSessionComplete = false,
                isEmptyUnit = false,
            )
        }

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val unit = grammarRepository.observeUnit(unitId).first()
            val unitItems = grammarRepository.getItemsByUnit(unitId)
            if (generation != sessionLoadGeneration) return@launch
            cachedUnitItems = unitItems

            val builtQuestions = GrammarQuizGenerator.generateQuestions(
                unitItems = unitItems,
                mode = mode,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            _sessionState.value = GrammarQuizUiState(
                isLoading = false,
                unit = unit,
                mode = mode,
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
