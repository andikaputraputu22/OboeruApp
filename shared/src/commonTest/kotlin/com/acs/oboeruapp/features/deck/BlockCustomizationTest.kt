package com.acs.oboeruapp.features.deck

import com.acs.oboeruapp.features.deck.domain.model.BLOCK_CUSTOM_TITLE_MAX_LENGTH
import com.acs.oboeruapp.features.deck.domain.model.BlockIconCatalog
import com.acs.oboeruapp.features.deck.domain.model.BlockIconSpec
import com.acs.oboeruapp.features.deck.domain.model.BlockVectorIcon
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.moveItem
import com.acs.oboeruapp.features.deck.domain.model.normalizeCustomBlockTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BlockCustomizationTest {

    @Test
    fun `BlockIconCatalog curated entries are unique and round-trip cleanly`() {
        val vectorKeys = BlockIconCatalog.vectorIcons.map { it.key }
        assertEquals(vectorKeys.size, vectorKeys.toSet().size)
        assertTrue(vectorKeys.all { it.isNotBlank() && it == it.lowercase() })

        BlockIconCatalog.vectorIcons.forEach { icon ->
            val encoded = BlockIconSpec.Vector(icon).encode()
            assertEquals(BlockIconSpec.Vector(icon), BlockIconCatalog.parse(encoded))
            assertEquals(encoded, BlockIconCatalog.normalize(encoded))
        }

        val emojis = BlockIconCatalog.emojis
        assertEquals(emojis.size, emojis.toSet().size)
        assertTrue(emojis.all { it.isNotBlank() })

        emojis.forEach { glyph ->
            val encoded = BlockIconSpec.Emoji(glyph).encode()
            assertEquals(BlockIconSpec.Emoji(glyph), BlockIconCatalog.parse(encoded))
            assertEquals(encoded, BlockIconCatalog.normalize(encoded))
        }
    }

    @Test
    fun `BlockIconCatalog parses case-insensitive vector keys and rejects invalid values`() {
        assertEquals(BlockIconSpec.Vector(BlockVectorIcon.STAR), BlockIconCatalog.parse("icon:STAR"))
        assertEquals("icon:star", BlockIconCatalog.normalize("  icon:Star  "))
        assertEquals(BlockIconSpec.Emoji("🌸"), BlockIconCatalog.parse("emoji:🌸"))

        assertNull(BlockIconCatalog.parse(null))
        assertNull(BlockIconCatalog.parse(""))
        assertNull(BlockIconCatalog.parse("   "))
        assertNull(BlockIconCatalog.parse("star"))
        assertNull(BlockIconCatalog.parse("icon:does_not_exist"))
        assertNull(BlockIconCatalog.parse("emoji:🦄"))
        assertNull(BlockIconCatalog.parse("image:foo.png"))
        assertNull(BlockIconCatalog.normalize("icon:unknown"))
    }

    @Test
    fun `normalizeCustomBlockTitle trims, strips newlines, clamps length, and clears blanks`() {
        assertNull(normalizeCustomBlockTitle(null))
        assertNull(normalizeCustomBlockTitle(""))
        assertNull(normalizeCustomBlockTitle("   \n\r  "))
        assertEquals("Morning Vocab", normalizeCustomBlockTitle("  Morning Vocab  "))
        assertEquals("Line one Line two", normalizeCustomBlockTitle("Line one\r\nLine two"))

        val longTitle = "a".repeat(BLOCK_CUSTOM_TITLE_MAX_LENGTH + 15)
        assertEquals(BLOCK_CUSTOM_TITLE_MAX_LENGTH, normalizeCustomBlockTitle(longTitle)?.length)
    }

    @Test
    fun `UserDeckBlock displayTitle and hasCustomAppearance handle defaults and custom values`() {
        val base = UserDeckBlock(
            id = "b1",
            topic = DeckTopic.N5_KANJI,
            activityType = DeckActivityType.FLASHCARD,
            dailyTarget = 15,
            sortOrder = 0,
        )
        assertEquals("N5 Kanji · Flashcards", base.defaultDisplayTitle)
        assertEquals("N5 Kanji · Flashcards", base.displayTitle)
        assertFalse(base.hasCustomAppearance)

        val blankCustom = base.copy(customTitle = "   ", customIcon = "icon:invalid")
        assertEquals("N5 Kanji · Flashcards", blankCustom.displayTitle)
        assertFalse(blankCustom.hasCustomAppearance)

        val customTitled = base.copy(customTitle = "  Kanji Sprint  ")
        assertEquals("Kanji Sprint", customTitled.displayTitle)
        assertTrue(customTitled.hasCustomAppearance)

        val customIconOnly = base.copy(customIcon = "emoji:⛩️")
        assertEquals("N5 Kanji · Flashcards", customIconOnly.displayTitle)
        assertTrue(customIconOnly.hasCustomAppearance)
    }

    @Test
    fun `DeckActivityType supportsDailyGoal matches goal-based activities`() {
        assertTrue(DeckActivityType.FLASHCARD.supportsDailyGoal)
        assertTrue(DeckActivityType.QUIZ.supportsDailyGoal)
        assertFalse(DeckActivityType.CHART.supportsDailyGoal)
        assertFalse(DeckActivityType.UNITS.supportsDailyGoal)
        assertFalse(DeckActivityType.REVIEW.supportsDailyGoal)
    }

    @Test
    fun `moveItem reorders safely and ignores no-op or out-of-bounds moves`() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moveItem(0, 2))
        assertEquals(listOf("a", "d", "b", "c"), list.moveItem(3, 1))
        assertEquals(list, list.moveItem(1, 1))
        assertEquals(list, list.moveItem(-1, 2))
        assertEquals(list, list.moveItem(1, 4))
        assertEquals(emptyList(), emptyList<String>().moveItem(0, 0))
        assertEquals(listOf("only"), listOf("only").moveItem(0, 1))
    }
}
