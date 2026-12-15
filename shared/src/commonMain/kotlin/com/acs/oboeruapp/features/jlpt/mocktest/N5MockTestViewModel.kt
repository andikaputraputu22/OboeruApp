package com.acs.oboeruapp.features.jlpt.mocktest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import com.acs.oboeruapp.features.jlpt.mocktest.domain.N5MockTestGenerator
import com.acs.oboeruapp.features.jlpt.mocktest.domain.N5MockTestScorer
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestMode
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReport
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSection
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.mocktest.ui.MockTestPhase
import com.acs.oboeruapp.features.jlpt.mocktest.ui.MockTestReviewFilter
import com.acs.oboeruapp.features.jlpt.mocktest.ui.N5MockTestUiState
import com.acs.oboeruapp.features.jlpt.reading.domain.repository.ReadingRepository
import com.acs.oboeruapp.features.jlpt.vocab.domain.repository.VocabRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class N5MockTestViewModel(
    private val vocabRepository: VocabRepository,
    private val kanjiRepository: KanjiRepository,
    private val grammarRepository: GrammarRepository,
    private val readingRepository: ReadingRepository,
    private val matomeRepository: MatomeRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val sessionState = MutableStateFlow(SessionState(isLoading = false))
    private var loadJob: Job? = null
    private var timerJob: Job? = null
    private var pendingWriteJob: Job? = null

    val uiState: StateFlow<N5MockTestUiState> = combine(
        sessionState,
        matomeRepository.observeResult(N5MockTestSpec.CHECKPOINT_ID),
        studyPreferencesStore.showFurigana,
    ) { session, savedResult, showFurigana ->
        N5MockTestUiState(
            isLoading = session.isLoading,
            phase = session.phase,
            selectedMode = session.selectedMode,
            savedBestResult = savedResult ?: session.latestResult,
            questions = session.questions,
            currentIndex = session.currentIndex,
            answers = session.answers,
            remainingSec = session.remainingSec,
            elapsedSec = session.elapsedSec,
            report = session.report,
            showFurigana = showFurigana,
            isPassageExpanded = session.isPassageExpanded,
            isReviewExpanded = session.isReviewExpanded,
            reviewFilter = session.reviewFilter,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = N5MockTestUiState(isLoading = false),
    )

    fun onSelectMode(mode: MockTestMode) {
        sessionState.update { state ->
            if (state.phase == MockTestPhase.SETUP && !state.isLoading) {
                state.copy(selectedMode = mode)
            } else {
                state
            }
        }
    }

    fun onStartExam() {
        if (loadJob?.isActive == true) return
        val selectedMode = sessionState.value.selectedMode

        cancelTimer()
        loadJob = viewModelScope.launch {
            sessionState.update { it.copy(isLoading = true) }
            pendingWriteJob?.join()

            try {
                val vocabUnitIds = N5MockTestGenerator.allN5UnitIds(JlptModuleType.VOCABULARY)
                val kanjiUnitIds = N5MockTestGenerator.allN5UnitIds(JlptModuleType.KANJI)
                val grammarUnitIds = N5MockTestGenerator.allN5UnitIds(JlptModuleType.GRAMMAR)

                val vocabByUnit = vocabUnitIds.associateWith { unitId ->
                    vocabRepository.getItemsByUnit(unitId)
                }
                val kanjiByUnit = kanjiUnitIds.associateWith { unitId ->
                    kanjiRepository.getItemsByUnit(unitId)
                }
                val grammarByUnit = grammarUnitIds.associateWith { unitId ->
                    grammarRepository.getItemsByUnit(unitId)
                }
                val readingPassages = readingRepository.getPassagesByLevel(JlptLevel.N5)

                val examQuestions = N5MockTestGenerator.generateExam(
                    vocabByUnit = vocabByUnit,
                    vocabUnitIds = vocabUnitIds,
                    kanjiByUnit = kanjiByUnit,
                    kanjiUnitIds = kanjiUnitIds,
                    grammarByUnit = grammarByUnit,
                    grammarUnitIds = grammarUnitIds,
                    readingPassages = readingPassages,
                )

                val latest = matomeRepository.getResult(N5MockTestSpec.CHECKPOINT_ID)
                val firstSection = examQuestions.firstOrNull()?.section
                val initialSeen = if (firstSection != null) setOf(firstSection) else emptySet()

                sessionState.value = SessionState(
                    isLoading = false,
                    phase = if (examQuestions.isEmpty()) MockTestPhase.IN_PROGRESS else MockTestPhase.SECTION_INTRO,
                    selectedMode = selectedMode,
                    questions = examQuestions,
                    currentIndex = 0,
                    answers = emptyMap(),
                    seenSections = initialSeen,
                    remainingSec = N5MockTestSpec.TIMED_DURATION_SEC,
                    elapsedSec = 0,
                    report = null,
                    isPassageExpanded = true,
                    isReviewExpanded = false,
                    reviewFilter = MockTestReviewFilter.ALL,
                    latestResult = latest,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                sessionState.value = SessionState(
                    isLoading = false,
                    phase = MockTestPhase.IN_PROGRESS,
                    selectedMode = selectedMode,
                    questions = emptyList(),
                    latestResult = sessionState.value.latestResult,
                )
            }
        }
    }

    fun onBeginCurrentSection() {
        while (true) {
            val current = sessionState.value
            if (current.isLoading || current.phase != MockTestPhase.SECTION_INTRO) return
            if (current.questions.isEmpty()) return

            val updated = current.copy(phase = MockTestPhase.IN_PROGRESS)
            if (sessionState.compareAndSet(expect = current, update = updated)) {
                startTimer()
                return
            }
        }
    }

    fun onSelectOption(optionId: String) {
        if (loadJob?.isActive == true) return
        val targetIndex = sessionState.value.currentIndex
        while (true) {
            val current = sessionState.value
            if (current.isLoading || current.phase != MockTestPhase.IN_PROGRESS) return
            if (current.currentIndex != targetIndex) return
            val activeQuestion = current.questions.getOrNull(current.currentIndex) ?: return

            val updated = current.copy(
                answers = current.answers + (activeQuestion.id to optionId),
            )
            if (sessionState.compareAndSet(expect = current, update = updated)) return
        }
    }

    fun onPreviousQuestion() {
        if (loadJob?.isActive == true) return
        val expectedIndex = sessionState.value.currentIndex
        while (true) {
            val current = sessionState.value
            if (current.isLoading || current.phase != MockTestPhase.IN_PROGRESS) return
            if (current.currentIndex != expectedIndex || current.currentIndex <= 0) return

            val prevIndex = current.currentIndex - 1
            val prevQuestion = current.questions.getOrNull(prevIndex) ?: return
            val activeQuestion = current.questions.getOrNull(current.currentIndex)
            val shouldExpandPassage = shouldAutoExpandPassage(activeQuestion, prevQuestion)

            val updated = current.copy(
                currentIndex = prevIndex,
                isPassageExpanded = if (shouldExpandPassage) true else current.isPassageExpanded,
            )
            if (sessionState.compareAndSet(expect = current, update = updated)) return
        }
    }

    fun onNextOrSubmit() {
        if (loadJob?.isActive == true) return
        val expectedIndex = sessionState.value.currentIndex
        while (true) {
            val current = sessionState.value
            if (current.isLoading || current.phase != MockTestPhase.IN_PROGRESS) return
            if (current.currentIndex != expectedIndex) return
            val activeQuestion = current.questions.getOrNull(current.currentIndex) ?: return
            if (current.answers[activeQuestion.id] == null) return

            if (current.currentIndex < current.questions.lastIndex) {
                val nextIndex = current.currentIndex + 1
                val nextQuestion = current.questions.getOrNull(nextIndex) ?: return
                val enteringNewSection = nextQuestion.section != activeQuestion.section &&
                    nextQuestion.section !in current.seenSections
                val shouldExpandPassage = shouldAutoExpandPassage(activeQuestion, nextQuestion)

                val updated = current.copy(
                    phase = if (enteringNewSection) MockTestPhase.SECTION_INTRO else MockTestPhase.IN_PROGRESS,
                    currentIndex = nextIndex,
                    seenSections = current.seenSections + nextQuestion.section,
                    isPassageExpanded = if (shouldExpandPassage) true else current.isPassageExpanded,
                )
                if (sessionState.compareAndSet(expect = current, update = updated)) {
                    if (enteringNewSection) {
                        cancelTimer()
                    }
                    return
                }
            } else {
                submitExam(timedOut = false)
                return
            }
        }
    }

    fun onTogglePassageExpanded() {
        sessionState.update { it.copy(isPassageExpanded = !it.isPassageExpanded) }
    }

    fun onToggleReviewExpanded() {
        sessionState.update { it.copy(isReviewExpanded = !it.isReviewExpanded) }
    }

    fun onSelectReviewFilter(filter: MockTestReviewFilter) {
        sessionState.update { it.copy(reviewFilter = filter) }
    }

    fun onRetakeMockTest() {
        if (loadJob?.isActive == true) return
        cancelTimer()
        val current = sessionState.value
        sessionState.value = SessionState(
            isLoading = false,
            phase = MockTestPhase.SETUP,
            selectedMode = current.selectedMode,
            latestResult = current.latestResult,
        )
    }

    private fun startTimer() {
        cancelTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                var timedOutNow = false
                while (true) {
                    val current = sessionState.value
                    if (current.phase != MockTestPhase.IN_PROGRESS || current.isLoading) {
                        return@launch
                    }

                    val nextElapsed = current.elapsedSec + 1
                    if (current.selectedMode == MockTestMode.TIMED) {
                        val nextRemaining = (current.remainingSec - 1).coerceAtLeast(0)
                        val updated = current.copy(
                            elapsedSec = nextElapsed,
                            remainingSec = nextRemaining,
                        )
                        if (sessionState.compareAndSet(expect = current, update = updated)) {
                            timedOutNow = nextRemaining <= 0
                            break
                        }
                    } else {
                        val updated = current.copy(elapsedSec = nextElapsed)
                        if (sessionState.compareAndSet(expect = current, update = updated)) {
                            break
                        }
                    }
                }
                if (timedOutNow) {
                    submitExam(timedOut = true)
                    return@launch
                }
            }
        }
    }

    private fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun submitExam(timedOut: Boolean) {
        val computedReport: MockTestReport
        while (true) {
            val current = sessionState.value
            if (current.phase != MockTestPhase.IN_PROGRESS) return
            if (current.questions.isEmpty()) return

            val candidateReport = N5MockTestScorer.evaluateExam(
                questions = current.questions,
                answers = current.answers,
                elapsedSec = current.elapsedSec,
                timedOut = timedOut,
                passThresholdPercent = N5MockTestSpec.PASS_THRESHOLD_PERCENT,
            )

            val updated = current.copy(
                phase = MockTestPhase.REPORT,
                report = candidateReport,
                isReviewExpanded = false,
                reviewFilter = MockTestReviewFilter.ALL,
            )
            if (sessionState.compareAndSet(expect = current, update = updated)) {
                computedReport = candidateReport
                break
            }
        }
        cancelTimer()

        enqueueWrite {
            val (saved, isNewBest) = withContext(NonCancellable) {
                val attemptResult = matomeRepository.recordAttempt(
                    checkpointId = N5MockTestSpec.CHECKPOINT_ID,
                    level = N5MockTestSpec.LEVEL,
                    moduleCode = N5MockTestSpec.MODULE_CODE,
                    score = computedReport.totalCorrect,
                    totalQuestions = computedReport.totalQuestions,
                    passThresholdPercent = N5MockTestSpec.PASS_THRESHOLD_PERCENT,
                )
                if (computedReport.answeredCount > 0) {
                    deckRepository.incrementDailyLog(
                        blockId = N5MockTestSpec.DAILY_LOG_BLOCK_ID,
                        delta = computedReport.answeredCount,
                    )
                }
                attemptResult
            }
            sessionState.update { state ->
                if (state.phase == MockTestPhase.REPORT && state.report != null) {
                    state.copy(
                        report = state.report.copy(isNewBest = isNewBest),
                        latestResult = saved,
                    )
                } else {
                    state.copy(latestResult = saved)
                }
            }
        }
    }

    private fun shouldAutoExpandPassage(
        from: MockTestQuestion?,
        to: MockTestQuestion,
    ): Boolean {
        if (to !is MockTestQuestion.Reading) return false
        return from !is MockTestQuestion.Reading || from.passage.id != to.passage.id
    }

    private fun enqueueWrite(block: suspend () -> Unit) {
        val previous = pendingWriteJob
        pendingWriteJob = viewModelScope.launch {
            previous?.join()
            block()
        }
    }

    override fun onCleared() {
        cancelTimer()
        super.onCleared()
    }

    private data class SessionState(
        val isLoading: Boolean = false,
        val phase: MockTestPhase = MockTestPhase.SETUP,
        val selectedMode: MockTestMode = MockTestMode.TIMED,
        val questions: List<MockTestQuestion> = emptyList(),
        val currentIndex: Int = 0,
        val answers: Map<String, String> = emptyMap(),
        val seenSections: Set<MockTestSection> = emptySet(),
        val remainingSec: Int = N5MockTestSpec.TIMED_DURATION_SEC,
        val elapsedSec: Int = 0,
        val report: MockTestReport? = null,
        val isPassageExpanded: Boolean = true,
        val isReviewExpanded: Boolean = false,
        val reviewFilter: MockTestReviewFilter = MockTestReviewFilter.ALL,
        val latestResult: MatomeResultRecord? = null,
    )
}
