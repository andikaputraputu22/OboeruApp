package com.acs.oboeruapp.features.jlpt.mocktest

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizOption
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizQuestion
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizOption
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.N5MockTestScorer
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkill
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizOption
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizQuestion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class N5MockTestScorerTest {

    @Test
    fun calculatesPerSkillBreakdownAndOverall70PercentPassThreshold() {
        val vocabQ1 = sampleVocabQuestion("v1")
        val vocabQ2 = sampleVocabQuestion("v2")
        val kanjiQ1 = sampleKanjiQuestion("k1")
        val kanjiQ2 = sampleKanjiQuestion("k2")
        val grammarQ1 = sampleGrammarQuestion("g1")
        val grammarQ2 = sampleGrammarQuestion("g2")
        val readingQ1 = sampleReadingQuestion("r1", correctIndex = 1)
        val readingQ2 = sampleReadingQuestion("r2", correctIndex = 2)
        val readingQ3 = sampleReadingQuestion("r3", correctIndex = 0)
        val readingQ4 = sampleReadingQuestion("r4", correctIndex = 3)

        val questions = listOf(
            vocabQ1, vocabQ2,
            kanjiQ1, kanjiQ2,
            grammarQ1, grammarQ2,
            readingQ1, readingQ2, readingQ3, readingQ4,
        )

        // 7 of 10 correct = exactly 70% -> PASS
        val passingAnswers = mapOf(
            vocabQ1.id to "v1",                                                // correct (Vocab 2/2 = 100%)
            vocabQ2.id to "v2",                                                // correct
            kanjiQ1.id to "k1",                                                // correct (Kanji 1/2 = 50%)
            kanjiQ2.id to "k2_wrong",                                          // wrong
            grammarQ1.id to "g1",                                              // correct (Grammar 1/2 = 50%)
            grammarQ2.id to "g2_wrong",                                        // wrong
            readingQ1.id to N5MockTestScorer.readingOptionId(readingQ1.id, 1), // correct (Reading 3/4 = 75%)
            readingQ2.id to N5MockTestScorer.readingOptionId(readingQ2.id, 2), // correct
            readingQ3.id to N5MockTestScorer.readingOptionId(readingQ3.id, 0), // correct
            readingQ4.id to N5MockTestScorer.readingOptionId(readingQ4.id, 1), // wrong
        )

        val passReport = N5MockTestScorer.evaluateExam(
            questions = questions,
            answers = passingAnswers,
            elapsedSec = 425,
            timedOut = false,
            passThresholdPercent = N5MockTestSpec.PASS_THRESHOLD_PERCENT,
        )

        assertEquals(7, passReport.totalCorrect)
        assertEquals(10, passReport.totalQuestions)
        assertEquals(10, passReport.answeredCount)
        assertEquals(3, passReport.missedCount)
        assertEquals(70, passReport.overallPercent)
        assertTrue(passReport.passed)
        assertFalse(passReport.timedOut)
        assertEquals(425, passReport.elapsedSec)

        val scoreBySkill = passReport.skillScores.associateBy { it.skill }
        assertEquals(100, scoreBySkill[MockTestSkill.VOCAB]?.percent)
        assertEquals(50, scoreBySkill[MockTestSkill.KANJI]?.percent)
        assertEquals(50, scoreBySkill[MockTestSkill.GRAMMAR]?.percent)
        assertEquals(75, scoreBySkill[MockTestSkill.READING]?.percent)

        // Verify Romaji metadata is populated cleanly for Review Answers
        val grammarReview = passReport.reviewItems.first { it.question.id == grammarQ1.id }
        assertEquals("~ wa ~ desu", grammarReview.correctRomaji)
        val missedReadingReview = passReport.reviewItems.first { it.question.id == readingQ4.id }
        assertEquals("Shitsumon r4", missedReadingReview.romajiHint)
        assertEquals("kotae B", missedReadingReview.chosenRomaji)
        assertEquals("kotae D", missedReadingReview.correctRomaji)

        // 6 of 10 correct = 60% -> FAIL (with 1 unanswered question simulating timeout)
        val failingAnswers = passingAnswers - vocabQ2.id
        val failReport = N5MockTestScorer.evaluateExam(
            questions = questions,
            answers = failingAnswers,
            elapsedSec = N5MockTestSpec.TIMED_DURATION_SEC,
            timedOut = true,
        )

        assertEquals(6, failReport.totalCorrect)
        assertEquals(9, failReport.answeredCount)
        assertEquals(60, failReport.overallPercent)
        assertFalse(failReport.passed)
        assertTrue(failReport.timedOut)

        val unansweredReview = failReport.reviewItems.first { it.question.id == vocabQ2.id }
        assertFalse(unansweredReview.isCorrect)
        assertNull(unansweredReview.chosenOptionId)
        assertNull(unansweredReview.chosenLabel)
    }

    @Test
    fun handlesEmptyExamAndFormatsDurationSafely() {
        val emptyReport = N5MockTestScorer.evaluateExam(
            questions = emptyList(),
            answers = emptyMap(),
            elapsedSec = -10,
            timedOut = false,
        )

        assertEquals(0, emptyReport.totalQuestions)
        assertEquals(0, emptyReport.totalCorrect)
        assertEquals(0, emptyReport.overallPercent)
        assertEquals(0, emptyReport.elapsedSec)
        assertFalse(emptyReport.passed)
        assertEquals(4, emptyReport.skillScores.size)

        assertEquals("00:00", N5MockTestScorer.formatDuration(-5))
        assertEquals("00:00", N5MockTestScorer.formatDuration(0))
        assertEquals("02:05", N5MockTestScorer.formatDuration(125))
        assertEquals("15:00", N5MockTestScorer.formatDuration(900))
    }

    private fun sampleVocabQuestion(id: String): MockTestQuestion.Vocab {
        val item = VocabItemWithProgress(
            item = VocabItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_vocab_u01",
                word = "本_$id",
                reading = "ほん",
                romaji = "hon",
                meaning = "book_$id",
                partOfSpeech = "noun",
                exampleJp = "本を読みます。",
                exampleReading = "ほんをよみます。",
                exampleRomaji = "Hon o yomimasu.",
                exampleEn = "I read a book.",
                sortOrder = 1,
            ),
            status = ProgressStatus.NEW,
        )
        return MockTestQuestion.Vocab(
            VocabQuizQuestion(
                target = item,
                direction = VocabQuizDirection.JP_TO_MEANING,
                options = listOf(
                    VocabQuizOption(itemId = id, primaryLabel = "book_$id", isCorrect = true),
                    VocabQuizOption(itemId = "${id}_wrong", primaryLabel = "pen", isCorrect = false),
                ),
            )
        )
    }

    private fun sampleKanjiQuestion(id: String): MockTestQuestion.Kanji {
        val item = KanjiItemWithProgress(
            item = KanjiItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_kanji_u01",
                character = "日",
                meaning = "day_$id",
                onyomi = listOf("ニチ"),
                kunyomi = listOf("ひ"),
                strokeCount = 4,
                radicalHint = null,
                examples = emptyList(),
                sortOrder = 1,
            ),
        )
        return MockTestQuestion.Kanji(
            KanjiQuizQuestion(
                target = item,
                direction = KanjiQuizDirection.KANJI_TO_MEANING,
                options = listOf(
                    KanjiQuizOption(itemId = id, primaryLabel = "day_$id", isCorrect = true),
                    KanjiQuizOption(itemId = "${id}_wrong", primaryLabel = "moon", isCorrect = false),
                ),
            )
        )
    }

    private fun sampleGrammarQuestion(id: String): MockTestQuestion.Grammar {
        val item = GrammarItemWithProgress(
            item = GrammarItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_grammar_u01",
                pattern = "〜は〜です",
                title = "Topic marker",
                shortMeaning = "A is B",
                formation = "N1 + は + N2 + です",
                explanation = "Basic copula",
                examples = listOf(GrammarExample("私は学生です。", "わたしはがくせいです。", "Watashi wa gakusei desu.", "I am a student.")),
                quizPrompts = emptyList(),
                sortOrder = 1,
            ),
        )
        return MockTestQuestion.Grammar(
            GrammarQuizQuestion(
                target = item,
                mode = GrammarQuizMode.MEANING_TO_PATTERN,
                clozePrompt = null,
                options = listOf(
                    GrammarQuizOption(optionId = id, label = "〜は〜です", isCorrect = true),
                    GrammarQuizOption(optionId = "${id}_wrong", label = "〜を〜ます", isCorrect = false),
                ),
            )
        )
    }

    private fun sampleReadingQuestion(id: String, correctIndex: Int): MockTestQuestion.Reading {
        val question = ReadingQuestion(
            id = id,
            promptJp = "質問_$id",
            promptReading = "しつもん_$id",
            promptEn = "Question $id",
            options = listOf(
                ReadingQuestionOption("答えA", "こたえA", "Answer A", "kotae A"),
                ReadingQuestionOption("答えB", "こたえB", "Answer B", "kotae B"),
                ReadingQuestionOption("答えC", "こたえC", "Answer C", "kotae C"),
                ReadingQuestionOption("答えD", "こたえD", "Answer D", "kotae D"),
            ),
            correctIndex = correctIndex,
            explanation = "Explanation for $id",
            promptRomaji = "Shitsumon $id",
        )
        val passage = ReadingPassage(
            id = "p_$id",
            level = JlptLevel.N5,
            unitId = "n5_reading_u01",
            title = "メモ",
            titleReading = "めも",
            titleEn = "Memo",
            category = "Memo",
            readingTimeSec = 45,
            paragraphs = listOf(ReadingParagraph("こんにちは。", "こんにちは。", "Konnichiwa.", "Hello.")),
            keyVocabulary = emptyList(),
            questions = listOf(question),
            sortOrder = 1,
        )
        return MockTestQuestion.Reading(
            passage = passage,
            question = question,
            passageIndex = 1,
            questionNumberInPassage = 1,
            totalQuestionsInPassage = 1,
        )
    }
}
