package com.acs.oboeruapp.features.review

import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.flashcard.KanaFlashcardSessionBuilder
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import kotlin.random.Random

object ReviewQueueBuilder {

    const val AGAIN_REQUEUE_OFFSET = 3

    /**
     * Shuffles due SRS items so items studied sequentially don't appear in predictable order,
     * while guaranteeing every due item is included in the session.
     */
    fun buildDueQueue(
        dueItems: List<KanaItemWithProgress>,
        random: Random = Random.Default,
    ): List<KanaItemWithProgress> {
        if (dueItems.size <= 1) return dueItems
        return dueItems.shuffled(random)
    }

    fun requeueAfterAgain(
        remainingQueue: List<KanaItemWithProgress>,
        missedCard: KanaItemWithProgress,
        offset: Int = AGAIN_REQUEUE_OFFSET,
    ): List<KanaItemWithProgress> =
        KanaFlashcardSessionBuilder.requeueAfterAgain(
            remainingQueue = remainingQueue,
            missedCard = missedCard,
            offset = offset,
        )

    fun intervalHintsFor(item: KanaItemWithProgress): SrsIntervalHints =
        KanaFlashcardSessionBuilder.intervalHintsFor(item)
}
