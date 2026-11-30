package com.acs.oboeruapp.features.review

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ReviewQueueBuilderTest {

    @Test
    fun buildDueQueuePreservesAllItemsAndShufflesOrder() {
        val dueItems = (0 until 10).map { index ->
            sample(
                id = "item_$index",
                script = if (index % 2 == 0) KanaScript.HIRAGANA else KanaScript.KATAKANA,
                sortOrder = index,
            )
        }

        val queue = ReviewQueueBuilder.buildDueQueue(dueItems, random = Random(42))

        assertEquals(dueItems.map { it.item.id }.toSet(), queue.map { it.item.id }.toSet())
        assertNotEquals(dueItems.map { it.item.id }, queue.map { it.item.id })
    }

    @Test
    fun buildDueQueueHandlesEmptyAndSingleItem() {
        assertEquals(emptyList(), ReviewQueueBuilder.buildDueQueue(emptyList()))

        val single = listOf(sample("only_one", KanaScript.HIRAGANA, 0))
        assertEquals(single, ReviewQueueBuilder.buildDueQueue(single))
    }

    @Test
    fun requeueAfterAgainAndIntervalHintsWorkForMixedScripts() {
        val missed = sample("k_shi", KanaScript.KATAKANA, 0, srsStage = 2)
        val c1 = sample("h_a", KanaScript.HIRAGANA, 1)
        val c2 = sample("h_i", KanaScript.HIRAGANA, 2)

        val requeued = ReviewQueueBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1, c2),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("h_a", "h_i", "k_shi"), requeued.map { it.item.id })

        val hints = ReviewQueueBuilder.intervalHintsFor(missed)
        assertEquals("10m", hints.againLabel)
        assertEquals("7d", hints.goodLabel)
        assertEquals("14d", hints.easyLabel)
    }

    private fun sample(
        id: String,
        script: KanaScript,
        sortOrder: Int,
        srsStage: Int = 0,
    ) = KanaItemWithProgress(
        item = KanaItem(
            id = id,
            script = script,
            category = KanaCategory.BASIC,
            groupKey = "a",
            character = if (script == KanaScript.HIRAGANA) "あ" else "ア",
            romaji = "a",
            exampleWord = null,
            exampleMeaning = null,
            rowIndex = 0,
            colIndex = 0,
            sortOrder = sortOrder,
        ),
        status = ProgressStatus.LEARNING,
        srsStage = srsStage,
    )
}
