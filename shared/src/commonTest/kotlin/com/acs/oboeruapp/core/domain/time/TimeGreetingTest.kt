package com.acs.oboeruapp.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeGreetingTest {

    @Test
    fun returnsMorningGreetingBetweenFiveAndTen() {
        assertEquals("Ohayou,", japaneseGreetingForHour(5))
        assertEquals("Ohayou,", japaneseGreetingForHour(8))
        assertEquals("Ohayou,", japaneseGreetingForHour(10))
    }

    @Test
    fun returnsAfternoonGreetingBetweenElevenAndSeventeen() {
        assertEquals("Konnichiwa,", japaneseGreetingForHour(11))
        assertEquals("Konnichiwa,", japaneseGreetingForHour(14))
        assertEquals("Konnichiwa,", japaneseGreetingForHour(17))
    }

    @Test
    fun returnsEveningGreetingOutsideDaytimeHours() {
        assertEquals("Konbanwa,", japaneseGreetingForHour(18))
        assertEquals("Konbanwa,", japaneseGreetingForHour(23))
        assertEquals("Konbanwa,", japaneseGreetingForHour(0))
        assertEquals("Konbanwa,", japaneseGreetingForHour(4))
    }
}
