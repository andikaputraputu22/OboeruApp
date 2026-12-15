package com.acs.oboeruapp.features.myjapanese

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.kana.domain.model.KanaMasterySummary
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.KanaRepository
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.myjapanese.ui.CurriculumLevel
import com.acs.oboeruapp.features.myjapanese.ui.KanaTopicCatalogItem
import com.acs.oboeruapp.features.myjapanese.ui.MyJapaneseTab
import com.acs.oboeruapp.features.myjapanese.ui.MyJapaneseUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MyJapaneseViewModel(
    private val kanaRepository: KanaRepository,
    private val jlptCurriculumRepository: JlptCurriculumRepository,
    private val matomeRepository: MatomeRepository,
    private val deckRepository: DeckRepository,
    private val progressRepository: ProgressRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(MyJapaneseTab.CURRICULUM)
    private val selectedLevel = MutableStateFlow(CurriculumLevel.KANA)

    private val dueReviewFlow = combine(
        progressRepository.observeDueReviewCount(StudyItemType.KANA),
        jlptCurriculumRepository.observeDueReviewCount(JlptLevel.N5),
    ) { kanaDue, n5Due ->
        DueReviewSnapshot(
            kanaDueCount = kanaDue,
            n5DueCount = n5Due,
        )
    }

    private val curriculumDataFlow = combine(
        kanaRepository.observeMasterySummary(),
        jlptCurriculumRepository.observeModuleSummaries(JlptLevel.N5),
        deckRepository.observeActiveBlocks(),
        dueReviewFlow,
        matomeRepository.observeResult(N5MockTestSpec.CHECKPOINT_ID),
    ) { summaries, n5Summaries, activeBlocks, dueCounts, n5MockResult ->
        CurriculumSnapshot(
            summaries = summaries,
            n5Summaries = n5Summaries,
            activeBlocks = activeBlocks,
            kanaDueReviewCount = dueCounts.kanaDueCount,
            n5DueReviewCount = dueCounts.n5DueCount,
            n5MockTestResult = n5MockResult,
        )
    }

    private val statsDataFlow = combine(
        deckRepository.observeDailyActivity(),
        progressRepository.observePracticeTotals(),
        progressRepository.observeScheduledReviewTimestamps(),
    ) { dailyActivity, practiceTotals, scheduledTimestamps ->
        StatsSnapshot(
            dailyActivity = dailyActivity,
            practiceTotals = practiceTotals,
            scheduledReviewTimestamps = scheduledTimestamps,
        )
    }

    val uiState: StateFlow<MyJapaneseUiState> = combine(
        selectedTab,
        selectedLevel,
        curriculumDataFlow,
        statsDataFlow,
    ) { tab, level, curriculum, stats ->
        val summaryByScript = curriculum.summaries.associateBy { it.script }
        val hiraganaSummary = summaryByScript[KanaScript.HIRAGANA]
            ?: KanaMasterySummary(KanaScript.HIRAGANA, totalCount = 104, masteredCount = 0, learningCount = 0)
        val katakanaSummary = summaryByScript[KanaScript.KATAKANA]
            ?: KanaMasterySummary(KanaScript.KATAKANA, totalCount = 104, masteredCount = 0, learningCount = 0)

        val blocksByTopic = curriculum.activeBlocks.groupBy { it.topic }
        val reviewBlockId = curriculum.activeBlocks
            .firstOrNull { it.activityType == DeckActivityType.REVIEW }
            ?.id

        val kanaTopics = listOf(
            KanaTopicCatalogItem(
                script = KanaScript.HIRAGANA,
                topic = DeckTopic.HIRAGANA,
                title = "Hiragana",
                emblem = "あ",
                subtitle = "Basic, Dakuten & Yoon",
                masteredCount = hiraganaSummary.masteredCount,
                learningCount = hiraganaSummary.learningCount,
                totalCount = hiraganaSummary.totalCount,
                pinnedBlockIdsByActivity = blocksByTopic[DeckTopic.HIRAGANA]
                    .orEmpty()
                    .associate { it.activityType to it.id },
            ),
            KanaTopicCatalogItem(
                script = KanaScript.KATAKANA,
                topic = DeckTopic.KATAKANA,
                title = "Katakana",
                emblem = "ア",
                subtitle = "Loanwords & foreign sounds",
                masteredCount = katakanaSummary.masteredCount,
                learningCount = katakanaSummary.learningCount,
                totalCount = katakanaSummary.totalCount,
                pinnedBlockIdsByActivity = blocksByTopic[DeckTopic.KATAKANA]
                    .orEmpty()
                    .associate { it.activityType to it.id },
            ),
        )

        val totalMastered = hiraganaSummary.masteredCount + katakanaSummary.masteredCount
        val totalLearning = hiraganaSummary.learningCount + katakanaSummary.learningCount
        val totalCount = hiraganaSummary.totalCount + katakanaSummary.totalCount

        val statistics = StudyStatisticsCalculator.calculate(
            dailyActivity = stats.dailyActivity,
            practiceTotals = stats.practiceTotals,
            todayIsoDate = timeProvider.todayIsoDate(),
            scheduledReviewIsoDates = stats.scheduledReviewTimestamps.map(timeProvider::epochMillisToIsoDate),
        )

        MyJapaneseUiState(
            isLoading = false,
            selectedTab = tab,
            selectedLevel = level,
            kanaTopics = kanaTopics,
            totalKanaMastered = totalMastered,
            totalKanaLearning = totalLearning,
            totalKanaCount = totalCount,
            kanaDueReviewCount = curriculum.kanaDueReviewCount,
            n5ModuleSummaries = curriculum.n5Summaries,
            n5DueReviewCount = curriculum.n5DueReviewCount,
            n5MockTestResult = curriculum.n5MockTestResult,
            reviewBlockId = reviewBlockId,
            statistics = statistics,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyJapaneseUiState(),
    )

    fun onTabSelected(tab: MyJapaneseTab) {
        selectedTab.value = tab
    }

    fun onLevelSelected(level: CurriculumLevel) {
        selectedLevel.value = level
    }

    private data class DueReviewSnapshot(
        val kanaDueCount: Int,
        val n5DueCount: Int,
    )

    private data class CurriculumSnapshot(
        val summaries: List<KanaMasterySummary>,
        val n5Summaries: List<JlptModuleSummary>,
        val activeBlocks: List<UserDeckBlock>,
        val kanaDueReviewCount: Int,
        val n5DueReviewCount: Int,
        val n5MockTestResult: MatomeResultRecord?,
    )

    private data class StatsSnapshot(
        val dailyActivity: List<DailyActivityRecord>,
        val practiceTotals: PracticeAccuracyTotals,
        val scheduledReviewTimestamps: List<Long>,
    )
}
