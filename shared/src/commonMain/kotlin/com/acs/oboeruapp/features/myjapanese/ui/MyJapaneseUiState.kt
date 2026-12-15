package com.acs.oboeruapp.features.myjapanese.ui

import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.myjapanese.StudyStatistics

enum class MyJapaneseTab(val label: String) {
    CURRICULUM("Curriculum"),
    STATISTICS("Statistics"),
}

enum class CurriculumLevel(
    val shortLabel: String,
    val isAvailable: Boolean,
) {
    KANA(shortLabel = "Kana", isAvailable = true),
    N5(shortLabel = "N5", isAvailable = true),
    N4(shortLabel = "N4", isAvailable = false),
    N3(shortLabel = "N3", isAvailable = false),
    N2(shortLabel = "N2", isAvailable = false),
    N1(shortLabel = "N1", isAvailable = false);
}

data class KanaTopicCatalogItem(
    val script: KanaScript,
    val topic: DeckTopic,
    val title: String,
    val emblem: String,
    val subtitle: String,
    val masteredCount: Int,
    val learningCount: Int,
    val totalCount: Int,
    val pinnedBlockIdsByActivity: Map<DeckActivityType, String> = emptyMap(),
) {
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    val masteryPercent: Int
        get() = (progressFraction * 100f).toInt()
}

data class MyJapaneseUiState(
    val isLoading: Boolean = true,
    val selectedTab: MyJapaneseTab = MyJapaneseTab.CURRICULUM,
    val selectedLevel: CurriculumLevel = CurriculumLevel.KANA,
    val kanaTopics: List<KanaTopicCatalogItem> = emptyList(),
    val totalKanaMastered: Int = 0,
    val totalKanaLearning: Int = 0,
    val totalKanaCount: Int = 208,
    val kanaDueReviewCount: Int = 0,
    val n5ModuleSummaries: List<JlptModuleSummary> = emptyList(),
    val n5DueReviewCount: Int = 0,
    val n5MockTestResult: MatomeResultRecord? = null,
    val reviewBlockId: String? = null,
    val statistics: StudyStatistics = StudyStatistics(),
) {
    val overallKanaFraction: Float
        get() = if (totalKanaCount == 0) {
            0f
        } else {
            (totalKanaMastered.toFloat() / totalKanaCount.toFloat()).coerceIn(0f, 1f)
        }

    val overallKanaPercent: Int
        get() = (overallKanaFraction * 100f).toInt()

    val totalN5Mastered: Int
        get() = n5ModuleSummaries.sumOf { it.masteredCount }

    val totalN5Learning: Int
        get() = n5ModuleSummaries.sumOf { it.learningCount }

    val totalN5Count: Int
        get() = n5ModuleSummaries.sumOf { it.totalCount }

    val overallN5Fraction: Float
        get() = if (totalN5Count == 0) {
            0f
        } else {
            (totalN5Mastered.toFloat() / totalN5Count.toFloat()).coerceIn(0f, 1f)
        }

    val overallN5Percent: Int
        get() = (overallN5Fraction * 100f).toInt()
}
