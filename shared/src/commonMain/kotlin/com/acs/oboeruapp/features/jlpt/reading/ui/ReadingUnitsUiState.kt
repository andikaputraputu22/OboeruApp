package com.acs.oboeruapp.features.jlpt.reading.ui

import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingUnitSection

enum class ReadingListFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    COMPLETED("Completed"),
}

data class ReadingUnitsUiState(
    val isLoading: Boolean = true,
    val level: JlptLevel = JlptLevel.N5,
    val sections: List<ReadingUnitSection> = emptyList(),
    val selectedFilter: ReadingListFilter = ReadingListFilter.ALL,
    val showFurigana: Boolean = true,
    val previewPassageId: String? = null,
) {
    val totalPassages: Int
        get() = sections.sumOf { it.passages.size }

    val completedPassages: Int
        get() = sections.sumOf { section -> section.passages.count { it.isCompleted } }

    val unreadPassages: Int
        get() = (totalPassages - completedPassages).coerceAtLeast(0)

    val totalQuestions: Int
        get() = sections.sumOf { section -> section.passages.sumOf { it.passage.questions.size } }

    val progressFraction: Float
        get() = if (totalPassages <= 0) {
            0f
        } else {
            (completedPassages.toFloat() / totalPassages.toFloat()).coerceIn(0f, 1f)
        }

    val masteryPercent: Int
        get() = (progressFraction * 100f).toInt()

    val filteredSections: List<ReadingUnitSection>
        get() = when (selectedFilter) {
            ReadingListFilter.ALL -> sections.filter { it.passages.isNotEmpty() }
            ReadingListFilter.UNREAD -> sections.mapNotNull { section ->
                val unread = section.passages.filter { !it.isCompleted }
                if (unread.isEmpty()) null else section.copy(passages = unread)
            }

            ReadingListFilter.COMPLETED -> sections.mapNotNull { section ->
                val completed = section.passages.filter { it.isCompleted }
                if (completed.isEmpty()) null else section.copy(passages = completed)
            }
        }

    val previewPassage: ReadingPassageWithProgress?
        get() {
            val targetId = previewPassageId ?: return null
            return sections.firstNotNullOfOrNull { section ->
                section.passages.firstOrNull { it.passage.id == targetId }
            }
        }
}
