package com.acs.oboeruapp.core.notification

import com.acs.oboeruapp.core.i18n.AppLanguage
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

enum class NotificationPermissionState {
    NOT_DETERMINED,
    GRANTED,
    DENIED,
}

data class StudyReminderConfig(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = DEFAULT_MINUTE,
) {
    val formattedTime: String
        get() = ReminderTimeFormatter.format12Hour(hour, minute)

    val summaryLabel: String
        get() = summaryLabel(AppLanguage.DEFAULT)

    fun summaryLabel(language: AppLanguage): String =
        if (enabled) formattedTime else language.tr("Off", "Nonaktif")

    companion object {
        const val DEFAULT_HOUR: Int = 20
        const val DEFAULT_MINUTE: Int = 0
    }
}

data class ReminderTimePreset(
    val title: String,
    val label: String,
    val hour: Int,
    val minute: Int,
) {
    fun localizedTitle(language: AppLanguage): String = when (hour) {
        8 -> language.tr("Morning", "Pagi")
        12 -> language.tr("Noon", "Siang")
        18 -> language.tr("Evening", "Sore")
        20 -> language.tr("Night", "Malam")
        else -> title
    }
}

enum class StudyReminderError {
    SCHEDULE_FAILED,
    RESCHEDULE_FAILED,
    UPDATE_FAILED,
    UPDATE_TIME_FAILED;

    fun localizedMessage(language: AppLanguage): String = when (this) {
        SCHEDULE_FAILED -> language.tr(
            "Could not schedule reminder. Please try again.",
            "Gagal menjadwalkan pengingat. Silakan coba lagi.",
        )
        RESCHEDULE_FAILED -> language.tr(
            "Could not reschedule reminder. Please try again.",
            "Gagal menjadwalkan ulang pengingat. Silakan coba lagi.",
        )
        UPDATE_FAILED -> language.tr(
            "Could not update reminder settings.",
            "Gagal memperbarui pengaturan pengingat.",
        )
        UPDATE_TIME_FAILED -> language.tr(
            "Could not update reminder time.",
            "Gagal memperbarui waktu pengingat.",
        )
    }
}

object StudyReminderCopy {
    const val NOTIFICATION_ID: String = "oboeru_daily_study_reminder"
    const val TITLE: String = "Time for Japanese practice"
    const val BODY: String = "A few minutes of review keeps your Oboeru streak alive."

    fun title(language: AppLanguage): String = language.tr(
        en = TITLE,
        id = "Waktunya latihan bahasa Jepang",
    )

    fun body(language: AppLanguage): String = language.tr(
        en = BODY,
        id = "Beberapa menit ulasan hari ini menjaga streak Oboeru kamu tetap menyala.",
    )
}

object ReminderTimeFormatter {

    const val MINUTE_STEP: Int = 5

    val presets: List<ReminderTimePreset> = listOf(
        ReminderTimePreset(title = "Morning", label = "8:00 AM", hour = 8, minute = 0),
        ReminderTimePreset(title = "Noon", label = "12:30 PM", hour = 12, minute = 30),
        ReminderTimePreset(title = "Evening", label = "6:00 PM", hour = 18, minute = 0),
        ReminderTimePreset(title = "Night", label = "8:00 PM", hour = 20, minute = 0),
    )

    fun clampHour(hour: Int): Int = hour.coerceIn(0, 23)

    fun clampMinute(minute: Int): Int = minute.coerceIn(0, 59)

    fun stepHour(currentHour: Int, delta: Int): Int =
        ((clampHour(currentHour) + delta) % 24 + 24) % 24

    fun stepMinute(currentMinute: Int, delta: Int): Int =
        ((clampMinute(currentMinute) + delta) % 60 + 60) % 60

    fun isAm(hour: Int): Boolean = clampHour(hour) < 12

    fun toggleAmPm(hour: Int): Int {
        val h = clampHour(hour)
        return if (h < 12) h + 12 else h - 12
    }

    fun hour12(hour: Int): Int {
        val h = clampHour(hour)
        return when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
    }

    fun formatTwoDigits(value: Int): String = if (value < 10) "0$value" else "$value"

    fun format12Hour(hour: Int, minute: Int): String {
        val h = clampHour(hour)
        val m = clampMinute(minute)
        val period = if (isAm(h)) "AM" else "PM"
        return "${hour12(h)}:${formatTwoDigits(m)} $period"
    }

    /**
     * Computes the next wall-clock occurrence of [hour]:[minute] strictly after [nowEpochMillis]
     * in [timeZone]. If today's slot has already passed (or equals now), rolls over to tomorrow.
     */
    fun computeNextTriggerEpochMillis(
        nowEpochMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Long {
        val safeHour = clampHour(hour)
        val safeMinute = clampMinute(minute)
        val nowInstant = Instant.fromEpochMilliseconds(nowEpochMillis)
        val nowLocal = nowInstant.toLocalDateTime(timeZone)
        val targetTime = LocalTime(hour = safeHour, minute = safeMinute)

        val todayCandidate = LocalDateTime(nowLocal.date, targetTime).toInstant(timeZone)
        if (todayCandidate.toEpochMilliseconds() > nowEpochMillis) {
            return todayCandidate.toEpochMilliseconds()
        }

        val tomorrowDate = nowLocal.date.plus(DatePeriod(days = 1))
        return LocalDateTime(tomorrowDate, targetTime).toInstant(timeZone).toEpochMilliseconds()
    }
}
