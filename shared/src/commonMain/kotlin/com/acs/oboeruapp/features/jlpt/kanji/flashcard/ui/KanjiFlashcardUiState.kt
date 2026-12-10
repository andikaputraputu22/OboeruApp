package com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardFilter
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardFilterCounts
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints

data class KanjiFlashcardUiState(
    val isLoading: Boolean = true,
    val unit: CurriculumUnit? = null,
    val showFurigana: Boolean = true,
    val selectedFilter: KanjiFlashcardFilter = KanjiFlashcardFilter.ALL,
    val filterCounts: KanjiFlashcardFilterCounts = KanjiFlashcardFilterCounts(),
    val currentCard: KanjiItemWithProgress? = null,
    val cardTransitionKey: Int = 0,
    val isFlipped: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val intervalHints: SrsIntervalHints? = null,
    val completedCards: Int = 0,
    val totalCards: Int = 0,
    val againCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0,
    val isSessionComplete: Boolean = false,
    val isEmptyFilter: Boolean = false,
) {
    val progressFraction: Float
        get() = if (totalCards <= 0) {
            0f
        } else {
            (completedCards.toFloat() / totalCards.toFloat()).coerceIn(0f, 1f)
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
