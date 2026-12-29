package com.acs.oboeruapp.features.deck

import com.acs.oboeruapp.features.deck.domain.model.AddBlockScope
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckCatalog
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.jlpt.domain.model.ActiveModuleUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeckCatalogN5Test {

    @Test
    fun `DeckTopic includes JLPT N5 topics and parses round-trip strings`() {
        val n5Topics = listOf(
            DeckTopic.N5_VOCAB,
            DeckTopic.N5_KANJI,
            DeckTopic.N5_GRAMMAR,
            DeckTopic.N5_READING,
        )

        n5Topics.forEach { topic ->
            assertTrue(topic.isJlptN5)
            assertEquals("JLPT N5", topic.badgeLabel)
            assertEquals(topic, DeckTopic.fromString(topic.name))
            assertEquals(topic, DeckTopic.fromString(topic.name.lowercase()))
        }

        assertFalse(DeckTopic.HIRAGANA.isJlptN5)
        assertFalse(DeckTopic.KATAKANA.isJlptN5)
        assertFalse(DeckTopic.ALL_REVIEW.isJlptN5)
    }

    @Test
    fun `activitiesForTopic exposes Units, Flashcards, and Quiz for all N5 topics`() {
        val expected = listOf(
            DeckActivityType.UNITS,
            DeckActivityType.FLASHCARD,
            DeckActivityType.QUIZ,
        )

        assertEquals(expected, DeckCatalog.activitiesForTopic(DeckTopic.N5_VOCAB))
        assertEquals(expected, DeckCatalog.activitiesForTopic(DeckTopic.N5_KANJI))
        assertEquals(expected, DeckCatalog.activitiesForTopic(DeckTopic.N5_GRAMMAR))
        assertEquals(listOf(DeckActivityType.UNITS), DeckCatalog.activitiesForTopic(DeckTopic.N5_READING))
        assertEquals(DeckActivityType.UNITS, DeckActivityType.fromString("UNITS"))
    }

    @Test
    fun `starterPacks include JLPT N5 Starter and Curriculum packs with valid specs`() {
        val packIds = DeckCatalog.starterPacks.map { it.id }
        assertTrue("pack_n5_starter" in packIds)
        assertTrue("pack_n5_units" in packIds)

        val n5Starter = DeckCatalog.starterPacks.first { it.id == "pack_n5_starter" }
        assertEquals(4, n5Starter.blocks.size)
        assertTrue(n5Starter.blocks.any { it.topic == DeckTopic.N5_VOCAB })
        assertTrue(n5Starter.blocks.any { it.topic == DeckTopic.N5_KANJI })
        assertTrue(n5Starter.blocks.any { it.topic == DeckTopic.N5_GRAMMAR })
        assertTrue(n5Starter.blocks.any { it.topic == DeckTopic.ALL_REVIEW && it.activityType == DeckActivityType.REVIEW })

        DeckCatalog.starterPacks.forEach { pack ->
            pack.blocks.forEach { spec ->
                assertTrue(
                    spec.activityType in DeckCatalog.activitiesForTopic(spec.topic),
                    "Activity ${spec.activityType} must be valid for ${spec.topic}",
                )
            }
        }
    }

    @Test
    fun `N5 Units block is non-goal-based while N5 Flashcard block tracks daily goal`() {
        val unitsBlock = UserDeckBlock(
            id = "b_units",
            topic = DeckTopic.N5_VOCAB,
            activityType = DeckActivityType.UNITS,
            dailyTarget = 0,
            sortOrder = 0,
        )
        val flashcardBlock = UserDeckBlock(
            id = "b_fc",
            topic = DeckTopic.N5_KANJI,
            activityType = DeckActivityType.FLASHCARD,
            dailyTarget = 15,
            sortOrder = 1,
            completedToday = 15,
        )

        assertFalse(unitsBlock.isGoalBased)
        assertEquals("N5 Vocabulary · Units", unitsBlock.displayTitle)
        assertTrue(flashcardBlock.isGoalBased)
        assertTrue(flashcardBlock.isCompletedToday)
        assertEquals("N5 Kanji · Flashcards", flashcardBlock.displayTitle)
    }

    @Test
    fun `ActiveModuleUnit formats smart up-next label and completed state`() {
        val unit = CurriculumUnit(
            id = "n5_vocab_u02",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.VOCABULARY,
            unitNumber = 2,
            title = "Numbers & Time",
            subtitle = "Counting & clock",
            itemCount = 20,
            isFree = false,
            sortOrder = 1,
        )
        val inProgress = ActiveModuleUnit(unit = unit, allUnitsCompleted = false)
        val allDone = ActiveModuleUnit(unit = unit, allUnitsCompleted = true)

        assertEquals("Unit 2", inProgress.shortTag)
        assertEquals("Up next: Unit 2 · Numbers & Time", inProgress.displayLabel)
        assertEquals("All units mastered", allDone.displayLabel)
    }

    @Test
    fun `DeckCatalog scopes topics and starter packs cleanly for ALL, KANA, and N5`() {
        assertFalse(AddBlockScope.ALL.isScoped)
        assertTrue(AddBlockScope.KANA.isScoped)
        assertTrue(AddBlockScope.N5.isScoped)

        assertTrue(DeckTopic.HIRAGANA.isKana)
        assertTrue(DeckTopic.KATAKANA.isKana)
        assertFalse(DeckTopic.N5_VOCAB.isKana)
        assertFalse(DeckTopic.ALL_REVIEW.isKana)

        assertEquals(DeckCatalog.selectableTopics, DeckCatalog.topicsForScope(AddBlockScope.ALL))
        assertEquals(
            listOf(DeckTopic.HIRAGANA, DeckTopic.KATAKANA),
            DeckCatalog.topicsForScope(AddBlockScope.KANA),
        )
        assertEquals(
            listOf(
                DeckTopic.N5_VOCAB,
                DeckTopic.N5_KANJI,
                DeckTopic.N5_GRAMMAR,
                DeckTopic.N5_READING,
            ),
            DeckCatalog.topicsForScope(AddBlockScope.N5),
        )

        assertEquals(DeckCatalog.starterPacks, DeckCatalog.starterPacksForScope(AddBlockScope.ALL))

        val kanaPacks = DeckCatalog.starterPacksForScope(AddBlockScope.KANA)
        assertEquals(
            listOf("pack_hiragana", "pack_katakana", "pack_kana_review"),
            kanaPacks.map { it.id },
        )

        val n5Packs = DeckCatalog.starterPacksForScope(AddBlockScope.N5)
        assertEquals(
            listOf("pack_n5_starter", "pack_n5_units"),
            n5Packs.map { it.id },
        )
    }
}
