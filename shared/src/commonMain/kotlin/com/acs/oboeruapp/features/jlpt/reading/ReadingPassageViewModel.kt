package com.acs.oboeruapp.features.jlpt.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizEvaluator
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizSummary
import com.acs.oboeruapp.features.jlpt.reading.domain.repository.ReadingRepository
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingPassageUiState
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingPhase
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReadingPassageViewModel(
    private val passageId: String,
    private val readingRepository: ReadingRepository,
    private val curriculumRepository: JlptCurriculumRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val sessionState = MutableStateFlow(SessionInteractionState())
    private val isTogglingCompletion = MutableStateFlow(false)
    private var pendingWriteJob: Job? = null

    val uiState: StateFlow<ReadingPassageUiState> = combine(
        readingRepository.observePassageById(passageId),
        readingRepository.observePassagesByLevel(JlptLevel.N5),
        curriculumRepository.observeUnitsWithProgress(JlptLevel.N5, JlptModuleType.READING),
        studyPreferencesStore.showFurigana,
        sessionState,
    ) { passageWithProgress, allPassages, units, showFurigana, session ->
        val unitById = units.associateBy { it.unit.id }
        val currentUnit = passageWithProgress?.passage?.unitId?.let { unitById[it] }
        val candidateNextId = ReadingQuizEvaluator.findNextPassageId(
            passagesInLevel = allPassages,
            currentPassageId = passageId,
        )
        val unlockedNextId = candidateNextId?.takeIf { nextId ->
            val nextPassage = allPassages.firstOrNull { it.passage.id == nextId }
            val nextUnit = nextPassage?.passage?.unitId?.let { unitById[it] }
            nextUnit?.isUnlocked == true
        }

        ReadingPassageUiState(
            isLoading = false,
            passageWithProgress = passageWithProgress,
            unitNumber = currentUnit?.unit?.unitNumber,
            unitTitle = currentUnit?.unit?.title,
            nextPassageId = unlockedNextId,
            showFurigana = showFurigana,
            showTranslation = session.showTranslation,
            showPassageReferenceInQuiz = session.showPassageReferenceInQuiz,
            phase = session.phase,
            currentQuestionIndex = session.currentQuestionIndex,
            selectedAnswers = session.selectedAnswers,
            quizSummary = session.quizSummary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReadingPassageUiState(),
    )

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onToggleTranslation() {
        sessionState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun onTogglePassageReferenceInQuiz() {
        sessionState.update { it.copy(showPassageReferenceInQuiz = !it.showPassageReferenceInQuiz) }
    }

    fun onStartQuiz() {
        val questions = uiState.value.questions
        if (questions.isEmpty()) return
        sessionState.update {
            it.copy(
                phase = ReadingPhase.QUIZ,
                currentQuestionIndex = 0,
                selectedAnswers = emptyMap(),
                quizSummary = null,
                showPassageReferenceInQuiz = false,
            )
        }
    }

    fun onBackToReader() {
        sessionState.update {
            it.copy(
                phase = ReadingPhase.READ,
                showPassageReferenceInQuiz = false,
            )
        }
    }

    fun onRetryQuiz() {
        val questions = uiState.value.questions
        if (questions.isEmpty()) return
        sessionState.update {
            it.copy(
                phase = ReadingPhase.QUIZ,
                currentQuestionIndex = 0,
                selectedAnswers = emptyMap(),
                quizSummary = null,
                showPassageReferenceInQuiz = false,
            )
        }
    }

    fun onSelectOption(optionIndex: Int) {
        val currentSession = sessionState.value
        if (currentSession.phase != ReadingPhase.QUIZ) return
        val questions = uiState.value.questions
        val question = questions.getOrNull(currentSession.currentQuestionIndex) ?: return
        if (optionIndex !in question.options.indices) return
        if (currentSession.selectedAnswers.containsKey(question.id)) return

        sessionState.compareAndSet(
            expect = currentSession,
            update = currentSession.copy(
                selectedAnswers = currentSession.selectedAnswers + (question.id to optionIndex),
            ),
        )
    }

    fun onNextQuestion() {
        val currentSession = sessionState.value
        if (currentSession.phase != ReadingPhase.QUIZ) return
        val questions = uiState.value.questions
        val currentQuestion = questions.getOrNull(currentSession.currentQuestionIndex) ?: return
        if (!currentSession.selectedAnswers.containsKey(currentQuestion.id)) return

        if (currentSession.currentQuestionIndex < questions.lastIndex) {
            sessionState.compareAndSet(
                expect = currentSession,
                update = currentSession.copy(
                    currentQuestionIndex = currentSession.currentQuestionIndex + 1,
                    showPassageReferenceInQuiz = false,
                ),
            )
            return
        }

        val summary = ReadingQuizEvaluator.evaluate(
            questions = questions,
            selectedAnswers = currentSession.selectedAnswers,
        )
        val transitioned = sessionState.compareAndSet(
            expect = currentSession,
            update = currentSession.copy(
                phase = ReadingPhase.SUMMARY,
                quizSummary = summary,
                showPassageReferenceInQuiz = false,
            ),
        )
        if (!transitioned) return

        enqueueWrite {
            progressRepository.recordReadingQuizResult(
                passageId = passageId,
                passed = summary.passed,
                correctDelta = summary.correctCount,
                wrongDelta = summary.wrongCount,
            )
            deckRepository.incrementDailyActivity(
                topic = DeckTopic.N5_READING,
                activityType = DeckActivityType.UNITS,
                delta = summary.totalQuestions.coerceAtLeast(1),
            )
        }
    }

    fun onToggleManualCompleted() {
        if (!isTogglingCompletion.compareAndSet(expect = false, update = true)) return
        val currentlyCompleted = uiState.value.isCompleted
        val nextCompleted = !currentlyCompleted
        enqueueWrite {
            try {
                progressRepository.setReadingCompleted(
                    passageId = passageId,
                    completed = nextCompleted,
                )
                if (nextCompleted) {
                    deckRepository.incrementDailyActivity(
                        topic = DeckTopic.N5_READING,
                        activityType = DeckActivityType.UNITS,
                        delta = 1,
                    )
                }
            } finally {
                isTogglingCompletion.value = false
            }
        }
    }

    private fun enqueueWrite(block: suspend () -> Unit) {
        val previous = pendingWriteJob
        pendingWriteJob = viewModelScope.launch {
            previous?.join()
            block()
        }
    }

    private data class SessionInteractionState(
        val showTranslation: Boolean = false,
        val showPassageReferenceInQuiz: Boolean = false,
        val phase: ReadingPhase = ReadingPhase.READ,
        val currentQuestionIndex: Int = 0,
        val selectedAnswers: Map<String, Int> = emptyMap(),
        val quizSummary: ReadingQuizSummary? = null,
    )
}
