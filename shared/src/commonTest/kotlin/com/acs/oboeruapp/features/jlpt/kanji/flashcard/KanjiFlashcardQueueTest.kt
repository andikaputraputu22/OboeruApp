package com.acs.oboeruapp.features.jlpt.kanji.flashcard

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KanjiFlashcardQueueTest {

    private fun sampleKanji(
        id: String,
        char: String,
        status: ProgressStatus = ProgressStatus.NEW,
        srsStage: Int = 0,
        nextReviewAt: Long? = null,
        lastReviewedAt: Long? = null,
        sortOrder: Int = 0,
    ): KanjiItemWithProgress = KanjiItemWithProgress(
        item = KanjiItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_kanji_u01",
            character = char,
            meaning = "Meaning $id",
            onyomi = listOf("イチ"),
            kunyomi = listOf("ひと.つ"),
            strokeCount = 3,
            radicalHint = null,
            examples = emptyList(),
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
            sampleKanji("due_learning", "一", status = ProgressStatus.LEARNING, nextReviewAt = 4_000L),
            sampleKanji("future_learning", "二", status = ProgressStatus.LEARNING, nextReviewAt = 30_000L),
            sampleKanji("fresh", "三", status = ProgressStatus.NEW),
            sampleKanji("mastered_due", "四", status = ProgressStatus.MASTERED, nextReviewAt = 9_500L),
            sampleKanji("mastered_future", "五", status = ProgressStatus.MASTERED, nextReviewAt = 90_000L),
        )

        val counts = KanjiFlashcardQueueBuilder.countByFilter(items, nowEpochMillis = now)
        assertEquals(5, counts.allCount)
        assertEquals(3, counts.unmasteredCount)
        assertEquals(2, counts.dueCount)
    }

    @Test
    fun prioritizesDueThenLearningThenNewThenMasteredForAllFilter() {
        val now = 10_000L
        val dueEarliest = sampleKanji("due_1", "一", status = ProgressStatus.LEARNING, nextReviewAt = 1_000L)
        val dueLater = sampleKanji("due_2", "二", status = ProgressStatus.MASTERED, nextReviewAt = 8_000L)
        val learningFuture = sampleKanji("learning_future", "三", status = ProgressStatus.LEARNING, nextReviewAt = 25_000L)
        val fresh = sampleKanji("fresh", "四", status = ProgressStatus.NEW)
        val masteredOld = sampleKanji("mastered_old", "五", status = ProgressStatus.MASTERED, nextReviewAt = 50_000L, lastReviewedAt = 100L)
        val masteredRecent = sampleKanji("mastered_recent", "六", status = ProgressStatus.MASTERED, nextReviewAt = 60_000L, lastReviewedAt = 900L)

        val queue = KanjiFlashcardQueueBuilder.buildQueue(
            items = listOf(masteredRecent, fresh, learningFuture, dueLater, masteredOld, dueEarliest),
            filter = KanjiFlashcardFilter.ALL,
            nowEpochMillis = now,
            random = Random(42),
        )

        assertEquals(
            listOf("due_1", "due_2", "learning_future", "fresh", "mastered_old", "mastered_recent"),
            queue.map { it.item.id },
        )
    }

    @Test
    fun requeueAfterAgainInsertsAtOffsetOrClampsToEnd() {
        val c1 = sampleKanji("c1", "一")
        val c2 = sampleKanji("c2", "二")
        val c3 = sampleKanji("c3", "三")
        val c4 = sampleKanji("c4", "四")
        val missed = sampleKanji("missed", "五")

        val requeuedLong = KanjiFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = listOf(c1, c2, c3, c4),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("c1", "c2", "c3", "missed", "c4"), requeuedLong.map { it.item.id })

        val requeuedEmpty = KanjiFlashcardQueueBuilder.requeueAfterAgain(
            remainingQueue = emptyList(),
            missedCard = missed,
            offset = 3,
        )
        assertEquals(listOf("missed"), requeuedEmpty.map { it.item.id })
    }

    @Test
    fun intervalHintsProducesNonEmptyLabels() {
        val hints = KanjiFlashcardQueueBuilder.intervalHintsFor(sampleKanji("k1", "一"))
        assertTrue(hints.againLabel.isNotBlank())
        assertTrue(hints.goodLabel.isNotBlank())
        assertTrue(hints.easyLabel.isNotBlank())
    }
}
