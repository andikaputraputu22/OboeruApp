package com.acs.oboeruapp.features.jlpt.domain.model

enum class JlptLevel(
    val code: String,
    val displayLabel: String,
) {
    N5(code = "N5", displayLabel = "JLPT N5"),
    N4(code = "N4", displayLabel = "JLPT N4"),
    N3(code = "N3", displayLabel = "JLPT N3"),
    N2(code = "N2", displayLabel = "JLPT N2"),
    N1(code = "N1", displayLabel = "JLPT N1");

    companion object {
        fun fromString(value: String?): JlptLevel =
            entries.firstOrNull { it.code.equals(value, ignoreCase = true) } ?: N5
    }
}

enum class JlptModuleType(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val isCoreStudyModule: Boolean,
    val isAvailable: Boolean,
) {
    VOCABULARY(
        label = "Vocabulary",
        shortLabel = "Vocab",
        subtitle = "Essential words in bite-sized units",
        isCoreStudyModule = true,
        isAvailable = true,
    ),
    KANJI(
        label = "Kanji",
        shortLabel = "Kanji",
        subtitle = "Core characters, readings & examples",
        isCoreStudyModule = true,
        isAvailable = true,
    ),
    GRAMMAR(
        label = "Grammar",
        shortLabel = "Grammar",
        subtitle = "Sentence patterns & practice exercises",
        isCoreStudyModule = true,
        isAvailable = true,
    ),
    READING(
        label = "Reading · Dokkai",
        shortLabel = "Dokkai",
        subtitle = "Short passages & comprehension",
        isCoreStudyModule = false,
        isAvailable = true,
    ),
    LISTENING(
        label = "Listening · Choukai",
        shortLabel = "Choukai",
        subtitle = "JLPT-style listening comprehension",
        isCoreStudyModule = false,
        isAvailable = false,
    );

    companion object {
        val coreModules: List<JlptModuleType> = entries.filter { it.isCoreStudyModule }
        val activeModules: List<JlptModuleType> = entries.filter { it.isAvailable }
        val upcomingModules: List<JlptModuleType> = entries.filter { !it.isAvailable }

        fun fromString(value: String?): JlptModuleType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: VOCABULARY
    }
}

data class CurriculumUnit(
    val id: String,
    val level: JlptLevel,
    val moduleType: JlptModuleType,
    val unitNumber: Int,
    val title: String,
    val subtitle: String,
    val itemCount: Int,
    val isFree: Boolean,
    val sortOrder: Int,
)

data class CurriculumUnitWithProgress(
    val unit: CurriculumUnit,
    val masteredCount: Int = 0,
    val learningCount: Int = 0,
    val actualItemCount: Int = unit.itemCount,
    val isUnlocked: Boolean = true,
) {
    val totalCount: Int
        get() = if (actualItemCount > 0) actualItemCount else unit.itemCount

    val progressFraction: Float
        get() = if (totalCount <= 0) {
            0f
        } else {
            (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val masteryPercent: Int
        get() = (progressFraction * 100f).toInt()

    val isCompleted: Boolean
        get() = totalCount > 0 && masteredCount >= totalCount
}

data class JlptModuleSummary(
    val level: JlptLevel,
    val moduleType: JlptModuleType,
    val masteredCount: Int = 0,
    val learningCount: Int = 0,
    val totalCount: Int = 0,
    val unitCount: Int = 0,
) {
    val progressFraction: Float
        get() = if (totalCount <= 0) {
            0f
        } else {
            (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    val masteryPercent: Int
        get() = (progressFraction * 100f).toInt()
}

data class ActiveModuleUnit(
    val unit: CurriculumUnit,
    val allUnitsCompleted: Boolean = false,
) {
    val shortTag: String
        get() = "Unit ${unit.unitNumber}"

    val displayLabel: String
        get() = if (allUnitsCompleted) {
            "All units mastered"
        } else {
            "Up next: Unit ${unit.unitNumber} · ${unit.title}"
        }
}
