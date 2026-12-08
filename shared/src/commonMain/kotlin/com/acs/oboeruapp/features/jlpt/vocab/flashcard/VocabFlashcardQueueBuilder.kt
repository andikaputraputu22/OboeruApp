package com.acs.oboeruapp.features.jlpt.vocab.flashcard

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.domain.srs.SrsState
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.kana.flashcard.KanaFlashcardSessionBuilder
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import kotlin.random.Random

enum class VocabFlashcardFilter(val label: String) {
    ALL("All"),
    UNMASTERED("To Learn"),
    DUE("Due"),
}

data class VocabFlashcardFilterCounts(
    val allCount: Int = 0,
    val unmasteredCount: Int = 0,
    val dueCount: Int = 0,
)

object VocabFlashcardQueueBuilder {

    const val AGAIN_REQUEUE_OFFSET = 3

    fun isDue(item: VocabItemWithProgress, nowEpochMillis: Long): Boolean {
        val scheduledAt = item.nextReviewAt ?: return false
        return scheduledAt <= nowEpochMillis
    }

    fun countByFilter(
        items: List<VocabItemWithProgress>,
        nowEpochMillis: Long,
    ): VocabFlashcardFilterCounts = VocabFlashcardFilterCounts(
        allCount = items.size,
        unmasteredCount = items.count { it.status != ProgressStatus.MASTERED },
        dueCount = items.count { isDue(it, nowEpochMillis) },
    )

    fun buildQueue(
        items: List<VocabItemWithProgress>,
        filter: VocabFlashcardFilter,
        nowEpochMillis: Long,
        random: Random = Random.Default,
    ): List<VocabItemWithProgress> {
        if (items.isEmpty()) return emptyList()

        return when (filter) {
            VocabFlashcardFilter.DUE -> {
                items
                    .filter { isDue(it, nowEpochMillis) }
                    .sortedWith(compareBy<VocabItemWithProgress> { it.nextReviewAt ?: Long.MIN_VALUE }.thenBy { it.item.sortOrder })
            }

            VocabFlashcardFilter.UNMASTERED -> {
                val unmastered = items.filter { it.status != ProgressStatus.MASTERED }
                val dueLearning = unmastered
                    .filter { it.status == ProgressStatus.LEARNING && isDue(it, nowEpochMillis) }
                    .sortedBy { it.nextReviewAt ?: Long.MIN_VALUE }
                val otherLearning = unmastered
                    .filter { it.status == ProgressStatus.LEARNING && !isDue(it, nowEpochMillis) }
                    .shuffled(random)
                    .sortedBy { it.nextReviewAt ?: Long.MAX_VALUE }
                val fresh = unmastered
                    .filter { it.status == ProgressStatus.NEW }
                    .shuffled(random)
                dueLearning + otherLearning + fresh
            }

            VocabFlashcardFilter.ALL -> {
                val due = items
                    .filter { isDue(it, nowEpochMillis) }
                    .sortedBy { it.nextReviewAt ?: Long.MIN_VALUE }
                val dueIds = due.mapTo(mutableSetOf()) { it.item.id }

                val remaining = items.filterNot { it.item.id in dueIds }
                val learning = remaining
                    .filter { it.status == ProgressStatus.LEARNING }
                    .shuffled(random)
                    .sortedBy { it.nextReviewAt ?: Long.MAX_VALUE }
                val fresh = remaining
                    .filter { it.status == ProgressStatus.NEW }
                    .shuffled(random)
                val mastered = remaining
                    .filter { it.status == ProgressStatus.MASTERED }
                    .shuffled(random)
                    .sortedBy { it.lastReviewedAt ?: Long.MIN_VALUE }
                due + learning + fresh + mastered
            }
        }
    }

    /**
     * Re-inserts a missed card a few positions ahead in the remaining queue
     * so the learner must recall it again before completing the unit session.
     */
    fun requeueAfterAgain(
        remainingQueue: List<VocabItemWithProgress>,
        missedCard: VocabItemWithProgress,
        offset: Int = AGAIN_REQUEUE_OFFSET,
    ): List<VocabItemWithProgress> {
        val insertIndex = offset.coerceIn(0, remainingQueue.size)
        return buildList(remainingQueue.size + 1) {
            addAll(remainingQueue.subList(0, insertIndex))
            add(missedCard)
            addAll(remainingQueue.subList(insertIndex, remainingQueue.size))
        }
    }

    fun intervalHintsFor(item: VocabItemWithProgress): SrsIntervalHints =
        KanaFlashcardSessionBuilder.intervalHintsFor(
            SrsState(
                status = item.status,
                srsStage = item.srsStage,
                nextReviewAt = item.nextReviewAt,
                correctCount = item.correctCount,
                wrongCount = item.wrongCount,
            )
        )
}
