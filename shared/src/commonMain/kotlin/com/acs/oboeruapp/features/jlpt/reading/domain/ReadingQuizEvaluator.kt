package com.acs.oboeruapp.features.jlpt.reading.domain

import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import kotlin.math.roundToInt

data class ReadingQuestionOutcome(
    val question: ReadingQuestion,
    val selectedOptionIndex: Int?,
    val isCorrect: Boolean,
)

data class ReadingQuizSummary(
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val accuracyPercent: Int,
    val passed: Boolean,
    val outcomes: List<ReadingQuestionOutcome>,
)

object ReadingQuizEvaluator {

    const val PASS_THRESHOLD_PERCENT = 75

    fun evaluate(
        questions: List<ReadingQuestion>,
        selectedAnswers: Map<String, Int>,
    ): ReadingQuizSummary {
        if (questions.isEmpty()) {
            return ReadingQuizSummary(
                totalQuestions = 0,
                correctCount = 0,
                wrongCount = 0,
                accuracyPercent = 0,
                passed = false,
                outcomes = emptyList(),
            )
        }

        val outcomes = questions.map { question ->
            val selected = selectedAnswers[question.id]
            val isValidSelection = selected != null && selected in question.options.indices
            val isCorrect = isValidSelection && selected == question.correctIndex
            ReadingQuestionOutcome(
                question = question,
                selectedOptionIndex = if (isValidSelection) selected else null,
                isCorrect = isCorrect,
            )
        }

        val correctCount = outcomes.count { it.isCorrect }
        val total = outcomes.size
        val wrongCount = total - correctCount
        val accuracyPercent = ((correctCount * 100.0) / total.toDouble()).roundToInt()

        return ReadingQuizSummary(
            totalQuestions = total,
            correctCount = correctCount,
            wrongCount = wrongCount,
            accuracyPercent = accuracyPercent,
            passed = accuracyPercent >= PASS_THRESHOLD_PERCENT,
            outcomes = outcomes,
        )
    }

    fun findNextPassageId(
        passagesInLevel: List<ReadingPassageWithProgress>,
        currentPassageId: String,
    ): String? {
        val currentIndex = passagesInLevel.indexOfFirst { it.passage.id == currentPassageId }
        if (currentIndex < 0) return null
        return passagesInLevel.getOrNull(currentIndex + 1)?.passage?.id
    }
}
