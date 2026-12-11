package com.acs.oboeruapp.features.review.ui

import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import com.acs.oboeruapp.features.review.domain.model.ReviewCard

data class ReviewUiState(
    val isLoading: Boolean = true,
    val showFurigana: Boolean = true,
    val currentCard: ReviewCard? = null,
    val cardTransitionKey: Int = 0,
    val isFlipped: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val intervalHints: SrsIntervalHints? = null,
    val completedCards: Int = 0,
    val totalDueCards: Int = 0,
    val againCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0,
    val isAllCaughtUp: Boolean = false,
    val isSessionComplete: Boolean = false,
) {
    val progressFraction: Float
        get() = when {
            isAllCaughtUp || isSessionComplete -> 1f
            totalDueCards == 0 -> 0f
            else -> (completedCards.toFloat() / totalDueCards.toFloat()).coerceIn(0f, 1f)
        }

    val totalRatings: Int
        get() = againCount + goodCount + easyCount

    val accuracyPercent: Int
        get() = if (totalRatings == 0) {
            100
        } else {
            (((goodCount + easyCount).toFloat() / totalRatings.toFloat()) * 100f).toInt()
        }
}
