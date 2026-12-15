package com.acs.oboeruapp.features.jlpt.grammar.quiz

import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import kotlin.random.Random

enum class GrammarQuizMode(val label: String) {
    FILL_BLANK("Fill Blank"),
    MEANING_TO_PATTERN("Pattern"),
}

data class GrammarQuizOption(
    val optionId: String,
    val label: String,
    val isCorrect: Boolean,
)

data class GrammarQuizQuestion(
    val target: GrammarItemWithProgress,
    val mode: GrammarQuizMode,
    val clozePrompt: GrammarQuizPrompt? = null,
    val options: List<GrammarQuizOption>,
)

data class GrammarQuizMissedItem(
    val target: GrammarItemWithProgress,
    val chosenLabel: String,
    val correctLabel: String,
)

object GrammarQuizGenerator {

    const val DEFAULT_QUESTION_COUNT = 10
    const val OPTION_COUNT = 4
    const val BLANK_TOKEN = "___"

    private val clozeRomajiOverrides: Map<String, String> = mapOf(
        "は" to "wa",
        "へ" to "e",
        "じゃありません" to "ja arimasen",
        "ませんでした" to "masen deshita",
        "ませんか" to "masen ka",
        "ています" to "te imasu",
        "ては" to "te wa",
        "てから" to "te kara",
        "たいです" to "tai desu",
        "まえに" to "mae ni",
        "あとで" to "ato de",
        "ですが" to "desu ga",
        "〜は〜です" to "~ wa ~ desu",
        "〜じゃありません" to "~ ja arimasen",
        "〜の〜" to "~ no ~",
        "これ・それ・あれ" to "kore · sore · are",
        "〜へ" to "~ e",
        "〜があります" to "~ ga arimasu",
        "〜がいます" to "~ ga imasu",
        "〜から〜まで" to "~ kara ~ made",
        "〜や〜など" to "~ ya ~ nado",
        "〜ね / 〜よ" to "~ ne / ~ yo",
        "〜ませんでした" to "~ masen deshita",
        "〜ませんか" to "~ masen ka",
        "〜てください" to "~ te kudasai",
        "〜ています" to "~ te imasu",
        "〜てもいいです" to "~ te mo ii desu",
        "〜てはいけません" to "~ te wa ikemasen",
        "〜てから" to "~ te kara",
        "〜て、〜" to "~ te, ~",
        "い-Adjective (〜くない)" to "i-Adjective (~ kunai)",
        "な-Adjective (〜な / じゃありません)" to "na-Adjective (~ na / ja arimasen)",
        "〜かったです / 〜でした" to "~ katta desu / ~ deshita",
        "〜より〜のほうが" to "~ yori ~ no hou ga",
        "〜で〜がいちばん" to "~ de ~ ga ichiban",
        "〜く / 〜に + Verb" to "~ ku / ~ ni + Verb",
        "〜たいです" to "~ tai desu",
        "〜がほしいです" to "~ ga hoshii desu",
        "〜ことができます" to "~ koto ga dekimasu",
        "〜たことがあります" to "~ ta koto ga arimasu",
        "〜のがすき / じょうず" to "~ no ga suki / jouzu",
        "〜たり〜たりします" to "~ tari ~ tari shimasu",
        "〜から (Reason)" to "~ kara (Reason)",
        "〜が / 〜けれど" to "~ ga / ~ keredo",
        "〜まえに" to "~ mae ni",
        "〜あとで" to "~ ato de",
        "〜つもりです" to "~ tsumori desu",
        "〜とおもいます" to "~ to omoimasu",
    )

    fun generateQuestions(
        unitItems: List<GrammarItemWithProgress>,
        mode: GrammarQuizMode,
        questionCount: Int = DEFAULT_QUESTION_COUNT,
        fallbackDistractorPool: List<GrammarItemWithProgress> = emptyList(),
        random: Random = Random.Default,
    ): List<GrammarQuizQuestion> {
        val eligible = when (mode) {
            GrammarQuizMode.FILL_BLANK -> unitItems.filter { it.item.quizPrompts.isNotEmpty() }
            GrammarQuizMode.MEANING_TO_PATTERN -> unitItems
        }
        if (eligible.isEmpty()) return emptyList()

        val learning = eligible
            .filter { it.status == ProgressStatus.LEARNING }
            .shuffled(random)
            .sortedBy { it.nextReviewAt ?: Long.MIN_VALUE }

        val fresh = eligible
            .filter { it.status == ProgressStatus.NEW }
            .shuffled(random)

        val mastered = eligible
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
            mode = mode,
            random = random,
        )
    }

    fun buildQuestionsForTargets(
        targets: List<GrammarItemWithProgress>,
        primaryDistractorPool: List<GrammarItemWithProgress>,
        fallbackDistractorPool: List<GrammarItemWithProgress> = emptyList(),
        mode: GrammarQuizMode,
        random: Random = Random.Default,
    ): List<GrammarQuizQuestion> {
        if (targets.isEmpty()) return emptyList()

        return targets.mapNotNull { target ->
            when (mode) {
                GrammarQuizMode.FILL_BLANK -> buildClozeQuestion(
                    target = target,
                    random = random,
                )

                GrammarQuizMode.MEANING_TO_PATTERN -> buildPatternQuestion(
                    target = target,
                    primaryPool = primaryDistractorPool,
                    fallbackPool = fallbackDistractorPool,
                    random = random,
                )
            }
        }
    }

    fun correctLabelFor(question: GrammarQuizQuestion): String = when (question.mode) {
        GrammarQuizMode.FILL_BLANK -> question.clozePrompt?.correctAnswer ?: question.target.item.pattern
        GrammarQuizMode.MEANING_TO_PATTERN -> question.target.item.pattern
    }

    fun filledSentenceJp(prompt: GrammarQuizPrompt): String =
        prompt.sentenceJp.replace(BLANK_TOKEN, prompt.correctAnswer)

    fun filledSentenceReading(prompt: GrammarQuizPrompt): String =
        prompt.sentenceReading.replace(BLANK_TOKEN, prompt.correctAnswer)

    fun optionRomajiFor(rawOption: String): String {
        val cleaned = rawOption.trim()
        if (cleaned.isEmpty()) return ""
        clozeRomajiOverrides[cleaned]?.let { return it }
        if (cleaned.any { it in '\u4E00'..'\u9FFF' }) return ""
        val withTil = cleaned.replace("〜", "~")
        return KanaRomajiConverter.toRomaji(withTil)
            .replace("~", "~ ")
            .replace("  ", " ")
            .trim()
    }

    fun answerRomajiFor(prompt: GrammarQuizPrompt): String {
        val cleaned = prompt.correctAnswer.trim()
        val raw = optionRomajiFor(cleaned)
        if (raw.isEmpty()) return ""
        return if (prompt.sentenceRomaji.trimStart().startsWith(BLANK_TOKEN)) {
            raw.replaceFirstChar { it.uppercaseChar() }
        } else {
            raw
        }
    }

    fun filledSentenceRomaji(prompt: GrammarQuizPrompt): String =
        prompt.sentenceRomaji.replace(BLANK_TOKEN, answerRomajiFor(prompt))

    private fun buildClozeQuestion(
        target: GrammarItemWithProgress,
        random: Random,
    ): GrammarQuizQuestion? {
        val prompts = target.item.quizPrompts
        if (prompts.isEmpty()) return null

        val promptIndex = if (prompts.size == 1) 0 else random.nextInt(prompts.size)
        val prompt = prompts.getOrNull(promptIndex) ?: return null

        val correctText = prompt.correctAnswer.trim()
        if (correctText.isEmpty()) return null
        val seenLabels = mutableSetOf(correctText)
        val distinctDistractors = mutableListOf<String>()
        for (raw in prompt.distractors) {
            val cleaned = raw.trim()
            if (cleaned.isNotEmpty() && seenLabels.add(cleaned)) {
                distinctDistractors.add(cleaned)
                if (distinctDistractors.size >= OPTION_COUNT - 1) break
            }
        }

        val options = buildList(distinctDistractors.size + 1) {
            add(
                GrammarQuizOption(
                    optionId = "${target.item.id}_cloze_correct",
                    label = correctText,
                    isCorrect = true,
                )
            )
            distinctDistractors.forEachIndexed { index, distractor ->
                add(
                    GrammarQuizOption(
                        optionId = "${target.item.id}_cloze_d$index",
                        label = distractor,
                        isCorrect = false,
                    )
                )
            }
        }.shuffled(random)

        return GrammarQuizQuestion(
            target = target,
            mode = GrammarQuizMode.FILL_BLANK,
            clozePrompt = prompt,
            options = options,
        )
    }

    private fun buildPatternQuestion(
        target: GrammarItemWithProgress,
        primaryPool: List<GrammarItemWithProgress>,
        fallbackPool: List<GrammarItemWithProgress>,
        random: Random,
    ): GrammarQuizQuestion {
        val shuffledPrimary = primaryPool.shuffled(random)
        val shuffledFallback = fallbackPool.shuffled(random)

        val usedIds = mutableSetOf(target.item.id)
        val usedPatterns = mutableSetOf(target.item.pattern.trim())
        val usedMeanings = mutableSetOf(target.item.shortMeaning.trim().lowercase())
        val distractors = mutableListOf<GrammarItemWithProgress>()

        for (candidate in shuffledPrimary + shuffledFallback) {
            if (distractors.size >= OPTION_COUNT - 1) break
            val patternKey = candidate.item.pattern.trim()
            val meaningKey = candidate.item.shortMeaning.trim().lowercase()

            if (candidate.item.id in usedIds) continue
            if (patternKey in usedPatterns || meaningKey in usedMeanings) continue

            usedIds.add(candidate.item.id)
            usedPatterns.add(patternKey)
            usedMeanings.add(meaningKey)
            distractors.add(candidate)
        }

        val options = buildList(distractors.size + 1) {
            add(
                GrammarQuizOption(
                    optionId = target.item.id,
                    label = target.item.pattern,
                    isCorrect = true,
                )
            )
            distractors.forEach { distractor ->
                add(
                    GrammarQuizOption(
                        optionId = distractor.item.id,
                        label = distractor.item.pattern,
                        isCorrect = false,
                    )
                )
            }
        }.shuffled(random)

        return GrammarQuizQuestion(
            target = target,
            mode = GrammarQuizMode.MEANING_TO_PATTERN,
            clozePrompt = null,
            options = options,
        )
    }
}
