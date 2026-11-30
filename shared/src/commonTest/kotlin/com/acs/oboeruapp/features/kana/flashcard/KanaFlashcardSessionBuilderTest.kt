package com.acs.oboeruapp.features.kana.flashcard

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class KanaFlashcardSessionBuilderTest {

    @Test
    fun smartMixSelectsLearningThenNewThenMasteredAndShufflesPresentation() {
        val items = listOf(
            sample("m1", KanaCategory.BASIC, sortOrder = 0, status = ProgressStatus.MASTERED, lastReviewedAt = 200L),
            sample("n2", KanaCategory.BASIC, sortOrder = 2, status = ProgressStatus.NEW),
            sample("n1", KanaCategory.BASIC, sortOrder = 1, status = ProgressStatus.NEW),
            sample("l2", KanaCategory.BASIC, sortOrder = 4, status = ProgressStatus.LEARNING, nextReviewAt = 500L),
            sample("l1", KanaCategory.BASIC, sortOrder = 3, status = ProgressStatus.LEARNING, nextReviewAt = 100L),
            sample("m0", KanaCategory.BASIC, sortOrder = 5, status = ProgressStatus.MASTERED, lastReviewedAt = 50L),
        )

        // When capped at 4, only LEARNING (l1, l2) and NEW (n1, n2) are selected before MASTERED.
        val limitedQueue = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = items,
            filter = FlashcardFilter.SMART,
            sessionSize = 4,
            random = Random(42),
        )
        assertEquals(setOf("l1", "l2", "n1", "n2"), limitedQueue.map { it.item.id }.toSet())

        // When capped at 5, the oldest-reviewed MASTERED item (m0) is picked over m1.
        val withOldestMastered = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = items,
            filter = FlashcardFilter.SMART,
            sessionSize = 5,
            random = Random(42),
        )
        assertEquals(setOf("l1", "l2", "n1", "n2", "m0"), withOldestMastered.map { it.item.id }.toSet())
    }

    @Test
    fun buildSessionQueueShufflesOrderAcrossFilters() {
        val sequentialItems = (0 until 15).map { index ->
            sample("b$index", KanaCategory.BASIC, sortOrder = index)
        }

        val queueA = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = sequentialItems,
            filter = FlashcardFilter.BASIC,
            sessionSize = 15,
            random = Random(1),
        )
        val queueB = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = sequentialItems,
            filter = FlashcardFilter.BASIC,
            sessionSize = 15,
            random = Random(99),
        )

        val sequentialIds = sequentialItems.map { it.item.id }
        assertEquals(sequentialIds.toSet(), queueA.map { it.item.id }.toSet())
        assertNotEquals(sequentialIds, queueA.map { it.item.id })
        assertNotEquals(queueA.map { it.item.id }, queueB.map { it.item.id })
    }

    @Test
    fun categoryFilterScopesItemsAndRespectsSessionSize() {
        val items = listOf(
            sample("b1", KanaCategory.BASIC, sortOrder = 0),
            sample("d1", KanaCategory.DAKUTEN, sortOrder = 10),
            sample("d2", KanaCategory.DAKUTEN, sortOrder = 11),
            sample("d3", KanaCategory.DAKUTEN, sortOrder = 12),
            sample("y1", KanaCategory.YOON, sortOrder = 20),
        )

        val dakuten = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = items,
            filter = FlashcardFilter.DAKUTEN,
            sessionSize = 2,
            random = Random(7),
        )

        assertEquals(2, dakuten.size)
        assertTrue(dakuten.all { it.item.category == KanaCategory.DAKUTEN })
    }

    @Test
    fun requeueAfterAgainInsertsAtOffsetOrEndWhenQueueShorter() {
        val c1 = sample("c1", KanaCategory.BASIC, 1)
        val c2 = sample("c2", KanaCategory.BASIC, 2)
        val c3 = sample("c3", KanaCategory.BASIC, 3)
        val c4 = sample("c4", KanaCategory.BASIC, 4)
        val missed = sample("missed", KanaCategory.BASIC, 0)

        val withOffset = KanaFlashcardSessionBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1, c2, c3, c4),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("c1", "c2", "c3", "missed", "c4"), withOffset.map { it.item.id })

        val shortQueue = KanaFlashcardSessionBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("c1", "missed"), shortQueue.map { it.item.id })

        val emptyQueue = KanaFlashcardSessionBuilder.requeueAfterAgain(
            remainingQueue = emptyList(),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("missed"), emptyQueue.map { it.item.id })
    }

    @Test
    fun intervalHintsMatchSrsCalculatorStages() {
        val freshCard = sample("fresh", KanaCategory.BASIC, 0, status = ProgressStatus.NEW, srsStage = 0)
        val freshHints = KanaFlashcardSessionBuilder.intervalHintsFor(freshCard)
        assertEquals("10m", freshHints.againLabel)
        assertEquals("1d", freshHints.goodLabel)
        assertEquals("7d", freshHints.easyLabel)

        val masteredCard = sample("mastered", KanaCategory.BASIC, 1, status = ProgressStatus.MASTERED, srsStage = 3)
        val masteredHints = KanaFlashcardSessionBuilder.intervalHintsFor(masteredCard)
        assertEquals("10m", masteredHints.againLabel)
        assertEquals("14d", masteredHints.goodLabel)
        assertEquals("30d", masteredHints.easyLabel)
    }

    @Test
    fun resolveSessionPlanContinuesRemainingDailyGoalOrStartsFreePractice() {
        val continuing = KanaFlashcardSessionBuilder.resolveSessionPlan(
            dailyTarget = 15,
            completedToday = 5,
        )
        assertEquals(
            FlashcardSessionPlan(
                mode = FlashcardSessionMode.DAILY_GOAL,
                startingCompleted = 5,
                displayTotal = 15,
                cardsToStudy = 10,
            ),
            continuing,
        )

        val alreadyCompleted = KanaFlashcardSessionBuilder.resolveSessionPlan(
            dailyTarget = 15,
            completedToday = 16,
        )
        assertEquals(
            FlashcardSessionPlan(
                mode = FlashcardSessionMode.FREE_PRACTICE,
                startingCompleted = 16,
                displayTotal = 0,
                cardsToStudy = null,
            ),
            alreadyCompleted,
        )

        val forcedFree = KanaFlashcardSessionBuilder.resolveSessionPlan(
            dailyTarget = 15,
            completedToday = 5,
            forceFreePractice = true,
        )
        assertEquals(
            FlashcardSessionPlan(
                mode = FlashcardSessionMode.FREE_PRACTICE,
                startingCompleted = 5,
                displayTotal = 0,
                cardsToStudy = null,
            ),
            forcedFree,
        )

        val standalone = KanaFlashcardSessionBuilder.resolveSessionPlan(
            dailyTarget = null,
            completedToday = 0,
        )
        assertEquals(
            FlashcardSessionPlan(
                mode = FlashcardSessionMode.STANDALONE,
                startingCompleted = 0,
                displayTotal = 10,
                cardsToStudy = 10,
            ),
            standalone,
        )
    }

    @Test
    fun unlimitedSessionSizeReturnsAllScopedItems() {
        val items = listOf(
            sample("b1", KanaCategory.BASIC, 0),
            sample("b2", KanaCategory.BASIC, 1),
            sample("d1", KanaCategory.DAKUTEN, 2),
        )

        val allBasic = KanaFlashcardSessionBuilder.buildSessionQueue(
            allItems = items,
            filter = FlashcardFilter.BASIC,
            sessionSize = null,
            random = Random(42),
        )

        assertEquals(setOf("b1", "b2"), allBasic.map { it.item.id }.toSet())
    }

    private fun sample(
        id: String,
        category: KanaCategory,
        sortOrder: Int,
        status: ProgressStatus = ProgressStatus.NEW,
        srsStage: Int = 0,
        nextReviewAt: Long? = null,
        lastReviewedAt: Long? = null,
    ) = KanaItemWithProgress(
        item = KanaItem(
            id = id,
            script = KanaScript.HIRAGANA,
            category = category,
            groupKey = "a",
            character = "あ",
            romaji = "a",
            exampleWord = "あめ (ame)",
            exampleMeaning = "Rain",
            rowIndex = 0,
            colIndex = 0,
            sortOrder = sortOrder,
        ),
        status = status,
        srsStage = srsStage,
        nextReviewAt = nextReviewAt,
        lastReviewedAt = lastReviewedAt,
    )
}
