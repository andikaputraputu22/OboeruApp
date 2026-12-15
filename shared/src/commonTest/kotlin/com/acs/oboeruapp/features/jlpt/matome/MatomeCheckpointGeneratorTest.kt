package com.acs.oboeruapp.features.jlpt.matome

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointGenerator
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeMissedItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatomeCheckpointGeneratorTest {

    @Test
    fun catalogDefinesAllN5CheckpointsWithUniqueIds() {
        val vocabCps = MatomeCheckpointCatalog.checkpointsFor(JlptLevel.N5, JlptModuleType.VOCABULARY)
        val kanjiCps = MatomeCheckpointCatalog.checkpointsFor(JlptLevel.N5, JlptModuleType.KANJI)
        val grammarCps = MatomeCheckpointCatalog.checkpointsFor(JlptLevel.N5, JlptModuleType.GRAMMAR)

        assertEquals(3, vocabCps.size)
        assertEquals(2, kanjiCps.size)
        assertEquals(2, grammarCps.size)

        val all = vocabCps + kanjiCps + grammarCps
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertNotNull(MatomeCheckpointCatalog.findById("n5_matome_vocab_cp1"))
        assertNotNull(MatomeCheckpointCatalog.findById("n5_matome_kanji_cp2"))
        assertNotNull(MatomeCheckpointCatalog.findById("n5_matome_grammar_cp1"))
        assertNull(MatomeCheckpointCatalog.findById("missing_checkpoint"))
        assertTrue(MatomeCheckpointCatalog.checkpointsFor(JlptLevel.N4, JlptModuleType.VOCABULARY).isEmpty())
    }

    @Test
    fun mergesAttemptResultsPreservingBestScoreAndPassedState() {
        val (first, isNew1) = MatomeCheckpointCatalog.mergeAttemptResult(
            existing = null,
            checkpointId = "n5_matome_kanji_cp1",
            level = JlptLevel.N5,
            moduleCode = JlptModuleType.KANJI.name,
            score = 8,
            totalQuestions = 12,
            passThresholdPercent = 75,
            nowEpochMillis = 1_000L,
        )
        assertTrue(isNew1)
        assertEquals(67, first.bestPercent)
        assertFalse(first.passed)
        assertEquals(1, first.attemptCount)

        val (second, isNew2) = MatomeCheckpointCatalog.mergeAttemptResult(
            existing = first,
            checkpointId = "n5_matome_kanji_cp1",
            level = JlptLevel.N5,
            moduleCode = JlptModuleType.KANJI.name,
            score = 10,
            totalQuestions = 12,
            passThresholdPercent = 75,
            nowEpochMillis = 2_000L,
        )
        assertTrue(isNew2)
        assertEquals(83, second.bestPercent)
        assertEquals(10, second.bestScore)
        assertTrue(second.passed)
        assertEquals(2, second.attemptCount)

        val (third, isNew3) = MatomeCheckpointCatalog.mergeAttemptResult(
            existing = second,
            checkpointId = "n5_matome_kanji_cp1",
            level = JlptLevel.N5,
            moduleCode = JlptModuleType.KANJI.name,
            score = 6,
            totalQuestions = 12,
            passThresholdPercent = 75,
            nowEpochMillis = 3_000L,
        )
        assertFalse(isNew3)
        assertEquals(83, third.bestPercent)
        assertEquals(10, third.bestScore)
        assertTrue(third.passed)
        assertEquals(3, third.attemptCount)
    }

    @Test
    fun generatesBalancedMultiUnitVocabCheckpointAcrossAllThreeModes() {
        val unitIds = listOf("u1", "u2", "u3", "u4")
        val itemsByUnit = unitIds.associateWith { unitId ->
            (1..6).map { idx ->
                VocabItemWithProgress(
                    item = VocabItem(
                        id = "${unitId}_v$idx",
                        level = JlptLevel.N5,
                        unitId = unitId,
                        word = "単語_${unitId}_$idx",
                        reading = "たんご_${unitId}_$idx",
                        romaji = "tango_${unitId}_$idx",
                        meaning = "Meaning $unitId #$idx",
                        partOfSpeech = "noun",
                        exampleJp = null,
                        exampleReading = null,
                        exampleRomaji = null,
                        exampleEn = null,
                        sortOrder = idx,
                    ),
                    status = if (idx == 1) ProgressStatus.LEARNING else ProgressStatus.NEW,
                )
            }
        }

        val questions = MatomeCheckpointGenerator.generateVocabCheckpoint(
            itemsByUnit = itemsByUnit,
            unitIds = unitIds,
            questionCount = 15,
            random = Random(42),
        )

        assertEquals(15, questions.size)
        assertEquals(15, questions.map { it.studyItemId }.toSet().size)

        val countsByUnit = questions.groupingBy { it.question.target.item.unitId }.eachCount()
        assertEquals(listOf(3, 4, 4, 4), countsByUnit.values.sorted())

        val directions = questions.map { it.question.direction }.toSet()
        assertEquals(
            setOf(
                VocabQuizDirection.JP_TO_MEANING,
                VocabQuizDirection.MEANING_TO_JP,
                VocabQuizDirection.AUDIO_TO_MEANING,
            ),
            directions,
        )

        questions.forEach { q ->
            assertEquals(4, q.question.options.size)
            assertEquals(1, q.question.options.count { it.isCorrect })
        }
    }

    @Test
    fun generatesBalancedKanjiAndGrammarCheckpointsAndRebuildsMissed() {
        val unitIds = listOf("u1", "u2", "u3", "u4")
        val kanjiByUnit = unitIds.associateWith { unitId ->
            (1..5).map { idx ->
                KanjiItemWithProgress(
                    item = KanjiItem(
                        id = "${unitId}_k$idx",
                        level = JlptLevel.N5,
                        unitId = unitId,
                        character = "${unitId.last()}$idx",
                        meaning = "KanjiMeaning_${unitId}_$idx",
                        onyomi = listOf("オン_${unitId}_$idx"),
                        kunyomi = listOf("くん_${unitId}_$idx"),
                        strokeCount = idx + 2,
                        radicalHint = null,
                        examples = emptyList(),
                        sortOrder = idx,
                    ),
                )
            }
        }

        val kanjiQuestions = MatomeCheckpointGenerator.generateKanjiCheckpoint(
            itemsByUnit = kanjiByUnit,
            unitIds = unitIds,
            questionCount = 12,
            random = Random(7),
        )
        assertEquals(12, kanjiQuestions.size)
        assertEquals(12, kanjiQuestions.map { it.studyItemId }.toSet().size)
        assertEquals(listOf(3, 3, 3, 3), kanjiQuestions.groupingBy { it.question.target.item.unitId }.eachCount().values.sorted())
        assertEquals(
            setOf(KanjiQuizDirection.KANJI_TO_MEANING, KanjiQuizDirection.KANJI_TO_READING),
            kanjiQuestions.map { it.question.direction }.toSet(),
        )

        val grammarByUnit = unitIds.associateWith { unitId ->
            (1..4).map { idx ->
                val prompts = if (idx == 4) {
                    emptyList() // Verify safe fallback to MEANING_TO_PATTERN
                } else {
                    listOf(
                        GrammarQuizPrompt(
                            sentenceJp = "私___学生です ($unitId $idx)。",
                            sentenceReading = "わたし___がくせいです。",
                            sentenceRomaji = "Watashi ___ gakusei desu.",
                            sentenceEn = "I am a student.",
                            correctAnswer = "は",
                            distractors = listOf("を", "で", "へ"),
                        ),
                    )
                }
                GrammarItemWithProgress(
                    item = GrammarItem(
                        id = "${unitId}_g$idx",
                        level = JlptLevel.N5,
                        unitId = unitId,
                        pattern = "〜パターン_${unitId}_$idx",
                        title = "Grammar $unitId $idx",
                        shortMeaning = "Meaning $unitId $idx",
                        formation = "N + pattern",
                        explanation = "Explanation",
                        examples = listOf(GrammarExample("例文", "れいぶん", "Reibun", "Example")),
                        quizPrompts = prompts,
                        sortOrder = idx,
                    ),
                )
            }
        }

        val grammarQuestions = MatomeCheckpointGenerator.generateGrammarCheckpoint(
            itemsByUnit = grammarByUnit,
            unitIds = unitIds,
            questionCount = 12,
            random = Random(99),
        )
        assertEquals(12, grammarQuestions.size)
        assertEquals(12, grammarQuestions.map { it.studyItemId }.toSet().size)
        assertEquals(
            setOf(GrammarQuizMode.FILL_BLANK, GrammarQuizMode.MEANING_TO_PATTERN),
            grammarQuestions.map { it.question.mode }.toSet(),
        )

        val missed = listOf(
            MatomeMissedItem(kanjiQuestions[0], "prompt 1", "wrong", "right"),
            MatomeMissedItem(kanjiQuestions[0], "prompt 1 dup", "wrong", "right"),
            MatomeMissedItem(grammarQuestions[0], "prompt 2", "wrong", "right"),
        )
        val rebuilt = MatomeCheckpointGenerator.rebuildMissedQuestions(missed, random = Random(1))
        assertEquals(2, rebuilt.size)
    }
}
