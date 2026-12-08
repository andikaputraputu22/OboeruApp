package com.acs.oboeruapp.features.jlpt.vocab.quiz.ui

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizMissedItem
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizQuestion

data class VocabQuizUiState(
    val isLoading: Boolean = true,
    val unit: CurriculumUnit? = null,
    val showFurigana: Boolean = true,
    val direction: VocabQuizDirection = VocabQuizDirection.JP_TO_MEANING,
    val isMissedReviewMode: Boolean = false,
    val currentQuestion: VocabQuizQuestion? = null,
    val questionTransitionKey: Int = 0,
    val selectedOptionId: String? = null,
    val isLastQuestion: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val correctCount: Int = 0,
    val missedItems: List<VocabQuizMissedItem> = emptyList(),
    val isSessionComplete: Boolean = false,
    val isEmptyUnit: Boolean = false,
) {
    val hasAnsweredCurrent: Boolean
        get() = selectedOptionId != null

    val wrongCount: Int
        get() = missedItems.size

    val progressFraction: Float
        get() = if (totalCount <= 0) {
            0f
        } else {
            (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val accuracyPercent: Int
        get() = if (completedCount <= 0) {
            100
        } else {
            ((correctCount.toFloat() / completedCount.toFloat()) * 100f).toInt()
        }
}
