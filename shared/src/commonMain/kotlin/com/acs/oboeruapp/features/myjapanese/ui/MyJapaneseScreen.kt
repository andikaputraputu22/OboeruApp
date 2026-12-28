package com.acs.oboeruapp.features.myjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.modifier.rememberListEntranceTracker
import com.acs.oboeruapp.core.designsystem.modifier.staggeredEntrance
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import com.acs.oboeruapp.features.myjapanese.MyJapaneseViewModel
import com.acs.oboeruapp.features.myjapanese.StudyStatisticsCalculator
import com.acs.oboeruapp.features.myjapanese.ui.components.CurriculumLevelSelector
import com.acs.oboeruapp.features.myjapanese.ui.components.JlptLevelComingSoonContent
import com.acs.oboeruapp.features.myjapanese.ui.components.JlptModuleCatalogCard
import com.acs.oboeruapp.features.myjapanese.ui.components.KanaTopicActivitiesBottomSheet
import com.acs.oboeruapp.features.myjapanese.ui.components.KanaTopicCatalogCard
import com.acs.oboeruapp.features.myjapanese.ui.components.N5MiniMockTestCard
import com.acs.oboeruapp.features.myjapanese.ui.components.OverallJlptMasteryBanner
import com.acs.oboeruapp.features.myjapanese.ui.components.OverallKanaMasteryBanner
import com.acs.oboeruapp.features.myjapanese.ui.components.StatisticsTabContent
import com.acs.oboeruapp.features.myjapanese.ui.components.UpcomingJlptModulesRow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MyJapaneseScreen(
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onOpenChart: (KanaScript) -> Unit = {},
    onOpenFlashcard: (script: KanaScript, blockId: String?) -> Unit = { _, _ -> },
    onOpenQuiz: (script: KanaScript, blockId: String?) -> Unit = { _, _ -> },
    onOpenReview: (blockId: String?) -> Unit = {},
    onOpenPinBlocks: () -> Unit = {},
    onOpenJlptModule: (level: JlptLevel, moduleType: JlptModuleType) -> Unit = { _, _ -> },
    onOpenN5MockTest: () -> Unit = {},
    requestedTab: MyJapaneseTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
    viewModel: MyJapaneseViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTopicScript by remember { mutableStateOf<KanaScript?>(null) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            viewModel.onTabSelected(requestedTab)
            onRequestedTabConsumed()
        }
    }

    MyJapaneseScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onTabSelected = viewModel::onTabSelected,
        onLevelSelected = viewModel::onLevelSelected,
        onTopicClick = { topic -> activeTopicScript = topic.script },
        onOpenReview = { onOpenReview(uiState.reviewBlockId) },
        onOpenPinBlocks = onOpenPinBlocks,
        onOpenJlptModule = onOpenJlptModule,
        onOpenN5MockTest = onOpenN5MockTest,
    )

    val activeTopic = activeTopicScript?.let { script ->
        uiState.kanaTopics.firstOrNull { it.script == script }
    }
    if (activeTopic != null) {
        KanaTopicActivitiesBottomSheet(
            item = activeTopic,
            onDismiss = { activeTopicScript = null },
            onOpenChart = { onOpenChart(activeTopic.script) },
            onOpenFlashcard = { blockId -> onOpenFlashcard(activeTopic.script, blockId) },
            onOpenQuiz = { blockId -> onOpenQuiz(activeTopic.script, blockId) },
        )
    }
}

@Composable
private fun MyJapaneseScreenContent(
    uiState: MyJapaneseUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onTabSelected: (MyJapaneseTab) -> Unit = {},
    onLevelSelected: (CurriculumLevel) -> Unit = {},
    onTopicClick: (KanaTopicCatalogItem) -> Unit = {},
    onOpenReview: () -> Unit = {},
    onOpenPinBlocks: () -> Unit = {},
    onOpenJlptModule: (level: JlptLevel, moduleType: JlptModuleType) -> Unit = { _, _ -> },
    onOpenN5MockTest: () -> Unit = {},
) {
    val tabOptions = listOf(
        MyJapaneseTab.CURRICULUM to tr("Curriculum", "Kurikulum"),
        MyJapaneseTab.STATISTICS to tr("Statistics", "Statistik"),
    )
    val entranceTracker = rememberListEntranceTracker(uiState.selectedTab, uiState.selectedLevel)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = topBarPadding + 16.dp,
            end = 16.dp,
            bottom = bottomBarPadding + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                val language = LocalAppLanguage.current
                val formattedToday = StudyStatisticsCalculator
                    .formatIsoShortHeaderDate(uiState.statistics.todayIsoDate, language)
                    .ifBlank { uiState.statistics.formattedTodayDate }
                if (formattedToday.isNotBlank()) {
                    Text(
                        text = formattedToday,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = if (uiState.selectedTab == MyJapaneseTab.CURRICULUM) {
                        tr("My Japanese", "Bahasa Jepang")
                    } else {
                        tr("Statistics", "Statistik")
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item(key = "tab_switcher") {
            OboeruSegmentedSwitcher(
                options = tabOptions,
                selectedOption = uiState.selectedTab,
                onOptionSelected = onTabSelected,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }

        if (!uiState.isLoading) {
            when (uiState.selectedTab) {
                MyJapaneseTab.CURRICULUM -> {
                    item(key = "level_selector") {
                        CurriculumLevelSelector(
                            selectedLevel = uiState.selectedLevel,
                            onSelectLevel = onLevelSelected,
                        )
                    }

                    if (uiState.selectedLevel == CurriculumLevel.KANA) {
                        item(key = "overall_mastery_banner") {
                            OverallKanaMasteryBanner(
                                masteredCount = uiState.totalKanaMastered,
                                learningCount = uiState.totalKanaLearning,
                                totalCount = uiState.totalKanaCount,
                                progressFraction = uiState.overallKanaFraction,
                                percent = uiState.overallKanaPercent,
                                dueReviewCount = uiState.kanaDueReviewCount,
                                onReviewClick = onOpenReview,
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, "overall_mastery_banner", 0),
                            )
                        }

                        item(key = "section_modules") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr("MODULES", "MODUL"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Text(
                                    text = tr("+ Pin to Home", "+ Sematkan ke Beranda"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenPinBlocks)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        itemsIndexed(
                            items = uiState.kanaTopics,
                            key = { _, it -> it.script.name },
                        ) { index, topicItem ->
                            KanaTopicCatalogCard(
                                item = topicItem,
                                onClick = { onTopicClick(topicItem) },
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, topicItem.script.name, index + 1),
                            )
                        }
                    } else if (uiState.selectedLevel == CurriculumLevel.N5) {
                        item(key = "n5_overall_mastery_banner") {
                            OverallJlptMasteryBanner(
                                level = JlptLevel.N5,
                                masteredCount = uiState.totalN5Mastered,
                                learningCount = uiState.totalN5Learning,
                                totalCount = uiState.totalN5Count,
                                progressFraction = uiState.overallN5Fraction,
                                percent = uiState.overallN5Percent,
                                dueReviewCount = uiState.n5DueReviewCount,
                                onReviewClick = onOpenReview,
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, "n5_overall_mastery_banner", 0),
                            )
                        }

                        item(key = "n5_section_core") {
                            Text(
                                text = tr("STUDY MODULES", "MODUL BELAJAR"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
                            )
                        }

                        val activeSummaries = uiState.n5ModuleSummaries.ifEmpty {
                            JlptModuleType.activeModules.map { JlptModuleSummary(JlptLevel.N5, it) }
                        }
                        itemsIndexed(
                            items = activeSummaries,
                            key = { _, it -> "n5_module_${it.moduleType.name}" },
                        ) { index, moduleSummary ->
                            JlptModuleCatalogCard(
                                summary = moduleSummary,
                                onClick = {
                                    onOpenJlptModule(moduleSummary.level, moduleSummary.moduleType)
                                },
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(
                                        entranceTracker,
                                        "n5_module_${moduleSummary.moduleType.name}",
                                        index + 1,
                                    ),
                            )
                        }

                        item(key = "n5_section_mock_test") {
                            Text(
                                text = tr("EXAM SIMULATION", "SIMULASI UJIAN"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
                            )
                        }

                        item(key = "n5_mini_mock_test_card") {
                            N5MiniMockTestCard(
                                result = uiState.n5MockTestResult,
                                onClick = onOpenN5MockTest,
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, "n5_mini_mock_test_card", 5),
                            )
                        }

                        if (JlptModuleType.upcomingModules.isNotEmpty()) {
                            item(key = "n5_section_upcoming") {
                                Text(
                                    text = tr("COMING NEXT", "SEGERA HADIR"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
                                )
                            }

                            item(key = "n5_upcoming_modules") {
                                UpcomingJlptModulesRow(
                                    modules = JlptModuleType.upcomingModules,
                                )
                            }
                        }
                    } else {
                        item(key = "jlpt_level_${uiState.selectedLevel.name}") {
                            JlptLevelComingSoonContent(
                                level = uiState.selectedLevel,
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, "jlpt_level_${uiState.selectedLevel.name}", 0),
                            )
                        }
                    }
                }

                MyJapaneseTab.STATISTICS -> {
                    item(key = "statistics_body") {
                        StatisticsTabContent(
                            statistics = uiState.statistics,
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(entranceTracker, "statistics_body", 0),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun MyJapaneseCurriculumPreview() {
    val sampleTopics = listOf(
        KanaTopicCatalogItem(
            script = KanaScript.HIRAGANA,
            topic = DeckTopic.HIRAGANA,
            title = "Hiragana",
            emblem = "あ",
            subtitle = "Basic, Dakuten & Yoon",
            masteredCount = 38,
            learningCount = 12,
            totalCount = 104,
            pinnedBlockIdsByActivity = mapOf(
                DeckActivityType.CHART to "b1",
                DeckActivityType.FLASHCARD to "b2",
            ),
        ),
        KanaTopicCatalogItem(
            script = KanaScript.KATAKANA,
            topic = DeckTopic.KATAKANA,
            title = "Katakana",
            emblem = "ア",
            subtitle = "Loanwords & foreign sounds",
            masteredCount = 14,
            learningCount = 6,
            totalCount = 104,
            pinnedBlockIdsByActivity = emptyMap(),
        ),
    )

    OboeruTheme {
        MyJapaneseScreenContent(
            uiState = MyJapaneseUiState(
                isLoading = false,
                selectedTab = MyJapaneseTab.CURRICULUM,
                selectedLevel = CurriculumLevel.KANA,
                kanaTopics = sampleTopics,
                totalKanaMastered = 52,
                totalKanaLearning = 18,
                totalKanaCount = 208,
                kanaDueReviewCount = 5,
                statistics = StudyStatisticsCalculator.calculate(
                    dailyActivity = emptyList(),
                    practiceTotals = PracticeAccuracyTotals(),
                    todayIsoDate = "2026-12-01",
                ),
            ),
        )
    }
}

@Preview
@Composable
private fun MyJapaneseJlptPreview() {
    OboeruTheme {
        MyJapaneseScreenContent(
            uiState = MyJapaneseUiState(
                isLoading = false,
                selectedTab = MyJapaneseTab.CURRICULUM,
                selectedLevel = CurriculumLevel.N5,
                statistics = StudyStatisticsCalculator.calculate(
                    dailyActivity = emptyList(),
                    practiceTotals = PracticeAccuracyTotals(),
                    todayIsoDate = "2026-12-01",
                ),
            ),
        )
    }
}

@Preview
@Composable
private fun MyJapaneseStatisticsPreview() {
    val stats = StudyStatisticsCalculator.calculate(
        dailyActivity = listOf(
            DailyActivityRecord("2026-11-24", 12),
            DailyActivityRecord("2026-11-25", 18),
            DailyActivityRecord("2026-11-27", 7),
            DailyActivityRecord("2026-11-30", 20),
            DailyActivityRecord("2026-12-01", 15),
        ),
        practiceTotals = PracticeAccuracyTotals(totalCorrect = 64, totalWrong = 8, totalMastered = 52),
        todayIsoDate = "2026-12-01",
        scheduledReviewIsoDates = listOf(
            "2026-11-30", "2026-12-01", "2026-12-01", "2026-12-01", "2026-12-01",
            "2026-12-02", "2026-12-02", "2026-12-02",
            "2026-12-03", "2026-12-03", "2026-12-03", "2026-12-03", "2026-12-03", "2026-12-03",
            "2026-12-05", "2026-12-05",
            "2026-12-07", "2026-12-07", "2026-12-07", "2026-12-07",
        ),
    )

    OboeruTheme {
        MyJapaneseScreenContent(
            uiState = MyJapaneseUiState(
                isLoading = false,
                selectedTab = MyJapaneseTab.STATISTICS,
                statistics = stats,
            ),
        )
    }
}
