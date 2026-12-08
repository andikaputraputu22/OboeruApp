package com.acs.oboeruapp.features.jlpt.vocab.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlin.random.Random

enum class VocabQuizDirection(val label: String) {
    JP_TO_MEANING("JP → EN"),
    MEANING_TO_JP("EN → JP"),
    AUDIO_TO_MEANING("Listen"),
}

data class VocabQuizOption(
    val itemId: String,
    val primaryLabel: String,
    val reading: String? = null,
    val isCorrect: Boolean,
)

data class VocabQuizQuestion(
    val target: VocabItemWithProgress,
    val direction: VocabQuizDirection,
    val options: List<VocabQuizOption>,
)

data class VocabQuizMissedItem(
    val target: VocabItemWithProgress,
    val chosenLabel: String,
    val correctLabel: String,
)

object VocabQuizGenerator {

    const val DEFAULT_QUESTION_COUNT = 10
    const val OPTION_COUNT = 4

    fun generateQuestions(
        unitItems: List<VocabItemWithProgress>,
        direction: VocabQuizDirection,
        questionCount: Int = DEFAULT_QUESTION_COUNT,
        fallbackDistractorPool: List<VocabItemWithProgress> = emptyList(),
        random: Random = Random.Default,
    ): List<VocabQuizQuestion> {
        if (unitItems.isEmpty()) return emptyList()

        val learning = unitItems
            .filter { it.status == ProgressStatus.LEARNING }
            .shuffled(random)
            .sortedBy { it.nextReviewAt ?: Long.MIN_VALUE }

        val fresh = unitItems
            .filter { it.status == ProgressStatus.NEW }
            .shuffled(random)

        val mastered = unitItems
            .filter { it.status == ProgressStatus.MASTERED }
            .shuffled(random)
            .sortedBy { it.lastReviewedAt ?: Long.MIN_VALUE }

        val prioritized = learning + fresh + mastered
        val limit = questionCount.coerceIn(1, prioritized.size)
        val targets = prioritized.take(limit).shuffled(random)

        val unitIds = unitItems.mapTo(mutableSetOf()) { it.item.id }
        val extraPool = fallbackDistractorPool.filterNot { it.item.id in unitIds }

        return buildQuestionsForTargets(
            targets = targets,
            primaryDistractorPool = unitItems,
            fallbackDistractorPool = extraPool,
            direction = direction,
            random = random,
        )
    }

    fun buildQuestionsForTargets(
        targets: List<VocabItemWithProgress>,
        primaryDistractorPool: List<VocabItemWithProgress>,
        fallbackDistractorPool: List<VocabItemWithProgress> = emptyList(),
        direction: VocabQuizDirection,
        random: Random = Random.Default,
    ): List<VocabQuizQuestion> {
        if (targets.isEmpty()) return emptyList()

        return targets.map { target ->
            buildSingleQuestion(
                target = target,
                primaryPool = primaryDistractorPool,
                fallbackPool = fallbackDistractorPool,
                direction = direction,
                random = random,
            )
        }
    }

    fun correctLabelFor(
        item: VocabItemWithProgress,
        direction: VocabQuizDirection,
    ): String = when (direction) {
        VocabQuizDirection.JP_TO_MEANING,
        VocabQuizDirection.AUDIO_TO_MEANING -> item.item.meaning

        VocabQuizDirection.MEANING_TO_JP -> item.item.word
    }

    private fun buildSingleQuestion(
        target: VocabItemWithProgress,
        primaryPool: List<VocabItemWithProgress>,
        fallbackPool: List<VocabItemWithProgress>,
        direction: VocabQuizDirection,
        random: Random,
    ): VocabQuizQuestion {
        val targetPos = target.item.partOfSpeech.trim().lowercase()
        val samePosPrimary = primaryPool
            .filter { it.item.partOfSpeech.trim().lowercase() == targetPos }
            .shuffled(random)
        val otherPosPrimary = primaryPool
            .filter { it.item.partOfSpeech.trim().lowercase() != targetPos }
            .shuffled(random)
        val shuffledFallback = fallbackPool.shuffled(random)

        val usedIds = mutableSetOf(target.item.id)
        val usedWords = mutableSetOf(target.item.word.trim())
        val usedReadings = mutableSetOf(target.item.reading.trim())
        val usedMeanings = mutableSetOf(target.item.meaning.trim().lowercase())
        val distractors = mutableListOf<VocabItemWithProgress>()

        for (candidate in samePosPrimary + otherPosPrimary + shuffledFallback) {
            if (distractors.size >= OPTION_COUNT - 1) break
            val wordKey = candidate.item.word.trim()
            val readingKey = candidate.item.reading.trim()
            val meaningKey = candidate.item.meaning.trim().lowercase()

            if (candidate.item.id in usedIds) continue
            if (wordKey in usedWords || readingKey in usedReadings || meaningKey in usedMeanings) continue

            usedIds.add(candidate.item.id)
            usedWords.add(wordKey)
            usedReadings.add(readingKey)
            usedMeanings.add(meaningKey)
            distractors.add(candidate)
        }

        val options = buildList(distractors.size + 1) {
            add(toOption(item = target, direction = direction, isCorrect = true))
            distractors.forEach { distractor ->
                add(toOption(item = distractor, direction = direction, isCorrect = false))
            }
        }.shuffled(random)

        return VocabQuizQuestion(
            target = target,
            direction = direction,
            options = options,
        )
    }

    private fun toOption(
        item: VocabItemWithProgress,
        direction: VocabQuizDirection,
        isCorrect: Boolean,
    ): VocabQuizOption = when (direction) {
        VocabQuizDirection.JP_TO_MEANING,
        VocabQuizDirection.AUDIO_TO_MEANING -> VocabQuizOption(
            itemId = item.item.id,
            primaryLabel = item.item.meaning,
            reading = null,
            isCorrect = isCorrect,
        )

        VocabQuizDirection.MEANING_TO_JP -> VocabQuizOption(
            itemId = item.item.id,
            primaryLabel = item.item.word,
            reading = item.item.reading,
            isCorrect = isCorrect,
        )
    }
}
