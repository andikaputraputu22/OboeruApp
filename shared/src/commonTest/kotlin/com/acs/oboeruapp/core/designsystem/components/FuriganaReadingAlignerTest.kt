package com.acs.oboeruapp.core.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals

class FuriganaReadingAlignerTest {

    @Test
    fun `pairs kanji runs with exact ruby readings in words and sentences`() {
        assertEquals(
            listOf(
                RubySegment(base = "食", ruby = "た"),
                RubySegment(base = "べる", ruby = null),
            ),
            FuriganaReadingAligner.alignRuby("食べる", "たべる"),
        )
        assertEquals(
            listOf(
                RubySegment(base = "学校", ruby = "がっこう"),
            ),
            FuriganaReadingAligner.alignRuby("学校", "がっこう"),
        )
        assertEquals(
            listOf(
                RubySegment(base = "机", ruby = "つくえ"),
                RubySegment(base = "の", ruby = null),
                RubySegment(base = "上", ruby = "うえ"),
                RubySegment(base = "のメモ", ruby = null),
            ),
            FuriganaReadingAligner.alignRuby("机の上のメモ", "つくえのうえのメモ"),
        )
    }

    @Test
    fun `handles repeated particles inside kanji compounds accurately`() {
        assertEquals(
            listOf(
                RubySegment(base = "毎日", ruby = "まいにち"),
                RubySegment(base = "に", ruby = null),
                RubySegment(base = "行", ruby = "い"),
                RubySegment(base = "きます", ruby = null),
            ),
            FuriganaReadingAligner.alignRuby("毎日に行きます", "まいにちにいきます"),
        )

        val aligned = FuriganaReadingAligner.alignRuby(
            original = "私は毎日六時半に起きます。",
            reading = "わたしはまいにちろくじはんにおきます。",
        )
        assertEquals(
            listOf(
                RubySegment(base = "私", ruby = "わたし"),
                RubySegment(base = "は", ruby = null),
                RubySegment(base = "毎日六時半", ruby = "まいにちろくじはん"),
                RubySegment(base = "に", ruby = null),
                RubySegment(base = "起", ruby = "お"),
                RubySegment(base = "きます。", ruby = null),
            ),
            aligned,
        )
    }

    @Test
    fun `aligns cloze templates with highlighted blanks or answers`() {
        val unfilled = FuriganaReadingAligner.alignClozeRuby(
            templateJp = "ちょっと待っ___ください。",
            templateReading = "ちょっとまっ___ください。",
            replacementDisplay = " ＿＿＿ ",
        )
        assertEquals(
            listOf(
                RubySegment(base = "ちょっと", ruby = null),
                RubySegment(base = "待", ruby = "ま"),
                RubySegment(base = "っ", ruby = null),
                RubySegment(base = " ＿＿＿ ", ruby = null, isHighlighted = true),
                RubySegment(base = "ください。", ruby = null),
            ),
            unfilled,
        )

        val filled = FuriganaReadingAligner.alignClozeRuby(
            templateJp = "私___学生です。",
            templateReading = "わたし___がくせいです。",
            replacementDisplay = "は",
        )
        assertEquals(
            listOf(
                RubySegment(base = "私", ruby = "わたし"),
                RubySegment(base = "は", ruby = null, isHighlighted = true),
                RubySegment(base = "学生", ruby = "がくせい"),
                RubySegment(base = "です。", ruby = null),
            ),
            filled,
        )
    }

    @Test
    fun `splits literal runs into wrappable units and keeps trailing punctuation attached`() {
        val segments = FuriganaReadingAligner.alignRuby("起きます。7時です。", "おきます。7じです。")
        val units = FuriganaReadingAligner.toWrappableUnits(segments)
        assertEquals(
            listOf(
                RubySegment(base = "起", ruby = "お"),
                RubySegment(base = "き", ruby = null),
                RubySegment(base = "ま", ruby = null),
                RubySegment(base = "す。", ruby = null),
                RubySegment(base = "7", ruby = null),
                RubySegment(base = "時", ruby = "じ"),
                RubySegment(base = "で", ruby = null),
                RubySegment(base = "す。", ruby = null),
            ),
            units,
        )
    }

    @Test
    fun `handles katakana matching, pure kana, empty text, and safe fallbacks`() {
        assertEquals(
            listOf(
                RubySegment(base = "バスに", ruby = null),
                RubySegment(base = "乗", ruby = "の"),
                RubySegment(base = "る", ruby = null),
            ),
            FuriganaReadingAligner.alignRuby("バスに乗る", "ばすにのる"),
        )
        assertEquals(
            listOf(RubySegment(base = "おはよう", ruby = null)),
            FuriganaReadingAligner.alignRuby("おはよう", "おはよう"),
        )
        assertEquals(emptyList(), FuriganaReadingAligner.alignRuby("", "あ"))
        assertEquals(
            listOf(RubySegment(base = "食べる", ruby = "まったくちがう")),
            FuriganaReadingAligner.alignRuby("食べる", "まったくちがう"),
        )
    }
}
