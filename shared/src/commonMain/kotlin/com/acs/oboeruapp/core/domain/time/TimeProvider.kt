package com.acs.oboeruapp.core.domain.time

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

interface TimeProvider {
    fun nowEpochMillis(): Long
    fun todayIsoDate(): String
    fun epochMillisToIsoDate(epochMillis: Long): String
    fun currentLocalHour(): Int =
        Instant.fromEpochMilliseconds(nowEpochMillis())
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .hour
}

fun japaneseGreetingForHour(hour: Int): String = when (hour) {
    in 5..10 -> "Ohayou,"
    in 11..17 -> "Konnichiwa,"
    else -> "Konbanwa,"
}

class SystemTimeProvider : TimeProvider {

    override fun nowEpochMillis(): Long =
        Clock.System.now().toEpochMilliseconds()

    override fun todayIsoDate(): String =
        Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
            .toString()

    override fun epochMillisToIsoDate(epochMillis: Long): String =
        Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
            .toString()
}
