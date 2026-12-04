package com.acs.oboeruapp.features.kana.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import kotlin.random.Random

enum class QuizDirection(val label: String) {
    KANA_TO_ROMAJI("To Romaji"),
    ROMAJI_TO_KANA("To Kana"),
    AUDIO_TO_KANA("Listen"),
}

enum class QuizFilter(val label: String) {
    ALL_MIX("All Mix"),
    BASIC("Basic"),
    DAKUTEN("Dakuten"),
    YOON("Yoon"),
}

enum class QuizSessionMode {
    DAILY_GOAL,
    FREE_PRACTICE,
    MISSED_REVIEW,
    STANDALONE,
}

data class QuizOption(
    val itemId: String,
    val label: String,
    val isCorrect: Boolean,
)

data class QuizQuestion(
    val target: KanaItemWithProgress,
    val prompt: String,
    val direction: QuizDirection,
    val options: List<QuizOption>,
)

data class QuizMissedItem(
    val target: KanaItemWithProgress,
    val chosenLabel: String,
    val correctLabel: String,
)

data class QuizSessionPlan(
    val mode: QuizSessionMode,
    val startingCompleted: Int,
    val displayTotal: Int,
    val questionCount: Int,
)

object KanaQuizGenerator {

    const val DEFAULT_QUESTION_COUNT = 10
    const val MIN_QUESTION_COUNT = 5
    const val MAX_QUESTION_COUNT = 30
    const val OPTION_COUNT = 4

    fun resolveSessionPlan(
        dailyTarget: Int?,
        completedToday: Int,
        forceFreePractice: Boolean = false,
    ): QuizSessionPlan {
        if (dailyTarget == null || dailyTarget <= 0) {
            return QuizSessionPlan(
                mode = QuizSessionMode.STANDALONE,
                startingCompleted = 0,
                displayTotal = DEFAULT_QUESTION_COUNT,
                questionCount = DEFAULT_QUESTION_COUNT,
            )
        }

        val clampedTarget = dailyTarget.coerceIn(MIN_QUESTION_COUNT, MAX_QUESTION_COUNT)
        val safeCompleted = completedToday.coerceAtLeast(0)

        return if (!forceFreePractice && safeCompleted < clampedTarget) {
            QuizSessionPlan(
                mode = QuizSessionMode.DAILY_GOAL,
                startingCompleted = safeCompleted,
                displayTotal = clampedTarget,
                questionCount = clampedTarget - safeCompleted,
            )
        } else {
            QuizSessionPlan(
                mode = QuizSessionMode.FREE_PRACTICE,
                startingCompleted = safeCompleted,
                displayTotal = 0,
                questionCount = clampedTarget,
            )
        }
    }

    fun generateQuestions(
        allItems: List<KanaItemWithProgress>,
        filter: QuizFilter,
        direction: QuizDirection,
        questionCount: Int = DEFAULT_QUESTION_COUNT,
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        if (allItems.isEmpty()) return emptyList()

        val scoped = when (filter) {
            QuizFilter.ALL_MIX -> allItems
            QuizFilter.BASIC -> allItems.filter { it.item.category == KanaCategory.BASIC }
            QuizFilter.DAKUTEN -> allItems.filter { it.item.category == KanaCategory.DAKUTEN }
            QuizFilter.YOON -> allItems.filter { it.item.category == KanaCategory.YOON }
        }
        if (scoped.isEmpty()) return emptyList()

        val learning = scoped
            .filter { it.status == ProgressStatus.LEARNING }
            .shuffled(random)
            .sortedBy { it.nextReviewAt ?: Long.MIN_VALUE }

        val fresh = scoped
            .filter { it.status == ProgressStatus.NEW }
            .shuffled(random)

        val mastered = scoped
            .filter { it.status == ProgressStatus.MASTERED }
            .shuffled(random)
            .sortedBy { it.lastReviewedAt ?: Long.MIN_VALUE }

        val prioritized = learning + fresh + mastered
        val limit = questionCount.coerceIn(1, prioritized.size)
        val targets = prioritized.take(limit).shuffled(random)

        return buildQuestionsForTargets(
            targets = targets,
            distractorPool = allItems,
            direction = direction,
            random = random,
        )
    }

    fun buildQuestionsForTargets(
        targets: List<KanaItemWithProgress>,
        distractorPool: List<KanaItemWithProgress>,
        direction: QuizDirection,
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        if (targets.isEmpty()) return emptyList()

        return targets.map { target ->
            buildSingleQuestion(
                target = target,
                distractorPool = distractorPool,
                direction = direction,
                random = random,
            )
        }
    }

    private fun buildSingleQuestion(
        target: KanaItemWithProgress,
        distractorPool: List<KanaItemWithProgress>,
        direction: QuizDirection,
        random: Random,
    ): QuizQuestion {
        val targetRomajiKey = target.item.romaji.lowercase()
        val targetCharacter = target.item.character

        // Prefer distractors from the same category (e.g., Yoon with Yoon) so length doesn't give away the answer,
        // then fall back to the full script pool. Always deduplicate by both romaji and character
        // so pairs like じ/ぢ ("ji") or ず/づ ("zu") never create ambiguous options.
        val sameCategoryCandidates = distractorPool
            .filter { it.item.category == target.item.category }
            .shuffled(random)
        val otherCategoryCandidates = distractorPool
            .filter { it.item.category != target.item.category }
            .shuffled(random)

        val usedRomaji = mutableSetOf(targetRomajiKey)
        val usedCharacters = mutableSetOf(targetCharacter)
        val distractors = mutableListOf<KanaItemWithProgress>()

        for (candidate in sameCategoryCandidates + otherCategoryCandidates) {
            if (distractors.size >= OPTION_COUNT - 1) break
            val romajiKey = candidate.item.romaji.lowercase()
            val character = candidate.item.character
            if (candidate.item.id == target.item.id) continue
            if (romajiKey in usedRomaji || character in usedCharacters) continue

            usedRomaji.add(romajiKey)
            usedCharacters.add(character)
            distractors.add(candidate)
        }

        val prompt = when (direction) {
            QuizDirection.KANA_TO_ROMAJI -> target.item.character
            QuizDirection.ROMAJI_TO_KANA -> target.item.romaji
            QuizDirection.AUDIO_TO_KANA -> target.item.character
        }

        val options = buildList(distractors.size + 1) {
            add(
                QuizOption(
                    itemId = target.item.id,
                    label = optionLabelFor(target, direction),
                    isCorrect = true,
                )
            )
            distractors.forEach { distractor ->
                add(
                    QuizOption(
                        itemId = distractor.item.id,
                        label = optionLabelFor(distractor, direction),
                        isCorrect = false,
                    )
                )
            }
        }.shuffled(random)

        return QuizQuestion(
            target = target,
            prompt = prompt,
            direction = direction,
            options = options,
        )
    }

    fun optionLabelFor(item: KanaItemWithProgress, direction: QuizDirection): String =
        when (direction) {
            QuizDirection.KANA_TO_ROMAJI -> item.item.romaji
            QuizDirection.ROMAJI_TO_KANA,
            QuizDirection.AUDIO_TO_KANA -> item.item.character
        }
}
