package com.acs.oboeruapp.features.jlpt.kanji.quiz

import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import kotlin.random.Random

enum class KanjiQuizDirection(val label: String) {
    KANJI_TO_MEANING("Meaning"),
    KANJI_TO_READING("Reading"),
}

data class KanjiQuizOption(
    val itemId: String,
    val primaryLabel: String,
    val secondaryLabel: String? = null,
    val isCorrect: Boolean,
)

data class KanjiQuizQuestion(
    val target: KanjiItemWithProgress,
    val direction: KanjiQuizDirection,
    val options: List<KanjiQuizOption>,
)

data class KanjiQuizMissedItem(
    val target: KanjiItemWithProgress,
    val chosenLabel: String,
    val correctLabel: String,
)

object KanjiQuizGenerator {

    const val DEFAULT_QUESTION_COUNT = 10
    const val OPTION_COUNT = 4

    fun generateQuestions(
        unitItems: List<KanjiItemWithProgress>,
        direction: KanjiQuizDirection,
        questionCount: Int = DEFAULT_QUESTION_COUNT,
        fallbackDistractorPool: List<KanjiItemWithProgress> = emptyList(),
        random: Random = Random.Default,
    ): List<KanjiQuizQuestion> {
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
        targets: List<KanjiItemWithProgress>,
        primaryDistractorPool: List<KanjiItemWithProgress>,
        fallbackDistractorPool: List<KanjiItemWithProgress> = emptyList(),
        direction: KanjiQuizDirection,
        random: Random = Random.Default,
    ): List<KanjiQuizQuestion> {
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
        item: KanjiItemWithProgress,
        direction: KanjiQuizDirection,
    ): String = when (direction) {
        KanjiQuizDirection.KANJI_TO_MEANING -> item.item.meaning
        KanjiQuizDirection.KANJI_TO_READING -> item.item.primaryReading
    }

    private fun buildSingleQuestion(
        target: KanjiItemWithProgress,
        primaryPool: List<KanjiItemWithProgress>,
        fallbackPool: List<KanjiItemWithProgress>,
        direction: KanjiQuizDirection,
        random: Random,
    ): KanjiQuizQuestion {
        val shuffledPrimary = primaryPool.shuffled(random)
        val shuffledFallback = fallbackPool.shuffled(random)

        val usedIds = mutableSetOf(target.item.id)
        val usedCharacters = mutableSetOf(target.item.character.trim())
        val usedMeanings = mutableSetOf(target.item.meaning.trim().lowercase())
        val usedReadings = mutableSetOf(target.item.primarySpokenReading.trim())
        val distractors = mutableListOf<KanjiItemWithProgress>()

        for (candidate in shuffledPrimary + shuffledFallback) {
            if (distractors.size >= OPTION_COUNT - 1) break
            val charKey = candidate.item.character.trim()
            val meaningKey = candidate.item.meaning.trim().lowercase()
            val readingKey = candidate.item.primarySpokenReading.trim()

            if (candidate.item.id in usedIds) continue
            if (charKey in usedCharacters || meaningKey in usedMeanings) continue
            if (readingKey.isNotEmpty() && readingKey in usedReadings) continue

            usedIds.add(candidate.item.id)
            usedCharacters.add(charKey)
            usedMeanings.add(meaningKey)
            if (readingKey.isNotEmpty()) usedReadings.add(readingKey)
            distractors.add(candidate)
        }

        val options = buildList(distractors.size + 1) {
            add(toOption(item = target, direction = direction, isCorrect = true))
            distractors.forEach { distractor ->
                add(toOption(item = distractor, direction = direction, isCorrect = false))
            }
        }.shuffled(random)

        return KanjiQuizQuestion(
            target = target,
            direction = direction,
            options = options,
        )
    }

    private fun toOption(
        item: KanjiItemWithProgress,
        direction: KanjiQuizDirection,
        isCorrect: Boolean,
    ): KanjiQuizOption = when (direction) {
        KanjiQuizDirection.KANJI_TO_MEANING -> KanjiQuizOption(
            itemId = item.item.id,
            primaryLabel = item.item.meaning,
            secondaryLabel = null,
            isCorrect = isCorrect,
        )

        KanjiQuizDirection.KANJI_TO_READING -> {
            val reading = item.item.primaryReading
            val romaji = KanaRomajiConverter.toRomaji(reading)
            KanjiQuizOption(
                itemId = item.item.id,
                primaryLabel = reading,
                secondaryLabel = romaji.takeIf { it.isNotBlank() },
                isCorrect = isCorrect,
            )
        }
    }
}
