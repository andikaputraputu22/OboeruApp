package com.acs.oboeruapp.features.kana.quiz.ui

import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.quiz.QuizDirection
import com.acs.oboeruapp.features.kana.quiz.QuizFilter
import com.acs.oboeruapp.features.kana.quiz.QuizMissedItem
import com.acs.oboeruapp.features.kana.quiz.QuizQuestion
import com.acs.oboeruapp.features.kana.quiz.QuizSessionMode

data class KanaQuizUiState(
    val isLoading: Boolean = true,
    val script: KanaScript = KanaScript.HIRAGANA,
    val direction: QuizDirection = QuizDirection.KANA_TO_ROMAJI,
    val selectedFilter: QuizFilter = QuizFilter.ALL_MIX,
    val sessionMode: QuizSessionMode = QuizSessionMode.STANDALONE,
    val tracksFullDailyGoal: Boolean = false,
    val currentQuestion: QuizQuestion? = null,
    val questionTransitionKey: Int = 0,
    val selectedOptionId: String? = null,
    val isLastQuestion: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val sessionAnsweredCount: Int = 0,
    val correctCount: Int = 0,
    val missedItems: List<QuizMissedItem> = emptyList(),
    val isSessionComplete: Boolean = false,
) {
    val hasAnsweredCurrent: Boolean
        get() = selectedOptionId != null

    val wrongCount: Int
        get() = missedItems.size

    val progressFraction: Float
        get() = when {
            sessionMode == QuizSessionMode.FREE_PRACTICE -> 1f
            totalCount == 0 -> 0f
            else -> (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val accuracyPercent: Int
        get() = if (sessionAnsweredCount == 0) {
            100
        } else {
            ((correctCount.toFloat() / sessionAnsweredCount.toFloat()) * 100f).toInt()
        }
}
