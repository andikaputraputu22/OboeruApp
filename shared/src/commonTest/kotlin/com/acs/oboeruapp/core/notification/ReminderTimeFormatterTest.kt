package com.acs.oboeruapp.core.notification

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class ReminderTimeFormatterTest {

    @Test
    fun formats12HourBoundaryTimes() {
        assertEquals("12:00 AM", ReminderTimeFormatter.format12Hour(0, 0))
        assertEquals("12:05 AM", ReminderTimeFormatter.format12Hour(0, 5))
        assertEquals("8:00 AM", ReminderTimeFormatter.format12Hour(8, 0))
        assertEquals("12:00 PM", ReminderTimeFormatter.format12Hour(12, 0))
        assertEquals("12:30 PM", ReminderTimeFormatter.format12Hour(12, 30))
        assertEquals("8:00 PM", ReminderTimeFormatter.format12Hour(20, 0))
        assertEquals("11:59 PM", ReminderTimeFormatter.format12Hour(23, 59))
    }

    @Test
    fun clampsOutOfRangeValuesSafely() {
        assertEquals(0, ReminderTimeFormatter.clampHour(-5))
        assertEquals(23, ReminderTimeFormatter.clampHour(99))
        assertEquals(0, ReminderTimeFormatter.clampMinute(-1))
        assertEquals(59, ReminderTimeFormatter.clampMinute(75))
    }

    @Test
    fun stepsHoursAndMinutesWithWrapAround() {
        assertEquals(0, ReminderTimeFormatter.stepHour(23, +1))
        assertEquals(23, ReminderTimeFormatter.stepHour(0, -1))
        assertEquals(0, ReminderTimeFormatter.stepMinute(55, +ReminderTimeFormatter.MINUTE_STEP))
        assertEquals(55, ReminderTimeFormatter.stepMinute(0, -ReminderTimeFormatter.MINUTE_STEP))
        assertEquals(10, ReminderTimeFormatter.stepMinute(5, +ReminderTimeFormatter.MINUTE_STEP))
    }

    @Test
    fun togglesAmPmAndFormats12HourDigits() {
        assertEquals(true, ReminderTimeFormatter.isAm(0))
        assertEquals(true, ReminderTimeFormatter.isAm(11))
        assertEquals(false, ReminderTimeFormatter.isAm(12))
        assertEquals(false, ReminderTimeFormatter.isAm(20))

        assertEquals(20, ReminderTimeFormatter.toggleAmPm(8))
        assertEquals(8, ReminderTimeFormatter.toggleAmPm(20))
        assertEquals(12, ReminderTimeFormatter.toggleAmPm(0))
        assertEquals(0, ReminderTimeFormatter.toggleAmPm(12))

        assertEquals("08", ReminderTimeFormatter.formatTwoDigits(ReminderTimeFormatter.hour12(20)))
        assertEquals("05", ReminderTimeFormatter.formatTwoDigits(5))
        assertEquals("12", ReminderTimeFormatter.formatTwoDigits(ReminderTimeFormatter.hour12(0)))
    }

    @Test
    fun computesSameDayTriggerWhenTargetIsInFuture() {
        val now = Instant.parse("2026-12-17T10:00:00Z").toEpochMilliseconds()
        val expected = Instant.parse("2026-12-17T20:00:00Z").toEpochMilliseconds()

        val actual = ReminderTimeFormatter.computeNextTriggerEpochMillis(
            nowEpochMillis = now,
            hour = 20,
            minute = 0,
            timeZone = TimeZone.UTC,
        )

        assertEquals(expected, actual)
    }

    @Test
    fun rollsOverToNextDayWhenTargetHasPassedOrMatchesNow() {
        val pastNow = Instant.parse("2026-12-17T21:15:00Z").toEpochMilliseconds()
        val exactNow = Instant.parse("2026-12-17T20:00:00Z").toEpochMilliseconds()
        val expectedTomorrow = Instant.parse("2026-12-18T20:00:00Z").toEpochMilliseconds()

        assertEquals(
            expectedTomorrow,
            ReminderTimeFormatter.computeNextTriggerEpochMillis(pastNow, 20, 0, TimeZone.UTC),
        )
        assertEquals(
            expectedTomorrow,
            ReminderTimeFormatter.computeNextTriggerEpochMillis(exactNow, 20, 0, TimeZone.UTC),
        )
    }

    @Test
    fun handlesYearEndRolloverCleanly() {
        val dec31Late = Instant.parse("2026-12-31T23:00:00Z").toEpochMilliseconds()
        val expectedJan1 = Instant.parse("2027-01-01T08:00:00Z").toEpochMilliseconds()

        val actual = ReminderTimeFormatter.computeNextTriggerEpochMillis(
            nowEpochMillis = dec31Late,
            hour = 8,
            minute = 0,
            timeZone = TimeZone.UTC,
        )

        assertEquals(expectedJan1, actual)
    }

    @Test
    fun summaryLabelReflectsEnabledState() {
        val disabled = StudyReminderConfig(enabled = false, hour = 20, minute = 0)
        val enabled = StudyReminderConfig(enabled = true, hour = 8, minute = 30)

        assertEquals("Off", disabled.summaryLabel)
        assertEquals("8:30 AM", enabled.summaryLabel)
    }
}
