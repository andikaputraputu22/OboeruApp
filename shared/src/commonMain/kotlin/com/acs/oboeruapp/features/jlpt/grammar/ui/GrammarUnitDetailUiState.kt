package com.acs.oboeruapp.features.jlpt.grammar.ui

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress

enum class GrammarListFilter(val label: String) {
    ALL("All"),
    UNMASTERED("To Learn"),
    MASTERED("Mastered"),
}

data class GrammarUnitDetailUiState(
    val isLoading: Boolean = true,
    val unit: CurriculumUnit? = null,
    val allItems: List<GrammarItemWithProgress> = emptyList(),
    val selectedFilter: GrammarListFilter = GrammarListFilter.ALL,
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

    val filteredItems: List<GrammarItemWithProgress>
        get() = when (selectedFilter) {
            GrammarListFilter.ALL -> allItems
            GrammarListFilter.UNMASTERED -> allItems.filter { it.status != ProgressStatus.MASTERED }
            GrammarListFilter.MASTERED -> allItems.filter { it.status == ProgressStatus.MASTERED }
        }

    val selectedIndex: Int
        get() = selectedItemId?.let { id -> allItems.indexOfFirst { it.item.id == id } } ?: -1

    val selectedItem: GrammarItemWithProgress?
        get() = selectedIndex.takeIf { it in allItems.indices }?.let { allItems[it] }

    val hasPreviousLesson: Boolean
        get() = selectedIndex > 0

    val hasNextLesson: Boolean
        get() = selectedIndex in 0 until allItems.lastIndex

    val masteryFraction: Float
        get() = if (totalCount == 0) {
            0f
        } else {
            (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val masteryPercent: Int
        get() = (masteryFraction * 100f).toInt()
}
