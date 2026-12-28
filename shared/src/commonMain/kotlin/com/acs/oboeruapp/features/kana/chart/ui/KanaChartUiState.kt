package com.acs.oboeruapp.features.kana.chart.ui

import com.acs.oboeruapp.features.kana.chart.KanaChartRow
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript

data class KanaChartUiState(
    val isLoading: Boolean = true,
    val selectedScript: KanaScript = KanaScript.HIRAGANA,
    val selectedCategory: KanaCategory = KanaCategory.BASIC,
    val columnHeaders: List<String> = listOf("A", "I", "U", "E", "O"),
    val rows: List<KanaChartRow> = emptyList(),
    val orderedCategoryItems: List<KanaItemWithProgress> = emptyList(),
    val masteredCount: Int = 0,
    val learningCount: Int = 0,
    val totalCount: Int = 0,
    val selectedItemId: String? = null,
) {
    val selectedIndex: Int
        get() = selectedItemId?.let { id ->
            orderedCategoryItems.indexOfFirst { it.item.id == id }
        } ?: -1

    val selectedItem: KanaItemWithProgress?
        get() = selectedIndex.takeIf { it in orderedCategoryItems.indices }
            ?.let { orderedCategoryItems[it] }

    val categoryTotalCount: Int
        get() = orderedCategoryItems.size

    val hasPreviousItem: Boolean
        get() = selectedIndex > 0

    val hasNextItem: Boolean
        get() = selectedIndex in 0 until orderedCategoryItems.lastIndex

    val masteryFraction: Float
        get() = if (totalCount == 0) 0f else (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}
