package com.acs.oboeruapp.features.jlpt.grammar.flashcard

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GrammarFlashcardQueueTest {

    private val now = 1_700_000_000_000L

    private fun sampleGrammar(
        id: String,
        pattern: String = "〜$id",
        status: ProgressStatus = ProgressStatus.NEW,
        srsStage: Int = 0,
        nextReviewAt: Long? = null,
        lastReviewedAt: Long? = null,
        sortOrder: Int = 0,
    ) = GrammarItemWithProgress(
        item = GrammarItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_grammar_u01",
            pattern = pattern,
            title = "Title $id",
            shortMeaning = "Meaning $id",
            formation = "Noun + $pattern",
            explanation = "Explanation for $id",
            examples = emptyList(),
            quizPrompts = emptyList(),
            sortOrder = sortOrder,
        ),
        status = status,
        srsStage = srsStage,
        nextReviewAt = nextReviewAt,
        lastReviewedAt = lastReviewedAt,
    )

    @Test
    fun `countByFilter accurately counts all unmastered and due cards`() {
        val items = listOf(
            sampleGrammar("g1", status = ProgressStatus.NEW),
            sampleGrammar("g2", status = ProgressStatus.LEARNING, nextReviewAt = now - 60_000L),
            sampleGrammar("g3", status = ProgressStatus.LEARNING, nextReviewAt = now + 60_000L),
            sampleGrammar("g4", status = ProgressStatus.MASTERED, nextReviewAt = now - 1_000L),
            sampleGrammar("g5", status = ProgressStatus.MASTERED, nextReviewAt = now + 86_400_000L),
        )

        val counts = GrammarFlashcardQueueBuilder.countByFilter(items, now)

        assertEquals(5, counts.allCount)
        assertEquals(3, counts.unmasteredCount)
        assertEquals(2, counts.dueCount)
    }

    @Test
    fun `DUE filter returns only due cards sorted by earliest review then sortOrder`() {
        val items = listOf(
            sampleGrammar("g1", status = ProgressStatus.NEW, sortOrder = 0),
            sampleGrammar("g2", status = ProgressStatus.LEARNING, nextReviewAt = now - 1_000L, sortOrder = 2),
            sampleGrammar("g3", status = ProgressStatus.LEARNING, nextReviewAt = now - 10_000L, sortOrder = 3),
            sampleGrammar("g4", status = ProgressStatus.MASTERED, nextReviewAt = now - 1_000L, sortOrder = 1),
            sampleGrammar("g5", status = ProgressStatus.LEARNING, nextReviewAt = now + 10_000L, sortOrder = 4),
        )

        val queue = GrammarFlashcardQueueBuilder.buildQueue(
            items = items,
            filter = GrammarFlashcardFilter.DUE,
            nowEpochMillis = now,
            random = Random(1),
        )

        assertEquals(listOf("g3", "g4", "g2"), queue.map { it.item.id })
    }

    @Test
    fun `UNMASTERED filter excludes mastered and prioritizes due learning then learning then new`() {
        val items = listOf(
            sampleGrammar("new_card", status = ProgressStatus.NEW),
            sampleGrammar("mastered_due", status = ProgressStatus.MASTERED, nextReviewAt = now - 5_000L),
            sampleGrammar("learning_future", status = ProgressStatus.LEARNING, nextReviewAt = now + 5_000L),
            sampleGrammar("learning_due", status = ProgressStatus.LEARNING, nextReviewAt = now - 5_000L),
        )

        val queue = GrammarFlashcardQueueBuilder.buildQueue(
            items = items,
            filter = GrammarFlashcardFilter.UNMASTERED,
            nowEpochMillis = now,
            random = Random(42),
        )

        assertEquals(listOf("learning_due", "learning_future", "new_card"), queue.map { it.item.id })
        assertFalse(queue.any { it.status == ProgressStatus.MASTERED })
    }

    @Test
    fun `ALL filter orders due then learning then fresh then mastered`() {
        val items = listOf(
            sampleGrammar("mastered", status = ProgressStatus.MASTERED, nextReviewAt = now + 86_400_000L, lastReviewedAt = now - 1_000L),
            sampleGrammar("fresh", status = ProgressStatus.NEW),
            sampleGrammar("learning", status = ProgressStatus.LEARNING, nextReviewAt = now + 10_000L),
            sampleGrammar("due", status = ProgressStatus.LEARNING, nextReviewAt = now - 10_000L),
        )

        val queue = GrammarFlashcardQueueBuilder.buildQueue(
            items = items,
            filter = GrammarFlashcardFilter.ALL,
            nowEpochMillis = now,
            random = Random(7),
        )

        assertEquals(listOf("due", "learning", "fresh", "mastered"), queue.map { it.item.id })
    }

    @Test
    fun `requeueAfterAgain inserts missed card at offset and clamps for short queues`() {
        val remaining = listOf(
            sampleGrammar("g1"),
            sampleGrammar("g2"),
            sampleGrammar("g3"),
            sampleGrammar("g4"),
        )
        val missed = sampleGrammar("missed")

        val requeued = GrammarFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = remaining,
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("g1", "g2", "g3", "missed", "g4"), requeued.map { it.item.id })

        val shortRequeued = GrammarFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = listOf(sampleGrammar("only")),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("only", "missed"), shortRequeued.map { it.item.id })
    }

    @Test
    fun `intervalHintsFor returns non-blank hints matching SRS stages`() {
        val freshHints = GrammarFlashcardQueueBuilder.intervalHintsFor(
            sampleGrammar("fresh", status = ProgressStatus.NEW, srsStage = 0)
        )
        val advancedHints = GrammarFlashcardQueueBuilder.intervalHintsFor(
            sampleGrammar("adv", status = ProgressStatus.MASTERED, srsStage = 4)
        )

        assertTrue(freshHints.againLabel.isNotBlank())
        assertTrue(freshHints.goodLabel.isNotBlank())
        assertTrue(freshHints.easyLabel.isNotBlank())
        assertTrue(advancedHints.goodLabel != freshHints.goodLabel)
    }

    @Test
    fun `empty input returns empty queue and zero filter counts`() {
        val counts = GrammarFlashcardQueueBuilder.countByFilter(emptyList(), now)
        assertEquals(GrammarFlashcardFilterCounts(0, 0, 0), counts)
        assertTrue(
            GrammarFlashcardQueueBuilder.buildQueue(emptyList(), GrammarFlashcardFilter.ALL, now).isEmpty()
        )
    }
}
