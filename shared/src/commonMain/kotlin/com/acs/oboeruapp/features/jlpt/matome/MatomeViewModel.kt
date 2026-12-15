package com.acs.oboeruapp.features.jlpt.matome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizGenerator
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizGenerator
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointGenerator
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointSpec
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeMissedItem
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeQuestion
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import com.acs.oboeruapp.features.jlpt.matome.ui.MatomeSessionUiState
import com.acs.oboeruapp.features.jlpt.vocab.domain.repository.VocabRepository
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizGenerator
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MatomeViewModel(
    private val checkpointId: String,
    private val vocabRepository: VocabRepository,
    private val kanjiRepository: KanjiRepository,
    private val grammarRepository: GrammarRepository,
    private val matomeRepository: MatomeRepository,
    private val progressRepository: ProgressRepository,
    private val deckRepository: DeckRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val spec: MatomeCheckpointSpec? = MatomeCheckpointCatalog.findById(checkpointId)
    private val sessionState = MutableStateFlow(SessionState(isLoading = true))
    private var loadJob: Job? = null
    private var pendingWriteJob: Job? = null

    val uiState: StateFlow<MatomeSessionUiState> = combine(
        sessionState,
        matomeRepository.observeResult(checkpointId),
        studyPreferencesStore.showFurigana,
    ) { session, savedResult, showFurigana ->
        MatomeSessionUiState(
            isLoading = session.isLoading,
            checkpointSpec = spec,
            savedBestResult = savedResult ?: session.latestResult,
            questions = session.questions,
            currentIndex = session.currentIndex,
            selectedOptionId = session.selectedOptionId,
            correctCount = session.correctCount,
            wrongCount = session.wrongCount,
            missedItems = session.missedItems,
            isPracticeMissedSession = session.isPracticeMissedSession,
            isSessionComplete = session.isSessionComplete,
            isNewBest = session.isNewBest,
            showFurigana = showFurigana,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatomeSessionUiState(
            isLoading = true,
            checkpointSpec = spec,
        ),
    )

    init {
        loadSession(showLoading = true)
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onSelectOption(optionId: String) {
        if (loadJob?.isActive == true) return
        val current = sessionState.value
        if (current.isLoading || current.isSessionComplete || current.selectedOptionId != null) return
        val activeQuestion = current.questions.getOrNull(current.currentIndex) ?: return

        val evaluation = evaluateSelection(activeQuestion, optionId) ?: return
        val updatedMissed = if (evaluation.isCorrect) {
            current.missedItems
        } else {
            current.missedItems + buildMissedItem(
                question = activeQuestion,
                chosenLabel = evaluation.chosenLabel,
                correctLabel = evaluation.correctLabel,
            )
        }

        val updated = current.copy(
            selectedOptionId = optionId,
            correctCount = current.correctCount + if (evaluation.isCorrect) 1 else 0,
            wrongCount = current.wrongCount + if (evaluation.isCorrect) 0 else 1,
            missedItems = updatedMissed,
        )
        if (!sessionState.compareAndSet(expect = current, update = updated)) return

        val rating = if (evaluation.isCorrect) SrsRating.GOOD else SrsRating.AGAIN
        val topic = deckTopicForModule(spec?.moduleType)
        enqueueWrite {
            progressRepository.recordReview(
                itemType = activeQuestion.studyItemType,
                itemId = activeQuestion.studyItemId,
                rating = rating,
            )
            if (topic != null) {
                deckRepository.incrementDailyActivity(
                    topic = topic,
                    activityType = DeckActivityType.QUIZ,
                    delta = 1,
                )
            }
        }
    }

    fun onNextQuestion() {
        if (loadJob?.isActive == true) return
        val current = sessionState.value
        if (current.isLoading || current.isSessionComplete || current.selectedOptionId == null) return

        if (current.currentIndex < current.questions.lastIndex) {
            sessionState.compareAndSet(
                expect = current,
                update = current.copy(
                    currentIndex = current.currentIndex + 1,
                    selectedOptionId = null,
                ),
            )
            return
        }

        val transitioned = sessionState.compareAndSet(
            expect = current,
            update = current.copy(
                isSessionComplete = true,
                selectedOptionId = null,
            ),
        )
        if (!transitioned) return

        val activeSpec = spec ?: return
        if (!current.isPracticeMissedSession && current.questions.isNotEmpty()) {
            val finalScore = current.correctCount
            val finalTotal = current.questions.size
            enqueueWrite {
                val (saved, isNewBest) = matomeRepository.recordAttempt(
                    checkpointId = activeSpec.id,
                    level = activeSpec.level,
                    moduleCode = activeSpec.moduleType.name,
                    score = finalScore,
                    totalQuestions = finalTotal,
                    passThresholdPercent = activeSpec.passThresholdPercent,
                )
                sessionState.update { state ->
                    if (state.isSessionComplete && !state.isPracticeMissedSession) {
                        state.copy(
                            latestResult = saved,
                            isNewBest = isNewBest,
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun onRetryCheckpoint() {
        loadSession(showLoading = false)
    }

    fun onPracticeMissed() {
        if (loadJob?.isActive == true) return
        val current = sessionState.value
        if (current.missedItems.isEmpty()) return
        val rebuilt = MatomeCheckpointGenerator.rebuildMissedQuestions(current.missedItems)
        if (rebuilt.isEmpty()) return

        loadJob = viewModelScope.launch {
            pendingWriteJob?.join()
            sessionState.value = SessionState(
                isLoading = false,
                questions = rebuilt,
                currentIndex = 0,
                selectedOptionId = null,
                correctCount = 0,
                wrongCount = 0,
                missedItems = emptyList(),
                isPracticeMissedSession = true,
                isSessionComplete = false,
                isNewBest = false,
                latestResult = current.latestResult,
            )
        }
    }

    private fun loadSession(showLoading: Boolean) {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (showLoading) {
                sessionState.update { it.copy(isLoading = true) }
            }
            pendingWriteJob?.join()

            val activeSpec = spec
            if (activeSpec == null) {
                sessionState.value = SessionState(isLoading = false, questions = emptyList())
                return@launch
            }

            val questions: List<MatomeQuestion> = when (activeSpec.moduleType) {
                JlptModuleType.VOCABULARY -> {
                    val itemsByUnit = activeSpec.unitIds.associateWith { unitId ->
                        vocabRepository.getItemsByUnit(unitId)
                    }
                    MatomeCheckpointGenerator.generateVocabCheckpoint(
                        itemsByUnit = itemsByUnit,
                        unitIds = activeSpec.unitIds,
                        questionCount = activeSpec.questionCount,
                    )
                }

                JlptModuleType.KANJI -> {
                    val itemsByUnit = activeSpec.unitIds.associateWith { unitId ->
                        kanjiRepository.getItemsByUnit(unitId)
                    }
                    MatomeCheckpointGenerator.generateKanjiCheckpoint(
                        itemsByUnit = itemsByUnit,
                        unitIds = activeSpec.unitIds,
                        questionCount = activeSpec.questionCount,
                    )
                }

                JlptModuleType.GRAMMAR -> {
                    val itemsByUnit = activeSpec.unitIds.associateWith { unitId ->
                        grammarRepository.getItemsByUnit(unitId)
                    }
                    MatomeCheckpointGenerator.generateGrammarCheckpoint(
                        itemsByUnit = itemsByUnit,
                        unitIds = activeSpec.unitIds,
                        questionCount = activeSpec.questionCount,
                    )
                }

                else -> emptyList()
            }

            val latest = matomeRepository.getResult(activeSpec.id)
            sessionState.value = SessionState(
                isLoading = false,
                questions = questions,
                currentIndex = 0,
                selectedOptionId = null,
                correctCount = 0,
                wrongCount = 0,
                missedItems = emptyList(),
                isPracticeMissedSession = false,
                isSessionComplete = false,
                isNewBest = false,
                latestResult = latest,
            )
        }
    }

    private fun enqueueWrite(block: suspend () -> Unit) {
        val previous = pendingWriteJob
        pendingWriteJob = viewModelScope.launch {
            previous?.join()
            block()
        }
    }

    private fun evaluateSelection(
        question: MatomeQuestion,
        optionId: String,
    ): SelectionEvaluation? = when (question) {
        is MatomeQuestion.Vocab -> {
            val opt = question.question.options.firstOrNull { it.itemId == optionId } ?: return null
            SelectionEvaluation(
                isCorrect = opt.isCorrect,
                chosenLabel = opt.primaryLabel,
                correctLabel = VocabQuizGenerator.correctLabelFor(
                    item = question.question.target,
                    direction = question.question.direction,
                ),
            )
        }

        is MatomeQuestion.Kanji -> {
            val opt = question.question.options.firstOrNull { it.itemId == optionId } ?: return null
            SelectionEvaluation(
                isCorrect = opt.isCorrect,
                chosenLabel = opt.primaryLabel,
                correctLabel = KanjiQuizGenerator.correctLabelFor(
                    item = question.question.target,
                    direction = question.question.direction,
                ),
            )
        }

        is MatomeQuestion.Grammar -> {
            val opt = question.question.options.firstOrNull { it.optionId == optionId } ?: return null
            SelectionEvaluation(
                isCorrect = opt.isCorrect,
                chosenLabel = opt.label,
                correctLabel = GrammarQuizGenerator.correctLabelFor(question.question),
            )
        }
    }

    private fun buildMissedItem(
        question: MatomeQuestion,
        chosenLabel: String,
        correctLabel: String,
    ): MatomeMissedItem = when (question) {
        is MatomeQuestion.Vocab -> {
            val item = question.question.target.item
            val prompt = when (question.question.direction) {
                VocabQuizDirection.JP_TO_MEANING -> item.word
                VocabQuizDirection.MEANING_TO_JP -> item.meaning
                VocabQuizDirection.AUDIO_TO_MEANING -> "${item.word} (Audio)"
            }
            MatomeMissedItem(
                question = question,
                promptSummary = prompt,
                chosenLabel = chosenLabel,
                correctLabel = correctLabel,
                romajiHint = item.romaji.takeIf { it.isNotBlank() },
            )
        }

        is MatomeQuestion.Kanji -> {
            val item = question.question.target.item
            val readingRomaji = KanaRomajiConverter.toRomaji(item.primaryReading)
            val prompt = when (question.question.direction) {
                KanjiQuizDirection.KANJI_TO_MEANING -> "${item.character} · Meaning"
                KanjiQuizDirection.KANJI_TO_READING -> "${item.character} · Reading"
            }
            MatomeMissedItem(
                question = question,
                promptSummary = prompt,
                chosenLabel = chosenLabel,
                correctLabel = correctLabel,
                romajiHint = readingRomaji.takeIf { it.isNotBlank() },
            )
        }

        is MatomeQuestion.Grammar -> {
            val q = question.question
            val prompt = when (q.mode) {
                GrammarQuizMode.FILL_BLANK -> q.clozePrompt?.sentenceJp ?: q.target.item.title
                GrammarQuizMode.MEANING_TO_PATTERN -> q.target.item.shortMeaning
            }
            val romaji = when (q.mode) {
                GrammarQuizMode.FILL_BLANK -> q.clozePrompt?.let { GrammarQuizGenerator.filledSentenceRomaji(it) }
                GrammarQuizMode.MEANING_TO_PATTERN -> q.target.item.examples.firstOrNull()?.romaji
            }
            MatomeMissedItem(
                question = question,
                promptSummary = prompt,
                chosenLabel = chosenLabel,
                correctLabel = correctLabel,
                romajiHint = romaji?.takeIf { it.isNotBlank() },
            )
        }
    }

    private fun deckTopicForModule(moduleType: JlptModuleType?): DeckTopic? = when (moduleType) {
        JlptModuleType.VOCABULARY -> DeckTopic.N5_VOCAB
        JlptModuleType.KANJI -> DeckTopic.N5_KANJI
        JlptModuleType.GRAMMAR -> DeckTopic.N5_GRAMMAR
        else -> null
    }

    private data class SelectionEvaluation(
        val isCorrect: Boolean,
        val chosenLabel: String,
        val correctLabel: String,
    )

    private data class SessionState(
        val isLoading: Boolean = true,
        val questions: List<MatomeQuestion> = emptyList(),
        val currentIndex: Int = 0,
        val selectedOptionId: String? = null,
        val correctCount: Int = 0,
        val wrongCount: Int = 0,
        val missedItems: List<MatomeMissedItem> = emptyList(),
        val isPracticeMissedSession: Boolean = false,
        val isSessionComplete: Boolean = false,
        val isNewBest: Boolean = false,
        val latestResult: MatomeResultRecord? = null,
    )
}
