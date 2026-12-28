package com.acs.oboeruapp.features.jlpt.vocab.ui

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress

enum class VocabListFilter(val label: String) {
    ALL("All"),
    UNMASTERED("To Learn"),
    MASTERED("Mastered"),
}

data class VocabUnitDetailUiState(
    val isLoading: Boolean = true,
    val unit: CurriculumUnit? = null,
    val allItems: List<VocabItemWithProgress> = emptyList(),
    val selectedFilter: VocabListFilter = VocabListFilter.ALL,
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

    val filteredItems: List<VocabItemWithProgress>
        get() = when (selectedFilter) {
            VocabListFilter.ALL -> allItems
            VocabListFilter.UNMASTERED -> allItems.filter { it.status != ProgressStatus.MASTERED }
            VocabListFilter.MASTERED -> allItems.filter { it.status == ProgressStatus.MASTERED }
        }

    val selectedIndex: Int
        get() = selectedItemId?.let { id -> allItems.indexOfFirst { it.item.id == id } } ?: -1

    val selectedItem: VocabItemWithProgress?
        get() = selectedIndex.takeIf { it in allItems.indices }?.let { allItems[it] }

    val hasPreviousItem: Boolean
        get() = selectedIndex > 0

    val hasNextItem: Boolean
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
