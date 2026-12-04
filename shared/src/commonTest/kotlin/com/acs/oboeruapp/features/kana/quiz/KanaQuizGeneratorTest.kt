package com.acs.oboeruapp.features.kana.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KanaQuizGeneratorTest {

    @Test
    fun distractorsNeverContainDuplicateRomajiSuchAsJiOrZu() {
        val pool = listOf(
            sample("h_ji_1", KanaCategory.DAKUTEN, "じ", "ji", 0),
            sample("h_ji_2", KanaCategory.DAKUTEN, "ぢ", "ji", 1),
            sample("h_zu_1", KanaCategory.DAKUTEN, "ず", "zu", 2),
            sample("h_zu_2", KanaCategory.DAKUTEN, "づ", "zu", 3),
            sample("h_ga", KanaCategory.DAKUTEN, "が", "ga", 4),
            sample("h_ba", KanaCategory.DAKUTEN, "ば", "ba", 5),
        )

        val kanaToRomaji = KanaQuizGenerator.buildQuestionsForTargets(
            targets = listOf(pool[0]),
            distractorPool = pool,
            direction = QuizDirection.KANA_TO_ROMAJI,
            random = Random(42),
        ).single()

        assertEquals(4, kanaToRomaji.options.size)
        assertEquals(1, kanaToRomaji.options.count { it.isCorrect })
        assertEquals(4, kanaToRomaji.options.map { it.label.lowercase() }.toSet().size)
        assertTrue(kanaToRomaji.options.none { it.itemId == "h_ji_2" })

        val romajiToKana = KanaQuizGenerator.buildQuestionsForTargets(
            targets = listOf(pool[0]),
            distractorPool = pool,
            direction = QuizDirection.ROMAJI_TO_KANA,
            random = Random(42),
        ).single()

        assertEquals("ji", romajiToKana.prompt)
        assertEquals(4, romajiToKana.options.size)
        assertEquals(1, romajiToKana.options.count { it.isCorrect })
        assertTrue(romajiToKana.options.none { it.itemId == "h_ji_2" })

        val audioToKana = KanaQuizGenerator.buildQuestionsForTargets(
            targets = listOf(pool[0]),
            distractorPool = pool,
            direction = QuizDirection.AUDIO_TO_KANA,
            random = Random(42),
        ).single()

        assertEquals("じ", audioToKana.prompt)
        assertEquals(QuizDirection.AUDIO_TO_KANA, audioToKana.direction)
        assertEquals(4, audioToKana.options.size)
        assertEquals(1, audioToKana.options.count { it.isCorrect })
        assertEquals("じ", audioToKana.options.first { it.isCorrect }.label)
        assertTrue(audioToKana.options.none { it.itemId == "h_ji_2" })
    }

    @Test
    fun prefersSameCategoryDistractorsBeforeFallback() {
        val pool = listOf(
            sample("h_kya", KanaCategory.YOON, "きゃ", "kya", 0),
            sample("h_kyu", KanaCategory.YOON, "きゅ", "kyu", 1),
            sample("h_kyo", KanaCategory.YOON, "きょ", "kyo", 2),
            sample("h_sha", KanaCategory.YOON, "しゃ", "sha", 3),
            sample("h_a", KanaCategory.BASIC, "あ", "a", 10),
            sample("h_i", KanaCategory.BASIC, "い", "i", 11),
        )

        val question = KanaQuizGenerator.buildQuestionsForTargets(
            targets = listOf(pool[0]),
            distractorPool = pool,
            direction = QuizDirection.KANA_TO_ROMAJI,
            random = Random(7),
        ).single()

        val optionIds = question.options.map { it.itemId }.toSet()
        assertEquals(setOf("h_kya", "h_kyu", "h_kyo", "h_sha"), optionIds)
    }

    @Test
    fun generateQuestionsPrioritizesLearningThenNewThenMasteredAndScopesFilter() {
        val pool = listOf(
            sample("m1", KanaCategory.BASIC, "あ", "a", 0, status = ProgressStatus.MASTERED, lastReviewedAt = 200L),
            sample("n1", KanaCategory.BASIC, "い", "i", 1, status = ProgressStatus.NEW),
            sample("l1", KanaCategory.BASIC, "う", "u", 2, status = ProgressStatus.LEARNING, nextReviewAt = 100L),
            sample("m0", KanaCategory.BASIC, "え", "e", 3, status = ProgressStatus.MASTERED, lastReviewedAt = 50L),
            sample("d1", KanaCategory.DAKUTEN, "が", "ga", 10, status = ProgressStatus.NEW),
        )

        val basicTwo = KanaQuizGenerator.generateQuestions(
            allItems = pool,
            filter = QuizFilter.BASIC,
            direction = QuizDirection.KANA_TO_ROMAJI,
            questionCount = 2,
            random = Random(12),
        )
        assertEquals(setOf("l1", "n1"), basicTwo.map { it.target.item.id }.toSet())

        val basicThree = KanaQuizGenerator.generateQuestions(
            allItems = pool,
            filter = QuizFilter.BASIC,
            direction = QuizDirection.KANA_TO_ROMAJI,
            questionCount = 3,
            random = Random(12),
        )
        assertEquals(setOf("l1", "n1", "m0"), basicThree.map { it.target.item.id }.toSet())
    }

    @Test
    fun resolveSessionPlanHandlesDailyGoalFreePracticeAndStandalone() {
        assertEquals(
            QuizSessionPlan(
                mode = QuizSessionMode.DAILY_GOAL,
                startingCompleted = 4,
                displayTotal = 10,
                questionCount = 6,
            ),
            KanaQuizGenerator.resolveSessionPlan(dailyTarget = 10, completedToday = 4),
        )

        assertEquals(
            QuizSessionPlan(
                mode = QuizSessionMode.FREE_PRACTICE,
                startingCompleted = 12,
                displayTotal = 0,
                questionCount = 10,
            ),
            KanaQuizGenerator.resolveSessionPlan(dailyTarget = 10, completedToday = 12),
        )

        assertEquals(
            QuizSessionPlan(
                mode = QuizSessionMode.STANDALONE,
                startingCompleted = 0,
                displayTotal = 10,
                questionCount = 10,
            ),
            KanaQuizGenerator.resolveSessionPlan(dailyTarget = null, completedToday = 0),
        )
    }

    private fun sample(
        id: String,
        category: KanaCategory,
        character: String,
        romaji: String,
        sortOrder: Int,
        status: ProgressStatus = ProgressStatus.NEW,
        nextReviewAt: Long? = null,
        lastReviewedAt: Long? = null,
    ) = KanaItemWithProgress(
        item = KanaItem(
            id = id,
            script = KanaScript.HIRAGANA,
            category = category,
            groupKey = romaji,
            character = character,
            romaji = romaji,
            exampleWord = null,
            exampleMeaning = null,
            rowIndex = 0,
            colIndex = 0,
            sortOrder = sortOrder,
        ),
        status = status,
        nextReviewAt = nextReviewAt,
        lastReviewedAt = lastReviewedAt,
    )
}
