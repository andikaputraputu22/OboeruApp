package com.acs.oboeruapp.features.myjapanese

import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudyStatisticsCalculatorTest {

    @Test
    fun calculatesHeatmapStreaksWeeklyRhythmAndMilestonesAccurately() {
        // 2026-12-01 is a Tuesday
        val activity = listOf(
            DailyActivityRecord("2026-11-20", 10), // Fri (streak 1)
            DailyActivityRecord("2026-11-21", 5),  // Sat (streak 2)
            DailyActivityRecord("2026-11-22", 5),  // Sun (streak 3 - longest)
            DailyActivityRecord("2026-11-30", 20), // Mon (current streak 1, peak day)
            DailyActivityRecord("2026-12-01", 10), // Tue (current streak 2)
        )

        val stats = StudyStatisticsCalculator.calculate(
            dailyActivity = activity,
            practiceTotals = PracticeAccuracyTotals(totalCorrect = 45, totalWrong = 5, totalMastered = 30),
            todayIsoDate = "2026-12-01",
            weeksToShow = 13,
        )

        assertEquals("Tue 1 Dec", stats.formattedTodayDate)
        assertEquals(2, stats.activeDaysLast7)
        assertEquals(13, stats.heatmapWeeks.size)
        assertTrue(stats.heatmapWeeks.all { it.size == 7 })

        // Rightmost week: Mon (idx 0) and Tue (idx 1) are not future; Wed..Sun (idx 2..6) are future
        val lastWeek = stats.heatmapWeeks.last()
        assertFalse(lastWeek[0].isFuture)
        assertEquals("Mon 30 Nov", lastWeek[0].formattedDate)
        assertEquals(20, lastWeek[0].count)
        assertEquals(3, lastWeek[0].intensityLevel)
        assertFalse(lastWeek[1].isFuture)
        assertEquals("Tue 1 Dec", lastWeek[1].formattedDate)
        assertEquals(10, lastWeek[1].count)
        assertEquals(2, lastWeek[1].intensityLevel)
        assertTrue(lastWeek[2].isFuture)
        assertTrue(lastWeek[6].isFuture)

        // Weekly rhythm: Workdays = Mon(20) + Tue(10) + Fri(10) = 40; Weekends = Sat(5) + Sun(5) = 10 -> 80% / 20%
        assertEquals(80, stats.weeklyRhythm.workdaysPercent)
        assertEquals(20, stats.weeklyRhythm.weekendsPercent)
        assertEquals(0, stats.weeklyRhythm.peakDayIndex) // Monday = 20
        assertEquals(5, stats.weeklyRhythm.lowestActiveDayIndex) // Saturday = 5

        // Milestones
        assertEquals(2, stats.milestones.currentStreakDays)
        assertEquals(3, stats.milestones.longestStreakDays)
        assertEquals(5, stats.milestones.totalActiveDays)
        assertEquals(50, stats.milestones.totalItemsPracticed)
        assertEquals(20, stats.milestones.peakInOneDay)
        assertEquals(90, stats.milestones.overallAccuracyPercent)
        assertEquals(30, stats.milestones.masteredItems)
    }

    @Test
    fun handlesEmptyActivityGracefully() {
        val stats = StudyStatisticsCalculator.calculate(
            dailyActivity = emptyList(),
            practiceTotals = PracticeAccuracyTotals(),
            todayIsoDate = "2026-12-01",
        )

        assertEquals(0, stats.activeDaysLast7)
        assertFalse(stats.weeklyRhythm.hasActivity)
        assertEquals(0, stats.weeklyRhythm.workdaysPercent)
        assertEquals(0, stats.weeklyRhythm.weekendsPercent)
        assertNull(stats.weeklyRhythm.peakDayIndex)
        assertEquals(0, stats.milestones.currentStreakDays)
        assertEquals(0, stats.milestones.longestStreakDays)
        assertEquals(0, stats.milestones.totalActiveDays)
        assertEquals(0, stats.milestones.totalItemsPracticed)
        assertEquals(0, stats.milestones.masteredItems)
        assertNull(stats.milestones.overallAccuracyPercent)
    }

    @Test
    fun weeklyRhythmScopesToRollingHeatmapWindowWhileMilestonesRemainAllTime() {
        // 2026-12-01 (Tue): 13-week Monday-aligned window starts on 2026-09-07 (Mon).
        // 2026-08-01 (Sat) is outside the 13-week rolling window.
        val activity = listOf(
            DailyActivityRecord("2026-08-01", 100), // Old Saturday (outside 13-week window)
            DailyActivityRecord("2026-12-01", 25),  // Recent Tuesday (inside 13-week window)
        )

        val stats = StudyStatisticsCalculator.calculate(
            dailyActivity = activity,
            practiceTotals = PracticeAccuracyTotals(totalCorrect = 20, totalWrong = 5, totalMastered = 10),
            todayIsoDate = "2026-12-01",
            weeksToShow = 13,
        )

        // Weekly Rhythm only counts the rolling 13-week window (Tuesday = 25 -> 100% workdays)
        assertEquals(100, stats.weeklyRhythm.workdaysPercent)
        assertEquals(0, stats.weeklyRhythm.weekendsPercent)
        assertEquals(1, stats.weeklyRhythm.peakDayIndex) // Tuesday
        assertEquals(25, stats.weeklyRhythm.weekdayTotals.sum())

        // Milestones stay all-time (includes both 2026-08-01 and 2026-12-01)
        assertEquals(2, stats.milestones.totalActiveDays)
        assertEquals(125, stats.milestones.totalItemsPracticed)
        assertEquals(100, stats.milestones.peakInOneDay)
    }

    @Test
    fun buildsSevenDayReviewForecastFoldingOverdueIntoToday() {
        // Today = 2026-12-01 (Tue). Next 7 days: Tue(1) .. Mon(7)
        val scheduled = listOf(
            "2026-11-28", // Overdue -> folded into Today
            "2026-11-30", // Overdue -> folded into Today
            "2026-12-01", // Due today -> Today
            "2026-12-02", // Wed (+1)
            "2026-12-02", // Wed (+1)
            "2026-12-05", // Sat (+4)
            "2026-12-07", // Mon (+6)
            "2026-12-08", // Beyond 7-day window -> excluded
            "2026-12-20", // Far future -> excluded
        )

        val stats = StudyStatisticsCalculator.calculate(
            dailyActivity = emptyList(),
            practiceTotals = PracticeAccuracyTotals(),
            todayIsoDate = "2026-12-01",
            scheduledReviewIsoDates = scheduled,
        )

        val forecast = stats.reviewForecast
        assertTrue(forecast.hasUpcoming)
        assertEquals(7, forecast.days.size)
        assertEquals(7, forecast.totalUpcoming7Days)

        // Day 0: Today (2 overdue + 1 due today = 3)
        assertEquals("Today", forecast.days[0].shortLabel)
        assertEquals("Tue 1 Dec", forecast.days[0].formattedDate)
        assertTrue(forecast.days[0].isToday)
        assertEquals(3, forecast.days[0].count)

        // Day 1: Wed (2)
        assertEquals("Wed", forecast.days[1].shortLabel)
        assertFalse(forecast.days[1].isToday)
        assertEquals(2, forecast.days[1].count)

        // Day 2 & 3: Thu, Fri (0)
        assertEquals(0, forecast.days[2].count)
        assertEquals(0, forecast.days[3].count)

        // Day 4: Sat (1)
        assertEquals("Sat", forecast.days[4].shortLabel)
        assertEquals(1, forecast.days[4].count)

        // Day 6: Mon (1)
        assertEquals("Mon", forecast.days[6].shortLabel)
        assertEquals(1, forecast.days[6].count)
    }
}
