package com.acs.oboeruapp.features.home

import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailySummaryCalculatorTest {

    @Test
    fun `caps per-goal progress so exceeding one goal does not mask incomplete goals`() {
        val blocks = listOf(
            UserDeckBlock(
                id = "b1",
                topic = DeckTopic.HIRAGANA,
                activityType = DeckActivityType.FLASHCARD,
                dailyTarget = 10,
                sortOrder = 0,
                completedToday = 30,
            ),
            UserDeckBlock(
                id = "b2",
                topic = DeckTopic.HIRAGANA,
                activityType = DeckActivityType.QUIZ,
                dailyTarget = 10,
                sortOrder = 1,
                completedToday = 0,
            ),
            UserDeckBlock(
                id = "b3",
                topic = DeckTopic.HIRAGANA,
                activityType = DeckActivityType.CHART,
                dailyTarget = 0,
                sortOrder = 2,
                completedToday = 5,
            ),
        )

        val summary = DailySummaryCalculator.calculate(
            blocks = blocks,
            streakDays = 4,
            dailyActivity = emptyList(),
            todayIsoDate = "2026-12-18",
        )

        assertEquals(1, summary.completedGoals)
        assertEquals(2, summary.totalGoals)
        assertEquals(30, summary.completedItemsToday)
        assertEquals(10, summary.cappedItemsToday)
        assertEquals(20, summary.targetItemsToday)
        assertEquals(0.5f, summary.progressFraction)
        assertFalse(summary.allGoalsDone)
        assertEquals(4, summary.streakDays)
    }

    @Test
    fun `marks allGoalsDone and 1f progress when every goal is completed`() {
        val blocks = listOf(
            UserDeckBlock(
                id = "b1",
                topic = DeckTopic.N5_VOCAB,
                activityType = DeckActivityType.FLASHCARD,
                dailyTarget = 15,
                sortOrder = 0,
                completedToday = 15,
            ),
            UserDeckBlock(
                id = "b2",
                topic = DeckTopic.N5_KANJI,
                activityType = DeckActivityType.QUIZ,
                dailyTarget = 10,
                sortOrder = 1,
                completedToday = 12,
            ),
        )

        val summary = DailySummaryCalculator.calculate(
            blocks = blocks,
            streakDays = 7,
            dailyActivity = emptyList(),
            todayIsoDate = "2026-12-18",
        )

        assertTrue(summary.allGoalsDone)
        assertEquals(1f, summary.progressFraction)
        assertEquals(27, summary.completedItemsToday)
        assertEquals(25, summary.targetItemsToday)
    }

    @Test
    fun `builds chronological 7-day activity strip and ignores invalid or negative records`() {
        val activity = listOf(
            DailyActivityRecord(isoDate = "2026-12-12", completedCount = 5),
            DailyActivityRecord(isoDate = "2026-12-12", completedCount = 7),
            DailyActivityRecord(isoDate = "2026-12-15", completedCount = 10),
            DailyActivityRecord(isoDate = "2026-12-16", completedCount = -3),
            DailyActivityRecord(isoDate = "2026-12-18", completedCount = 9),
            DailyActivityRecord(isoDate = "2026-12-01", completedCount = 99),
            DailyActivityRecord(isoDate = "not-a-date", completedCount = 20),
        )

        val summary = DailySummaryCalculator.calculate(
            blocks = emptyList(),
            streakDays = -2,
            dailyActivity = activity,
            todayIsoDate = "2026-12-18", // Friday
        )

        assertEquals(0, summary.streakDays)
        assertEquals(9, summary.completedItemsToday)
        assertEquals(7, summary.recentDays.size)
        assertEquals(3, summary.activeDaysLast7)

        assertEquals("2026-12-12", summary.recentDays.first().isoDate)
        assertEquals("Sat", summary.recentDays.first().dayName)
        assertEquals("S", summary.recentDays.first().shortLabel)
        assertEquals(12, summary.recentDays.first().completedCount)
        assertFalse(summary.recentDays.first().isToday)

        assertEquals("2026-12-18", summary.recentDays.last().isoDate)
        assertEquals("Fri", summary.recentDays.last().dayName)
        assertEquals("F", summary.recentDays.last().shortLabel)
        assertEquals(9, summary.recentDays.last().completedCount)
        assertTrue(summary.recentDays.last().isToday)

        val dec16 = summary.recentDays.first { it.isoDate == "2026-12-16" }
        assertEquals(0, dec16.completedCount)
        assertFalse(dec16.isActive)
    }

    @Test
    fun `returns empty recentDays for invalid todayIsoDate`() {
        val summary = DailySummaryCalculator.calculate(
            blocks = emptyList(),
            streakDays = 1,
            dailyActivity = emptyList(),
            todayIsoDate = "invalid",
        )
        assertTrue(summary.recentDays.isEmpty())
    }

    @Test
    fun `selectNextGoalBlock prefers in-progress block, then first unstarted, else null`() {
        val done = UserDeckBlock(
            id = "done",
            topic = DeckTopic.HIRAGANA,
            activityType = DeckActivityType.FLASHCARD,
            dailyTarget = 10,
            sortOrder = 0,
            completedToday = 10,
        )
        val unstarted = UserDeckBlock(
            id = "unstarted",
            topic = DeckTopic.HIRAGANA,
            activityType = DeckActivityType.QUIZ,
            dailyTarget = 10,
            sortOrder = 1,
            completedToday = 0,
        )
        val inProgress = UserDeckBlock(
            id = "in_progress",
            topic = DeckTopic.N5_VOCAB,
            activityType = DeckActivityType.FLASHCARD,
            dailyTarget = 15,
            sortOrder = 2,
            completedToday = 4,
        )
        val chart = UserDeckBlock(
            id = "chart",
            topic = DeckTopic.HIRAGANA,
            activityType = DeckActivityType.CHART,
            dailyTarget = 0,
            sortOrder = 3,
        )

        assertEquals(
            listOf(inProgress, unstarted),
            DailySummaryCalculator.selectPendingGoalBlocks(listOf(done, unstarted, inProgress, chart)),
        )
        assertEquals(inProgress, DailySummaryCalculator.selectNextGoalBlock(listOf(done, unstarted, inProgress, chart)))
        assertEquals(unstarted, DailySummaryCalculator.selectNextGoalBlock(listOf(done, unstarted, chart)))
        assertNull(DailySummaryCalculator.selectNextGoalBlock(listOf(done, chart)))
        assertTrue(DailySummaryCalculator.selectPendingGoalBlocks(listOf(done, chart)).isEmpty())
    }
}
