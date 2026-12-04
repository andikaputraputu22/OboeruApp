package com.acs.oboeruapp.features.kana.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.KanaRepository
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.kana.quiz.ui.KanaQuizUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KanaQuizViewModel(
    private val script: KanaScript,
    private val blockId: String?,
    private val kanaRepository: KanaRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(KanaQuizUiState(script = script))
    val uiState: StateFlow<KanaQuizUiState> = _uiState.asStateFlow()

    private var questions: List<QuizQuestion> = emptyList()
    private var currentIndex: Int = 0
    private var transitionCounter: Int = 0
    private var sessionLoadGeneration: Int = 0
    private var loadJob: Job? = null
    private var pendingWriteJob: Job? = null
    private var cachedScriptItems: List<KanaItemWithProgress> = emptyList()

    init {
        loadSession(
            filter = QuizFilter.ALL_MIX,
            direction = QuizDirection.KANA_TO_ROMAJI,
            forceFreePractice = false,
        )
    }

    fun onDirectionSelected(direction: QuizDirection) {
        val current = _uiState.value
        if (current.direction == direction && !current.isSessionComplete) return
        loadSession(
            filter = current.selectedFilter,
            direction = direction,
            forceFreePractice = false,
        )
    }

    fun onFilterSelected(filter: QuizFilter) {
        val current = _uiState.value
        if (current.selectedFilter == filter && !current.isSessionComplete) return
        loadSession(
            filter = filter,
            direction = current.direction,
            forceFreePractice = false,
        )
    }

    fun onOptionSelected(option: QuizOption) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (loadJob?.isActive == true || state.isLoading || state.isSessionComplete || state.selectedOptionId != null) return

        val isCorrect = option.isCorrect
        val correctLabel = KanaQuizGenerator.optionLabelFor(question.target, question.direction)
        val shouldLogDaily = blockId != null && state.sessionMode != QuizSessionMode.MISSED_REVIEW

        _uiState.update { current ->
            current.copy(
                selectedOptionId = option.itemId,
                completedCount = current.completedCount + 1,
                sessionAnsweredCount = current.sessionAnsweredCount + 1,
                correctCount = if (isCorrect) current.correctCount + 1 else current.correctCount,
                missedItems = if (isCorrect) {
                    current.missedItems
                } else {
                    current.missedItems + QuizMissedItem(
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
                itemType = StudyItemType.KANA,
                itemId = question.target.item.id,
                rating = if (isCorrect) SrsRating.GOOD else SrsRating.AGAIN,
            )

            if (shouldLogDaily && blockId != null) {
                deckRepository.incrementDailyLog(blockId = blockId, delta = 1)
            }
        }
    }

    fun onNextQuestion() {
        val state = _uiState.value
        if (state.isLoading || state.isSessionComplete || state.selectedOptionId == null) return

        val nextIndex = currentIndex + 1
        if (nextIndex >= questions.size) {
            _uiState.update {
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

        _uiState.update {
            it.copy(
                currentQuestion = nextQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = nextIndex == questions.lastIndex,
            )
        }
    }

    fun onPracticeMissed() {
        val missedTargets = _uiState.value.missedItems
            .map { it.target }
            .distinctBy { it.item.id }
        if (missedTargets.isEmpty()) return

        val currentDirection = _uiState.value.direction
        val currentFilter = _uiState.value.selectedFilter
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val pool = cachedScriptItems.ifEmpty {
                kanaRepository.observeKanaWithProgress(script).first().also { cachedScriptItems = it }
            }
            if (generation != sessionLoadGeneration) return@launch

            val builtQuestions = KanaQuizGenerator.buildQuestionsForTargets(
                targets = missedTargets.shuffled(),
                distractorPool = pool,
                direction = currentDirection,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            _uiState.value = KanaQuizUiState(
                isLoading = false,
                script = script,
                direction = currentDirection,
                selectedFilter = currentFilter,
                sessionMode = QuizSessionMode.MISSED_REVIEW,
                tracksFullDailyGoal = false,
                currentQuestion = firstQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = questions.size <= 1,
                completedCount = 0,
                totalCount = questions.size,
                sessionAnsweredCount = 0,
                correctCount = 0,
                missedItems = emptyList(),
                isSessionComplete = firstQuestion == null,
            )
        }
    }

    fun onRestartSession() {
        val state = _uiState.value
        val forceFree = state.tracksFullDailyGoal || state.sessionMode == QuizSessionMode.FREE_PRACTICE
        loadSession(
            filter = state.selectedFilter,
            direction = state.direction,
            forceFreePractice = forceFree,
        )
    }

    private fun loadSession(
        filter: QuizFilter,
        direction: QuizDirection,
        forceFreePractice: Boolean,
    ) {
        val generation = ++sessionLoadGeneration
        loadJob?.cancel()
        val isInitialColdLoad = _uiState.value.currentQuestion == null
        _uiState.update {
            it.copy(
                isLoading = isInitialColdLoad,
                selectedFilter = filter,
                direction = direction,
                selectedOptionId = null,
                isSessionComplete = false,
            )
        }

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            val matchedBlock = if (blockId != null) {
                deckRepository.observeActiveBlocks().first().firstOrNull { it.id == blockId }
            } else {
                null
            }

            val plan = KanaQuizGenerator.resolveSessionPlan(
                dailyTarget = matchedBlock?.dailyTarget,
                completedToday = matchedBlock?.completedToday ?: 0,
                forceFreePractice = forceFreePractice,
            )

            val allItems = kanaRepository.observeKanaWithProgress(script).first()
            if (generation != sessionLoadGeneration) return@launch
            cachedScriptItems = allItems

            val builtQuestions = KanaQuizGenerator.generateQuestions(
                allItems = allItems,
                filter = filter,
                direction = direction,
                questionCount = plan.questionCount,
            )
            questions = builtQuestions
            currentIndex = 0
            transitionCounter++
            val firstQuestion = questions.firstOrNull()

            val effectiveTotal = when (plan.mode) {
                QuizSessionMode.DAILY_GOAL -> plan.startingCompleted + builtQuestions.size
                QuizSessionMode.FREE_PRACTICE -> 0
                QuizSessionMode.MISSED_REVIEW,
                QuizSessionMode.STANDALONE -> builtQuestions.size
            }
            val tracksFullDailyGoal = plan.mode == QuizSessionMode.DAILY_GOAL &&
                effectiveTotal >= plan.displayTotal

            _uiState.value = KanaQuizUiState(
                isLoading = false,
                script = script,
                direction = direction,
                selectedFilter = filter,
                sessionMode = plan.mode,
                tracksFullDailyGoal = tracksFullDailyGoal,
                currentQuestion = firstQuestion,
                questionTransitionKey = transitionCounter,
                selectedOptionId = null,
                isLastQuestion = builtQuestions.size <= 1,
                completedCount = plan.startingCompleted,
                totalCount = effectiveTotal,
                sessionAnsweredCount = 0,
                correctCount = 0,
                missedItems = emptyList(),
                isSessionComplete = firstQuestion == null,
            )
        }
    }
}
