package com.acs.oboeruapp.features.jlpt.reading.ui

import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizSummary
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion

enum class ReadingPhase {
    READ,
    QUIZ,
    SUMMARY,
}

data class ReadingPassageUiState(
    val isLoading: Boolean = true,
    val passageWithProgress: ReadingPassageWithProgress? = null,
    val unitNumber: Int? = null,
    val unitTitle: String? = null,
    val nextPassageId: String? = null,
    val showFurigana: Boolean = true,
    val showTranslation: Boolean = false,
    val showPassageReferenceInQuiz: Boolean = false,
    val phase: ReadingPhase = ReadingPhase.READ,
    val currentQuestionIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val quizSummary: ReadingQuizSummary? = null,
) {
    val questions: List<ReadingQuestion>
        get() = passageWithProgress?.passage?.questions.orEmpty()

    val currentQuestion: ReadingQuestion?
        get() = questions.getOrNull(currentQuestionIndex)

    val currentSelectedOption: Int?
        get() = currentQuestion?.let { selectedAnswers[it.id] }

    val isCurrentQuestionAnswered: Boolean
        get() = currentSelectedOption != null

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentQuestionIndex >= questions.lastIndex

    val quizProgressFraction: Float
        get() {
            if (questions.isEmpty()) return 0f
            val completedSteps = currentQuestionIndex + if (isCurrentQuestionAnswered) 1 else 0
            return (completedSteps.toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
        }

    val isCompleted: Boolean
        get() = passageWithProgress?.isCompleted == true
}
