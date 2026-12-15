package com.acs.oboeruapp.features.jlpt.matome.domain

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizGenerator
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizGenerator
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeMissedItem
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeQuestion
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizGenerator
import kotlin.random.Random

object MatomeCheckpointGenerator {

    fun generateVocabCheckpoint(
        itemsByUnit: Map<String, List<VocabItemWithProgress>>,
        unitIds: List<String>,
        questionCount: Int = 15,
        random: Random = Random.Default,
    ): List<MatomeQuestion.Vocab> {
        val allPool = unitIds.flatMap { itemsByUnit[it].orEmpty() }.distinctBy { it.item.id }
        if (allPool.isEmpty() || questionCount <= 0) return emptyList()

        val targets = sampleBalancedTargets(
            itemsByUnit = itemsByUnit,
            unitIds = unitIds,
            targetCount = questionCount.coerceAtMost(allPool.size),
            idOf = { it.item.id },
            statusOf = { it.status },
            nextReviewOf = { it.nextReviewAt },
            lastReviewedOf = { it.lastReviewedAt },
            random = random,
        )

        val directions = listOf(
            VocabQuizDirection.JP_TO_MEANING,
            VocabQuizDirection.MEANING_TO_JP,
            VocabQuizDirection.AUDIO_TO_MEANING,
        )

        return targets.mapIndexedNotNull { index, target ->
            val direction = directions[index % directions.size]
            VocabQuizGenerator.buildQuestionsForTargets(
                targets = listOf(target),
                primaryDistractorPool = allPool,
                direction = direction,
                random = random,
            ).firstOrNull()?.let { MatomeQuestion.Vocab(it) }
        }.shuffled(random)
    }

    fun generateKanjiCheckpoint(
        itemsByUnit: Map<String, List<KanjiItemWithProgress>>,
        unitIds: List<String>,
        questionCount: Int = 12,
        random: Random = Random.Default,
    ): List<MatomeQuestion.Kanji> {
        val allPool = unitIds.flatMap { itemsByUnit[it].orEmpty() }.distinctBy { it.item.id }
        if (allPool.isEmpty() || questionCount <= 0) return emptyList()

        val targets = sampleBalancedTargets(
            itemsByUnit = itemsByUnit,
            unitIds = unitIds,
            targetCount = questionCount.coerceAtMost(allPool.size),
            idOf = { it.item.id },
            statusOf = { it.status },
            nextReviewOf = { it.nextReviewAt },
            lastReviewedOf = { it.lastReviewedAt },
            random = random,
        )

        val directions = listOf(
            KanjiQuizDirection.KANJI_TO_MEANING,
            KanjiQuizDirection.KANJI_TO_READING,
        )

        return targets.mapIndexedNotNull { index, target ->
            val direction = directions[index % directions.size]
            KanjiQuizGenerator.buildQuestionsForTargets(
                targets = listOf(target),
                primaryDistractorPool = allPool,
                direction = direction,
                random = random,
            ).firstOrNull()?.let { MatomeQuestion.Kanji(it) }
        }.shuffled(random)
    }

    fun generateGrammarCheckpoint(
        itemsByUnit: Map<String, List<GrammarItemWithProgress>>,
        unitIds: List<String>,
        questionCount: Int = 12,
        random: Random = Random.Default,
    ): List<MatomeQuestion.Grammar> {
        val allPool = unitIds.flatMap { itemsByUnit[it].orEmpty() }.distinctBy { it.item.id }
        if (allPool.isEmpty() || questionCount <= 0) return emptyList()

        val targets = sampleBalancedTargets(
            itemsByUnit = itemsByUnit,
            unitIds = unitIds,
            targetCount = questionCount.coerceAtMost(allPool.size),
            idOf = { it.item.id },
            statusOf = { it.status },
            nextReviewOf = { it.nextReviewAt },
            lastReviewedOf = { it.lastReviewedAt },
            random = random,
        )

        return targets.mapIndexedNotNull { index, target ->
            val preferredMode = if (index % 2 == 0) {
                GrammarQuizMode.FILL_BLANK
            } else {
                GrammarQuizMode.MEANING_TO_PATTERN
            }
            val effectiveMode = if (
                preferredMode == GrammarQuizMode.FILL_BLANK &&
                target.item.quizPrompts.isEmpty()
            ) {
                GrammarQuizMode.MEANING_TO_PATTERN
            } else {
                preferredMode
            }
            GrammarQuizGenerator.buildQuestionsForTargets(
                targets = listOf(target),
                primaryDistractorPool = allPool,
                mode = effectiveMode,
                random = random,
            ).firstOrNull()?.let { MatomeQuestion.Grammar(it) }
        }.shuffled(random)
    }

    fun rebuildMissedQuestions(
        missedItems: List<MatomeMissedItem>,
        random: Random = Random.Default,
    ): List<MatomeQuestion> = missedItems
        .distinctBy { it.question.id }
        .map { missed ->
            when (val q = missed.question) {
                is MatomeQuestion.Vocab -> q.copy(
                    question = q.question.copy(options = q.question.options.shuffled(random)),
                )

                is MatomeQuestion.Kanji -> q.copy(
                    question = q.question.copy(options = q.question.options.shuffled(random)),
                )

                is MatomeQuestion.Grammar -> q.copy(
                    question = q.question.copy(options = q.question.options.shuffled(random)),
                )
            }
        }
        .shuffled(random)

    internal fun <T> sampleBalancedTargets(
        itemsByUnit: Map<String, List<T>>,
        unitIds: List<String>,
        targetCount: Int,
        idOf: (T) -> String,
        statusOf: (T) -> ProgressStatus,
        nextReviewOf: (T) -> Long?,
        lastReviewedOf: (T) -> Long?,
        random: Random,
    ): List<T> {
        if (unitIds.isEmpty() || targetCount <= 0) return emptyList()

        val orderedByUnit = unitIds.map { unitId ->
            prioritizeItems(
                items = itemsByUnit[unitId].orEmpty(),
                statusOf = statusOf,
                nextReviewOf = nextReviewOf,
                lastReviewedOf = lastReviewedOf,
                random = random,
            )
        }

        val nonEmptyUnitCount = orderedByUnit.count { it.isNotEmpty() }
        if (nonEmptyUnitCount == 0) return emptyList()

        val baseQuota = targetCount / nonEmptyUnitCount
        val extraCount = targetCount % nonEmptyUnitCount
        val picked = mutableListOf<T>()
        val pickedIds = mutableSetOf<String>()
        val leftovers = mutableListOf<T>()

        var unitSlot = 0
        for (unitItems in orderedByUnit) {
            if (unitItems.isEmpty()) continue
            val quota = baseQuota + if (unitSlot < extraCount) 1 else 0
            unitSlot++

            var taken = 0
            for (item in unitItems) {
                val id = idOf(item)
                if (id in pickedIds) continue
                if (taken < quota && picked.size < targetCount) {
                    picked.add(item)
                    pickedIds.add(id)
                    taken++
                } else {
                    leftovers.add(item)
                }
            }
        }

        if (picked.size < targetCount && leftovers.isNotEmpty()) {
            for (item in leftovers.shuffled(random)) {
                if (picked.size >= targetCount) break
                val id = idOf(item)
                if (pickedIds.add(id)) {
                    picked.add(item)
                }
            }
        }

        return picked
    }

    private fun <T> prioritizeItems(
        items: List<T>,
        statusOf: (T) -> ProgressStatus,
        nextReviewOf: (T) -> Long?,
        lastReviewedOf: (T) -> Long?,
        random: Random,
    ): List<T> {
        val learning = items
            .filter { statusOf(it) == ProgressStatus.LEARNING }
            .shuffled(random)
            .sortedBy { nextReviewOf(it) ?: Long.MIN_VALUE }
        val fresh = items
            .filter { statusOf(it) == ProgressStatus.NEW }
            .shuffled(random)
        val mastered = items
            .filter { statusOf(it) == ProgressStatus.MASTERED }
            .shuffled(random)
            .sortedBy { lastReviewedOf(it) ?: Long.MIN_VALUE }
        return learning + fresh + mastered
    }
}
