package com.acs.oboeruapp.features.jlpt.reading

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizEvaluator
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingPassageUiState
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReadingQuizEvaluatorTest {

    private fun sampleQuestion(id: String, correctIndex: Int = 1): ReadingQuestion =
        ReadingQuestion(
            id = id,
            promptJp = "質問$id",
            promptReading = "しつもん$id",
            promptEn = "Question $id",
            options = listOf(
                ReadingQuestionOption("選択肢A", "せんたくしA", "Option A"),
                ReadingQuestionOption("選択肢B", "せんたくしB", "Option B"),
                ReadingQuestionOption("選択肢C", "せんたくしC", "Option C"),
                ReadingQuestionOption("選択肢D", "せんたくしD", "Option D"),
            ),
            correctIndex = correctIndex,
            explanation = "Explanation for $id.",
        )

    private fun samplePassage(id: String, questions: List<ReadingQuestion>, sortOrder: Int = 0): ReadingPassage =
        ReadingPassage(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_reading_u01",
            title = "タイトル$id",
            titleReading = "たいとる$id",
            titleEn = "Title $id",
            category = "Memo",
            readingTimeSec = 60,
            paragraphs = listOf(ReadingParagraph("こんにちは。", "こんにちは。", "Konnichiwa.", "Hello.")),
            keyVocabulary = emptyList(),
            questions = questions,
            sortOrder = sortOrder,
        )

    @Test
    fun evaluatesPassingAndFailingScoresAround75PercentThreshold() {
        val fourQuestions = listOf(
            sampleQuestion("q1", correctIndex = 0),
            sampleQuestion("q2", correctIndex = 1),
            sampleQuestion("q3", correctIndex = 2),
            sampleQuestion("q4", correctIndex = 3),
        )

        val exactPass = ReadingQuizEvaluator.evaluate(
            questions = fourQuestions,
            selectedAnswers = mapOf("q1" to 0, "q2" to 1, "q3" to 2, "q4" to 0),
        )
        assertEquals(4, exactPass.totalQuestions)
        assertEquals(3, exactPass.correctCount)
        assertEquals(1, exactPass.wrongCount)
        assertEquals(75, exactPass.accuracyPercent)
        assertTrue(exactPass.passed)

        val belowPass = ReadingQuizEvaluator.evaluate(
            questions = fourQuestions,
            selectedAnswers = mapOf("q1" to 0, "q2" to 1, "q3" to 0, "q4" to 0),
        )
        assertEquals(2, belowPass.correctCount)
        assertEquals(2, belowPass.wrongCount)
        assertEquals(50, belowPass.accuracyPercent)
        assertFalse(belowPass.passed)

        val twoOfThree = ReadingQuizEvaluator.evaluate(
            questions = fourQuestions.take(3),
            selectedAnswers = mapOf("q1" to 0, "q2" to 1, "q3" to 0),
        )
        assertEquals(67, twoOfThree.accuracyPercent)
        assertFalse(twoOfThree.passed)

        val perfectThree = ReadingQuizEvaluator.evaluate(
            questions = fourQuestions.take(3),
            selectedAnswers = mapOf("q1" to 0, "q2" to 1, "q3" to 2),
        )
        assertEquals(100, perfectThree.accuracyPercent)
        assertTrue(perfectThree.passed)
    }

    @Test
    fun handlesEmptyQuestionsMissingAnswersAndOutOfBoundsIndicesSafely() {
        val empty = ReadingQuizEvaluator.evaluate(emptyList(), emptyMap())
        assertEquals(0, empty.totalQuestions)
        assertEquals(0, empty.accuracyPercent)
        assertFalse(empty.passed)
        assertTrue(empty.outcomes.isEmpty())

        val questions = listOf(
            sampleQuestion("q1", correctIndex = 1),
            sampleQuestion("q2", correctIndex = 2),
        )
        val invalid = ReadingQuizEvaluator.evaluate(
            questions = questions,
            selectedAnswers = mapOf("q1" to 99, "q2" to -1),
        )
        assertEquals(0, invalid.correctCount)
        assertEquals(2, invalid.wrongCount)
        assertFalse(invalid.passed)
        assertNull(invalid.outcomes[0].selectedOptionIndex)
        assertNull(invalid.outcomes[1].selectedOptionIndex)
    }

    @Test
    fun findsNextPassageInSequenceSafely() {
        val passages = listOf(
            ReadingPassageWithProgress(samplePassage("p1", emptyList(), 0)),
            ReadingPassageWithProgress(samplePassage("p2", emptyList(), 1)),
            ReadingPassageWithProgress(samplePassage("p3", emptyList(), 2)),
        )

        assertEquals("p2", ReadingQuizEvaluator.findNextPassageId(passages, "p1"))
        assertEquals("p3", ReadingQuizEvaluator.findNextPassageId(passages, "p2"))
        assertNull(ReadingQuizEvaluator.findNextPassageId(passages, "p3"))
        assertNull(ReadingQuizEvaluator.findNextPassageId(passages, "missing"))
    }

    @Test
    fun computesReadingPassageUiStateQuizProgressAndBounds() {
        val questions = listOf(
            sampleQuestion("q1", correctIndex = 0),
            sampleQuestion("q2", correctIndex = 1),
        )
        val passage = ReadingPassageWithProgress(
            passage = samplePassage("p1", questions),
            status = ProgressStatus.MASTERED,
        )

        val initial = ReadingPassageUiState(
            isLoading = false,
            passageWithProgress = passage,
            phase = ReadingPhase.QUIZ,
            currentQuestionIndex = 0,
            selectedAnswers = emptyMap(),
        )
        assertTrue(initial.isCompleted)
        assertEquals("q1", initial.currentQuestion?.id)
        assertFalse(initial.isCurrentQuestionAnswered)
        assertFalse(initial.isLastQuestion)
        assertEquals(0f, initial.quizProgressFraction)

        val answeredFirst = initial.copy(selectedAnswers = mapOf("q1" to 0))
        assertTrue(answeredFirst.isCurrentQuestionAnswered)
        assertEquals(0.5f, answeredFirst.quizProgressFraction)

        val answeredLast = answeredFirst.copy(
            currentQuestionIndex = 1,
            selectedAnswers = mapOf("q1" to 0, "q2" to 1),
        )
        assertTrue(answeredLast.isLastQuestion)
        assertEquals(1f, answeredLast.quizProgressFraction)
    }

    @Test
    fun resolvesExplicitRomajiAndFallsBackToKanaConverter() {
        val withExplicit = ReadingQuestionOption(
            jp = "冷蔵庫の中",
            reading = "れいぞうこのなか",
            en = "Inside the refrigerator",
            romaji = "Reizouko no naka",
        )
        assertEquals("Reizouko no naka", withExplicit.resolvedRomaji)

        val fallback = ReadingQuestionOption(
            jp = "五時",
            reading = "ごじ",
            en = "5 o'clock",
        )
        assertEquals("goji", fallback.resolvedRomaji)

        val question = sampleQuestion("q1").copy(promptRomaji = "Keeki wa doko ni arimasu ka.")
        assertEquals("Keeki wa doko ni arimasu ka.", question.resolvedPromptRomaji)
    }
}
