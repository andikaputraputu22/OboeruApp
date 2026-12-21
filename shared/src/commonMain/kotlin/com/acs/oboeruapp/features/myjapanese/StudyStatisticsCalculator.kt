package com.acs.oboeruapp.features.myjapanese

import com.acs.oboeruapp.core.domain.streak.StreakCalculator
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import kotlin.math.roundToInt
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class HeatmapCell(
    val isoDate: String,
    val formattedDate: String = "",
    val count: Int,
    val intensityLevel: Int,
    val isFuture: Boolean,
)

data class ReviewForecastDay(
    val isoDate: String,
    val shortLabel: String,
    val formattedDate: String,
    val count: Int,
    val isToday: Boolean,
)

data class ReviewForecastStats(
    val days: List<ReviewForecastDay> = emptyList(),
    val totalUpcoming7Days: Int = 0,
) {
    val hasUpcoming: Boolean
        get() = totalUpcoming7Days > 0
}

data class WeeklyRhythmStats(
    val workdaysPercent: Int = 0,
    val weekendsPercent: Int = 0,
    val weekdayTotals: List<Int> = List(7) { 0 },
    val peakDayIndex: Int? = null,
    val lowestActiveDayIndex: Int? = null,
) {
    val hasActivity: Boolean
        get() = weekdayTotals.any { it > 0 }
}

data class StudyMilestones(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalActiveDays: Int = 0,
    val totalItemsPracticed: Int = 0,
    val peakInOneDay: Int = 0,
    val overallAccuracyPercent: Int? = null,
    val masteredItems: Int = 0,
)

data class StudyStatistics(
    val formattedTodayDate: String = "",
    val todayIsoDate: String = "",
    val activeDaysLast7: Int = 0,
    val heatmapWeeks: List<List<HeatmapCell>> = emptyList(),
    val weeklyRhythm: WeeklyRhythmStats = WeeklyRhythmStats(),
    val reviewForecast: ReviewForecastStats = ReviewForecastStats(),
    val milestones: StudyMilestones = StudyMilestones(),
)

object StudyStatisticsCalculator {

    const val DEFAULT_HEATMAP_WEEKS = 13
    const val DEFAULT_FORECAST_DAYS = 7

    private val shortWeekdaysEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val shortWeekdaysId = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    private val shortMonthsEn = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )
    private val shortMonthsId = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    fun calculate(
        dailyActivity: List<DailyActivityRecord>,
        practiceTotals: PracticeAccuracyTotals,
        todayIsoDate: String,
        scheduledReviewIsoDates: List<String> = emptyList(),
        weeksToShow: Int = DEFAULT_HEATMAP_WEEKS,
        forecastDays: Int = DEFAULT_FORECAST_DAYS,
    ): StudyStatistics {
        val today = runCatching { LocalDate.parse(todayIsoDate) }.getOrNull()
        val countByDate = mutableMapOf<LocalDate, Int>()
        dailyActivity.forEach { record ->
            if (record.completedCount > 0) {
                val parsed = runCatching { LocalDate.parse(record.isoDate) }.getOrNull()
                if (parsed != null) {
                    countByDate[parsed] = (countByDate[parsed] ?: 0) + record.completedCount
                }
            }
        }

        val activeDaysLast7 = if (today != null) {
            (0 until 7).count { offset ->
                val date = today.minus(offset, DateTimeUnit.DAY)
                (countByDate[date] ?: 0) > 0
            }
        } else {
            0
        }

        val heatmapWeeks = if (today != null && weeksToShow > 0) {
            buildHeatmapWeeks(
                today = today,
                countByDate = countByDate,
                weeksToShow = weeksToShow,
            )
        } else {
            emptyList()
        }

        val weeklyRhythm = buildWeeklyRhythm(
            heatmapWeeks = heatmapWeeks,
            fallbackCountByDate = countByDate,
        )

        val reviewForecast = if (today != null && forecastDays > 0) {
            buildReviewForecast(
                today = today,
                scheduledReviewIsoDates = scheduledReviewIsoDates,
                forecastDays = forecastDays,
            )
        } else {
            ReviewForecastStats()
        }

        val activeIsoDates = countByDate.keys.map { it.toString() }
        val currentStreak = StreakCalculator.calculateStreak(
            activeIsoDates = activeIsoDates,
            todayIsoDate = todayIsoDate,
        )
        val longestStreak = calculateLongestStreak(countByDate.keys)
        val totalPracticed = countByDate.values.sum()
        val peakInOneDay = countByDate.values.maxOrNull() ?: 0
        val accuracyPercent = if (practiceTotals.totalAttempts > 0) {
            ((practiceTotals.totalCorrect.toFloat() / practiceTotals.totalAttempts.toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            null
        }

        return StudyStatistics(
            formattedTodayDate = today?.let(::formatShortHeaderDate).orEmpty(),
            todayIsoDate = today?.toString().orEmpty(),
            activeDaysLast7 = activeDaysLast7,
            heatmapWeeks = heatmapWeeks,
            weeklyRhythm = weeklyRhythm,
            reviewForecast = reviewForecast,
            milestones = StudyMilestones(
                currentStreakDays = currentStreak,
                longestStreakDays = maxOf(longestStreak, currentStreak),
                totalActiveDays = countByDate.size,
                totalItemsPracticed = totalPracticed,
                peakInOneDay = peakInOneDay,
                overallAccuracyPercent = accuracyPercent,
                masteredItems = practiceTotals.totalMastered,
            ),
        )
    }

    private fun buildHeatmapWeeks(
        today: LocalDate,
        countByDate: Map<LocalDate, Int>,
        weeksToShow: Int,
    ): List<List<HeatmapCell>> {
        val currentWeekMonday = today.minus(dayOfWeekIndex(today), DateTimeUnit.DAY)
        val startMonday = currentWeekMonday.minus((weeksToShow - 1) * 7, DateTimeUnit.DAY)

        return List(weeksToShow) { weekIndex ->
            val weekStart = startMonday.plus(weekIndex * 7, DateTimeUnit.DAY)
            List(7) { dayOffset ->
                val cellDate = weekStart.plus(dayOffset, DateTimeUnit.DAY)
                val isFuture = cellDate > today
                val count = if (isFuture) 0 else (countByDate[cellDate] ?: 0)
                HeatmapCell(
                    isoDate = cellDate.toString(),
                    formattedDate = formatShortHeaderDate(cellDate),
                    count = count,
                    intensityLevel = intensityFor(count),
                    isFuture = isFuture,
                )
            }
        }
    }

    private fun buildReviewForecast(
        today: LocalDate,
        scheduledReviewIsoDates: List<String>,
        forecastDays: Int,
    ): ReviewForecastStats {
        val targetDates = List(forecastDays) { offset -> today.plus(offset, DateTimeUnit.DAY) }
        val dateToOffset = targetDates.withIndex().associate { it.value to it.index }
        val counts = MutableList(forecastDays) { 0 }

        scheduledReviewIsoDates.forEach { rawIso ->
            val parsed = runCatching { LocalDate.parse(rawIso) }.getOrNull() ?: return@forEach
            if (parsed <= today) {
                counts[0] = counts[0] + 1
            } else {
                val offset = dateToOffset[parsed]
                if (offset != null) {
                    counts[offset] = counts[offset] + 1
                }
            }
        }

        val days = targetDates.mapIndexed { offset, date ->
            ReviewForecastDay(
                isoDate = date.toString(),
                shortLabel = if (offset == 0) "Today" else shortWeekdaysEn[dayOfWeekIndex(date)],
                formattedDate = formatShortHeaderDate(date),
                count = counts[offset],
                isToday = offset == 0,
            )
        }

        return ReviewForecastStats(
            days = days,
            totalUpcoming7Days = counts.sum(),
        )
    }

    private fun buildWeeklyRhythm(
        heatmapWeeks: List<List<HeatmapCell>>,
        fallbackCountByDate: Map<LocalDate, Int>,
    ): WeeklyRhythmStats {
        val totals = MutableList(7) { 0 }
        if (heatmapWeeks.isNotEmpty()) {
            heatmapWeeks.forEach { week ->
                week.forEachIndexed { dayIdx, cell ->
                    if (!cell.isFuture && cell.count > 0 && dayIdx in 0..6) {
                        totals[dayIdx] = totals[dayIdx] + cell.count
                    }
                }
            }
        } else {
            fallbackCountByDate.forEach { (date, count) ->
                val idx = dayOfWeekIndex(date)
                totals[idx] = totals[idx] + count
            }
        }

        val totalSum = totals.sum()
        if (totalSum == 0) {
            return WeeklyRhythmStats(weekdayTotals = totals.toList())
        }

        val workdaysSum = totals.subList(0, 5).sum()
        val workdaysPercent = ((workdaysSum.toFloat() / totalSum.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
        val weekendsPercent = 100 - workdaysPercent

        val maxVal = totals.max()
        val peakDayIndex = totals.indexOfFirst { it == maxVal }

        val activeNonPeak = totals.withIndex().filter { it.value > 0 && it.index != peakDayIndex }
        val lowestActiveDayIndex = if (activeNonPeak.isNotEmpty()) {
            val minActiveVal = activeNonPeak.minOf { it.value }
            if (minActiveVal < maxVal) {
                activeNonPeak.first { it.value == minActiveVal }.index
            } else {
                null
            }
        } else {
            null
        }

        return WeeklyRhythmStats(
            workdaysPercent = workdaysPercent,
            weekendsPercent = weekendsPercent,
            weekdayTotals = totals.toList(),
            peakDayIndex = peakDayIndex,
            lowestActiveDayIndex = lowestActiveDayIndex,
        )
    }

    fun calculateLongestStreak(activeDates: Set<LocalDate>): Int {
        if (activeDates.isEmpty()) return 0
        val sorted = activeDates.sorted()
        var longest = 1
        var current = 1
        for (i in 1 until sorted.size) {
            val expectedNext = sorted[i - 1].plus(1, DateTimeUnit.DAY)
            if (sorted[i] == expectedNext) {
                current++
                if (current > longest) longest = current
            } else {
                current = 1
            }
        }
        return longest
    }

    fun intensityFor(count: Int): Int =
        when {
            count <= 0 -> 0
            count <= 4 -> 1
            count <= 14 -> 2
            else -> 3
        }

    fun dayOfWeekIndex(date: LocalDate): Int =
        when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> 0
            DayOfWeek.TUESDAY -> 1
            DayOfWeek.WEDNESDAY -> 2
            DayOfWeek.THURSDAY -> 3
            DayOfWeek.FRIDAY -> 4
            DayOfWeek.SATURDAY -> 5
            DayOfWeek.SUNDAY -> 6
        }

    fun formatShortHeaderDate(
        date: LocalDate,
        language: AppLanguage = AppLanguage.DEFAULT,
    ): String {
        val parts = date.toString().split("-")
        val monthIdx = ((parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)) - 1
        val dayNum = (parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 31)
        val weekdays = when (language) {
            AppLanguage.ENGLISH -> shortWeekdaysEn
            AppLanguage.INDONESIAN -> shortWeekdaysId
        }
        val months = when (language) {
            AppLanguage.ENGLISH -> shortMonthsEn
            AppLanguage.INDONESIAN -> shortMonthsId
        }
        val weekday = weekdays[dayOfWeekIndex(date)]
        val month = months[monthIdx]
        return "$weekday $dayNum $month"
    }

    fun formatIsoShortHeaderDate(
        isoDate: String,
        language: AppLanguage = AppLanguage.DEFAULT,
    ): String {
        if (isoDate.isBlank()) return ""
        val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return ""
        return formatShortHeaderDate(parsed, language)
    }
}
