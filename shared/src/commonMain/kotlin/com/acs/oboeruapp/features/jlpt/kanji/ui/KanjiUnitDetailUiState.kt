package com.acs.oboeruapp.features.jlpt.kanji.ui

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress

enum class KanjiListFilter(val label: String) {
    ALL("All"),
    UNMASTERED("To Learn"),
    MASTERED("Mastered"),
}

data class KanjiUnitDetailUiState(
    val isLoading: Boolean = true,
    val unit: CurriculumUnit? = null,
    val allItems: List<KanjiItemWithProgress> = emptyList(),
    val selectedFilter: KanjiListFilter = KanjiListFilter.ALL,
    val showFurigana: Boolean = true,
    val selectedItemId: String? = null,
) {
    val totalCount: Int
        get() = allItems.size

    val masteredCount: Int
        get() = allItems.count { it.status == ProgressStatus.MASTERED }

    val learningCount: Int
        get() = allItems.count { it.status == ProgressStatus.LEARNING }

    val unmasteredCount: Int
        get() = totalCount - masteredCount

    val filteredItems: List<KanjiItemWithProgress>
        get() = when (selectedFilter) {
            KanjiListFilter.ALL -> allItems
            KanjiListFilter.UNMASTERED -> allItems.filter { it.status != ProgressStatus.MASTERED }
            KanjiListFilter.MASTERED -> allItems.filter { it.status == ProgressStatus.MASTERED }
        }

    val selectedItem: KanjiItemWithProgress?
        get() = selectedItemId?.let { id -> allItems.firstOrNull { it.item.id == id } }

    val masteryFraction: Float
        get() = if (totalCount == 0) {
            0f
        } else {
            (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val masteryPercent: Int
        get() = (masteryFraction * 100f).toInt()
}
