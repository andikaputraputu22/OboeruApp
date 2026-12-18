package com.acs.oboeruapp.features.home

import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DailySummary
import com.acs.oboeruapp.features.deck.domain.model.RecentActivityDay
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

object DailySummaryCalculator {

    private const val RECENT_DAY_COUNT = 7

    fun calculate(
        blocks: List<UserDeckBlock>,
        streakDays: Int,
        dailyActivity: List<DailyActivityRecord>,
        todayIsoDate: String,
    ): DailySummary {
        val goalBlocks = blocks.filter { it.isGoalBased }
        val completedGoals = goalBlocks.count { it.isCompletedToday }
        val targetItemsToday = goalBlocks.sumOf { it.dailyTarget.coerceAtLeast(0) }
        val cappedItemsToday = goalBlocks.sumOf { it.completedToday.coerceIn(0, it.dailyTarget.coerceAtLeast(0)) }

        val recentDays = buildRecentDays(
            dailyActivity = dailyActivity,
            todayIsoDate = todayIsoDate,
        )
        val todayLoggedItems = recentDays.lastOrNull { it.isToday }?.completedCount ?: 0
        val completedItemsToday = if (goalBlocks.isNotEmpty()) {
            goalBlocks.sumOf { it.completedToday.coerceAtLeast(0) }
        } else {
            todayLoggedItems
        }

        return DailySummary(
            completedGoals = completedGoals,
            totalGoals = goalBlocks.size,
            completedItemsToday = completedItemsToday,
            cappedItemsToday = cappedItemsToday,
            targetItemsToday = targetItemsToday,
            streakDays = streakDays.coerceAtLeast(0),
            recentDays = recentDays,
        )
    }

    fun selectPendingGoalBlocks(blocks: List<UserDeckBlock>): List<UserDeckBlock> {
        val unfinished = blocks.filter { it.isGoalBased && !it.isCompletedToday }
        val inProgress = unfinished.filter { it.completedToday > 0 }
        val unstarted = unfinished.filter { it.completedToday <= 0 }
        return inProgress + unstarted
    }

    fun selectNextGoalBlock(blocks: List<UserDeckBlock>): UserDeckBlock? =
        selectPendingGoalBlocks(blocks).firstOrNull()

    private fun buildRecentDays(
        dailyActivity: List<DailyActivityRecord>,
        todayIsoDate: String,
    ): List<RecentActivityDay> {
        val today = runCatching { LocalDate.parse(todayIsoDate) }.getOrNull() ?: return emptyList()
        val countByDate = HashMap<LocalDate, Int>(dailyActivity.size)
        dailyActivity.forEach { record ->
            val count = record.completedCount
            if (count > 0) {
                val parsed = runCatching { LocalDate.parse(record.isoDate) }.getOrNull()
                if (parsed != null) {
                    countByDate[parsed] = (countByDate[parsed] ?: 0) + count
                }
            }
        }

        return (RECENT_DAY_COUNT - 1 downTo 0).map { offset ->
            val date = today.minus(offset, DateTimeUnit.DAY)
            val dayName = date.dayOfWeek.shortName()
            RecentActivityDay(
                isoDate = date.toString(),
                shortLabel = dayName.first().toString(),
                dayName = dayName,
                completedCount = countByDate[date] ?: 0,
                isToday = offset == 0,
            )
        }
    }

    private fun DayOfWeek.shortName(): String = when (this) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }
}
