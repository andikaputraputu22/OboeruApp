package com.acs.oboeruapp.features.jlpt.grammar.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GrammarQuizGeneratorTest {

    private fun sampleItem(
        id: String,
        pattern: String,
        title: String,
        shortMeaning: String,
        status: ProgressStatus = ProgressStatus.NEW,
        quizPrompts: List<GrammarQuizPrompt> = listOf(
            GrammarQuizPrompt(
                sentenceJp = "私___学生です。",
                sentenceReading = "わたし___がくせいです。",
                sentenceRomaji = "Watashi ___ gakusei desu.",
                sentenceEn = "I am a student.",
                correctAnswer = "は",
                distractors = listOf("を", "で", "へ"),
            )
        ),
        sortOrder: Int = 0,
    ) = GrammarItemWithProgress(
        item = GrammarItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_grammar_u01",
            pattern = pattern,
            title = title,
            shortMeaning = shortMeaning,
            formation = "Noun + $pattern",
            explanation = "Explanation for $pattern",
            examples = emptyList(),
            quizPrompts = quizPrompts,
            sortOrder = sortOrder,
        ),
        status = status,
    )

    private val unitItems = listOf(
        sampleItem("g1", "〜は〜です", "Saying 'A is B'", "A is B", sortOrder = 0),
        sampleItem("g2", "〜じゃありません", "Saying 'A is not B'", "A is not B", sortOrder = 1),
        sampleItem("g3", "〜か", "Asking Questions", "Is it ~?", sortOrder = 2),
        sampleItem("g4", "〜も", "Also / Too", "Also ~", sortOrder = 3),
        sampleItem("g5", "〜の", "Possession & 'of'", "A's B", sortOrder = 4),
        sampleItem("g6", "これ / それ / あれ", "This & That", "This / that", sortOrder = 5),
    )

    @Test
    fun `FILL_BLANK generates cloze questions with 4 unique options and 1 correct answer`() {
        val questions = GrammarQuizGenerator.generateQuestions(
            unitItems = unitItems,
            mode = GrammarQuizMode.FILL_BLANK,
            questionCount = 10,
            random = Random(42),
        )

        assertEquals(6, questions.size)
        questions.forEach { q ->
            assertEquals(GrammarQuizMode.FILL_BLANK, q.mode)
            assertNotNull(q.clozePrompt)
            assertEquals(4, q.options.size)
            assertEquals(1, q.options.count { it.isCorrect })
            assertEquals(4, q.options.map { it.label }.toSet().size)
            assertEquals(4, q.options.map { it.optionId }.toSet().size)
            assertEquals(q.clozePrompt.correctAnswer, q.options.first { it.isCorrect }.label)
            assertEquals(q.clozePrompt.correctAnswer, GrammarQuizGenerator.correctLabelFor(q))
        }
    }

    @Test
    fun `FILL_BLANK skips items without quiz prompts and deduplicates distractors`() {
        val withDupDistractors = sampleItem(
            id = "g_dup",
            pattern = "〜は",
            title = "Topic",
            shortMeaning = "As for ~",
            quizPrompts = listOf(
                GrammarQuizPrompt(
                    sentenceJp = "これ___本です。",
                    sentenceReading = "これ___ほんです。",
                    sentenceRomaji = "Kore ___ hon desu.",
                    sentenceEn = "This is a book.",
                    correctAnswer = "は",
                    distractors = listOf("は", "を", "を", "で", "へ"),
                )
            ),
        )
        val withoutPrompts = sampleItem(
            id = "g_empty",
            pattern = "〜ね",
            title = "Confirmation",
            shortMeaning = "Right?",
            quizPrompts = emptyList(),
        )

        val questions = GrammarQuizGenerator.generateQuestions(
            unitItems = listOf(withDupDistractors, withoutPrompts),
            mode = GrammarQuizMode.FILL_BLANK,
            random = Random(3),
        )

        assertEquals(1, questions.size)
        assertEquals("g_dup", questions.first().target.item.id)
        val labels = questions.first().options.map { it.label }
        assertEquals(4, labels.size)
        assertEquals(4, labels.toSet().size)
    }

    @Test
    fun `MEANING_TO_PATTERN generates 4 distinct pattern options and prioritizes learning over mastered`() {
        val mixed = listOf(
            sampleItem("m1", "〜は〜です", "A is B", "A is B", status = ProgressStatus.MASTERED),
            sampleItem("m2", "〜か", "Questions", "Is it ~?", status = ProgressStatus.MASTERED),
            sampleItem("l1", "〜てください", "Polite Request", "Please do ~", status = ProgressStatus.LEARNING),
            sampleItem("n1", "〜ています", "Ongoing Action", "Is ~ing", status = ProgressStatus.NEW),
        )

        val questions = GrammarQuizGenerator.generateQuestions(
            unitItems = mixed,
            mode = GrammarQuizMode.MEANING_TO_PATTERN,
            questionCount = 2,
            random = Random(99),
        )

        assertEquals(2, questions.size)
        assertEquals(setOf("l1", "n1"), questions.map { it.target.item.id }.toSet())
        questions.forEach { q ->
            assertEquals(GrammarQuizMode.MEANING_TO_PATTERN, q.mode)
            assertNull(q.clozePrompt)
            assertEquals(4, q.options.size)
            assertEquals(1, q.options.count { it.isCorrect })
            assertEquals(q.target.item.pattern, q.options.first { it.isCorrect }.label)
            assertEquals(q.target.item.pattern, GrammarQuizGenerator.correctLabelFor(q))
        }
    }

    @Test
    fun `MEANING_TO_PATTERN uses fallback distractor pool when unit has fewer than 4 items`() {
        val smallUnit = unitItems.take(2)
        val fallback = unitItems.drop(2)

        val questions = GrammarQuizGenerator.generateQuestions(
            unitItems = smallUnit,
            mode = GrammarQuizMode.MEANING_TO_PATTERN,
            fallbackDistractorPool = fallback,
            random = Random(5),
        )

        assertEquals(2, questions.size)
        questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.map { it.label }.toSet().size)
        }
    }

    @Test
    fun `filledSentence helpers replace blank token cleanly`() {
        val prompt = GrammarQuizPrompt(
            sentenceJp = "ちょっと待っ___ください。",
            sentenceReading = "ちょっとまっ___ください。",
            sentenceRomaji = "Chotto mat___ kudasai.",
            sentenceEn = "Please wait a moment.",
            correctAnswer = "て",
            distractors = listOf("た", "ない", "ます"),
        )

        assertEquals("ちょっと待ってください。", GrammarQuizGenerator.filledSentenceJp(prompt))
        assertEquals("ちょっとまってください。", GrammarQuizGenerator.filledSentenceReading(prompt))
        assertEquals("Chotto matte kudasai.", GrammarQuizGenerator.filledSentenceRomaji(prompt))

        val particlePrompt = GrammarQuizPrompt(
            sentenceJp = "私___学生です。",
            sentenceReading = "わたし___がくせいです。",
            sentenceRomaji = "Watashi ___ gakusei desu.",
            sentenceEn = "I am a student.",
            correctAnswer = "は",
            distractors = listOf("を", "で", "へ"),
        )
        assertEquals("Watashi wa gakusei desu.", GrammarQuizGenerator.filledSentenceRomaji(particlePrompt))

        val sentenceStartPrompt = GrammarQuizPrompt(
            sentenceJp = "___は私の新しいペンです。",
            sentenceReading = "___はわたしのあたらしいペンです。",
            sentenceRomaji = "___ wa watashi no atarashii pen desu.",
            sentenceEn = "This is my new pen.",
            correctAnswer = "これ",
            distractors = listOf("ここ", "どれ", "だれ"),
        )
        assertEquals(
            "Kore wa watashi no atarashii pen desu.",
            GrammarQuizGenerator.filledSentenceRomaji(sentenceStartPrompt),
        )
    }

    @Test
    fun `empty unit returns empty question list for both modes`() {
        assertTrue(
            GrammarQuizGenerator.generateQuestions(emptyList(), GrammarQuizMode.FILL_BLANK).isEmpty()
        )
        assertTrue(
            GrammarQuizGenerator.generateQuestions(emptyList(), GrammarQuizMode.MEANING_TO_PATTERN).isEmpty()
        )
    }
}
