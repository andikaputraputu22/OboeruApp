package com.acs.oboeruapp.features.jlpt.vocab.flashcard

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VocabFlashcardQueueTest {

    private fun sampleVocab(
        id: String,
        word: String = "言葉$id",
        status: ProgressStatus = ProgressStatus.NEW,
        srsStage: Int = 0,
        nextReviewAt: Long? = null,
        lastReviewedAt: Long? = null,
        sortOrder: Int = 0,
    ): VocabItemWithProgress = VocabItemWithProgress(
        item = VocabItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_vocab_u01",
            word = word,
            reading = word,
            romaji = "kotoba$id",
            meaning = "Meaning $id",
            partOfSpeech = "Noun",
            exampleJp = null,
            exampleReading = null,
            exampleRomaji = null,
            exampleEn = null,
            sortOrder = sortOrder,
        ),
        status = status,
        srsStage = srsStage,
        nextReviewAt = nextReviewAt,
        lastReviewedAt = lastReviewedAt,
    )

    @Test
    fun countsFiltersAccurately() {
        val now = 10_000L
        val items = listOf(
            sampleVocab("due_learning", status = ProgressStatus.LEARNING, nextReviewAt = 5_000L),
            sampleVocab("future_learning", status = ProgressStatus.LEARNING, nextReviewAt = 20_000L),
            sampleVocab("fresh", status = ProgressStatus.NEW),
            sampleVocab("mastered_due", status = ProgressStatus.MASTERED, nextReviewAt = 9_000L),
            sampleVocab("mastered_future", status = ProgressStatus.MASTERED, nextReviewAt = 50_000L),
        )

        val counts = VocabFlashcardQueueBuilder.countByFilter(items, nowEpochMillis = now)
        assertEquals(5, counts.allCount)
        assertEquals(3, counts.unmasteredCount)
        assertEquals(2, counts.dueCount)
    }

    @Test
    fun prioritizesDueThenLearningThenNewThenMasteredForAllFilter() {
        val now = 10_000L
        val dueEarliest = sampleVocab("due_1", status = ProgressStatus.LEARNING, nextReviewAt = 1_000L)
        val dueLater = sampleVocab("due_2", status = ProgressStatus.MASTERED, nextReviewAt = 8_000L)
        val learningFuture = sampleVocab("learning_future", status = ProgressStatus.LEARNING, nextReviewAt = 25_000L)
        val fresh = sampleVocab("fresh", status = ProgressStatus.NEW)
        val masteredOld = sampleVocab("mastered_old", status = ProgressStatus.MASTERED, nextReviewAt = 50_000L, lastReviewedAt = 100L)
        val masteredRecent = sampleVocab("mastered_recent", status = ProgressStatus.MASTERED, nextReviewAt = 60_000L, lastReviewedAt = 900L)

        val queue = VocabFlashcardQueueBuilder.buildQueue(
            items = listOf(masteredRecent, fresh, learningFuture, dueLater, masteredOld, dueEarliest),
            filter = VocabFlashcardFilter.ALL,
            nowEpochMillis = now,
            random = Random(42),
        )

        assertEquals(
            listOf("due_1", "due_2", "learning_future", "fresh", "mastered_old", "mastered_recent"),
            queue.map { it.item.id },
        )
    }

    @Test
    fun filtersUnmasteredAndDueStrictly() {
        val now = 10_000L
        val items = listOf(
            sampleVocab("due_learning", status = ProgressStatus.LEARNING, nextReviewAt = 2_000L, sortOrder = 0),
            sampleVocab("fresh", status = ProgressStatus.NEW, sortOrder = 1),
            sampleVocab("mastered_due", status = ProgressStatus.MASTERED, nextReviewAt = 5_000L, sortOrder = 2),
            sampleVocab("mastered_future", status = ProgressStatus.MASTERED, nextReviewAt = 99_000L, sortOrder = 3),
        )

        val unmasteredQueue = VocabFlashcardQueueBuilder.buildQueue(
            items = items,
            filter = VocabFlashcardFilter.UNMASTERED,
            nowEpochMillis = now,
            random = Random(7),
        )
        assertEquals(listOf("due_learning", "fresh"), unmasteredQueue.map { it.item.id })

        val dueQueue = VocabFlashcardQueueBuilder.buildQueue(
            items = items,
            filter = VocabFlashcardFilter.DUE,
            nowEpochMillis = now,
            random = Random(7),
        )
        assertEquals(listOf("due_learning", "mastered_due"), dueQueue.map { it.item.id })
    }

    @Test
    fun requeueAfterAgainInsertsAtOffsetOrClampsToEnd() {
        val c1 = sampleVocab("c1")
        val c2 = sampleVocab("c2")
        val c3 = sampleVocab("c3")
        val c4 = sampleVocab("c4")
        val missed = sampleVocab("missed")

        val requeuedLong = VocabFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1, c2, c3, c4),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("c1", "c2", "c3", "missed", "c4"), requeuedLong.map { it.item.id })

        val requeuedShort = VocabFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("c1", "missed"), requeuedShort.map { it.item.id })

        val requeuedEmpty = VocabFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = emptyList(),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("missed"), requeuedEmpty.map { it.item.id })
    }

    @Test
    fun intervalHintsProducesNonEmptyLabelsForNewVocab() {
        val hints = VocabFlashcardQueueBuilder.intervalHintsFor(sampleVocab("v1"))
        assertTrue(hints.againLabel.isNotBlank())
        assertTrue(hints.goodLabel.isNotBlank())
        assertTrue(hints.easyLabel.isNotBlank())
    }
}
