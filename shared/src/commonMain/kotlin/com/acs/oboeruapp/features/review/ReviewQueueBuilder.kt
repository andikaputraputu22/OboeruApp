package com.acs.oboeruapp.features.review

import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.flashcard.KanaFlashcardSessionBuilder
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import kotlin.random.Random

object ReviewQueueBuilder {

    const val AGAIN_REQUEUE_OFFSET = 3

    /**
     * Shuffles unified due SRS cards across Kana, Vocabulary, Kanji, and Grammar
     * so items studied sequentially don't appear in predictable order,
     * while guaranteeing every due item is included in the session.
     */
    fun buildDueQueue(
        dueItems: List<ReviewCard>,
        random: Random = Random.Default,
    ): List<ReviewCard> {
        if (dueItems.size <= 1) return dueItems
        return dueItems.shuffled(random)
    }

    /**
     * Re-inserts a missed review card a few positions ahead in the remaining queue
     * so the learner must recall it again before completing Today's Review.
     */
    fun requeueAfterAgain(
        remainingQueue: List<ReviewCard>,
        missedCard: ReviewCard,
        offset: Int = AGAIN_REQUEUE_OFFSET,
    ): List<ReviewCard> {
        val insertIndex = offset.coerceIn(0, remainingQueue.size)
        return buildList(remainingQueue.size + 1) {
            addAll(remainingQueue.subList(0, insertIndex))
            add(missedCard)
            addAll(remainingQueue.subList(insertIndex, remainingQueue.size))
        }
    }

    fun intervalHintsFor(card: ReviewCard): SrsIntervalHints =
        KanaFlashcardSessionBuilder.intervalHintsFor(card.srsState)

    fun countByType(cards: List<ReviewCard>): Map<StudyItemType, Int> =
        cards.groupingBy { it.itemType }.eachCount()
}
