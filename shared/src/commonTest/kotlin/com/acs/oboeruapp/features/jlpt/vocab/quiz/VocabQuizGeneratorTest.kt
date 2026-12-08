package com.acs.oboeruapp.features.jlpt.vocab.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VocabQuizGeneratorTest {

    private fun buildUnitItems(count: Int = 12): List<VocabItemWithProgress> =
        (1..count).map { idx ->
            VocabItemWithProgress(
                item = VocabItem(
                    id = "n5_vocab_$idx",
                    level = JlptLevel.N5,
                    unitId = "n5_vocab_u01",
                    word = "単語$idx",
                    reading = "たんご$idx",
                    romaji = "tango$idx",
                    meaning = "Meaning $idx",
                    partOfSpeech = if (idx <= 6) "Noun" else "Verb",
                    exampleJp = "単語$idx です。",
                    exampleReading = "たんご$idx です。",
                    exampleRomaji = "Tango$idx desu.",
                    exampleEn = "It is meaning $idx.",
                    sortOrder = idx - 1,
                ),
                status = when {
                    idx <= 2 -> ProgressStatus.LEARNING
                    idx <= 8 -> ProgressStatus.NEW
                    else -> ProgressStatus.MASTERED
                },
            )
        }

    @Test
    fun generatesExpectedQuestionCountAndUniqueOptionsAcrossAllDirections() {
        val unitItems = buildUnitItems(12)

        VocabQuizDirection.entries.forEach { direction ->
            val questions = VocabQuizGenerator.generateQuestions(
                unitItems = unitItems,
                direction = direction,
                questionCount = 10,
                random = Random(123),
            )

            assertEquals(10, questions.size)
            questions.forEach { question ->
                assertEquals(direction, question.direction)
                assertEquals(4, question.options.size)
                assertEquals(1, question.options.count { it.isCorrect })
                assertEquals(4, question.options.map { it.itemId }.toSet().size)
                assertEquals(4, question.options.map { it.primaryLabel.lowercase() }.toSet().size)

                val correct = question.options.first { it.isCorrect }
                assertEquals(question.target.item.id, correct.itemId)
                assertEquals(
                    VocabQuizGenerator.correctLabelFor(question.target, direction),
                    correct.primaryLabel,
                )

                if (direction == VocabQuizDirection.MEANING_TO_JP) {
                    assertNotNull(correct.reading)
                    assertEquals(question.target.item.reading, correct.reading)
                } else {
                    assertNull(correct.reading)
                }
            }
        }
    }

    @Test
    fun prefersSamePartOfSpeechDistractorsWhenAvailable() {
        val unitItems = buildUnitItems(12)
        val nounTarget = unitItems.first() // idx = 1, Noun; there are 5 other Nouns in unit

        val questions = VocabQuizGenerator.buildQuestionsForTargets(
            targets = listOf(nounTarget),
            primaryDistractorPool = unitItems,
            direction = VocabQuizDirection.JP_TO_MEANING,
            random = Random(99),
        )

        assertEquals(1, questions.size)
        val chosenIds = questions.first().options.map { it.itemId }.toSet()
        val chosenItems = unitItems.filter { it.item.id in chosenIds }
        assertTrue(chosenItems.all { it.item.partOfSpeech == "Noun" })
    }

    @Test
    fun fallsBackToFallbackPoolWhenUnitHasFewerThanFourWords() {
        val smallUnit = buildUnitItems(2)
        val fallbackPool = (101..106).map { idx ->
            VocabItemWithProgress(
                item = VocabItem(
                    id = "fallback_$idx",
                    level = JlptLevel.N5,
                    unitId = "n5_vocab_u02",
                    word = "別$idx",
                    reading = "べつ$idx",
                    romaji = "betsu$idx",
                    meaning = "Extra $idx",
                    partOfSpeech = "Noun",
                    exampleJp = null,
                    exampleReading = null,
                    exampleRomaji = null,
                    exampleEn = null,
                    sortOrder = idx,
                ),
            )
        }

        val questions = VocabQuizGenerator.generateQuestions(
            unitItems = smallUnit,
            direction = VocabQuizDirection.AUDIO_TO_MEANING,
            questionCount = 10,
            fallbackDistractorPool = fallbackPool,
            random = Random(11),
        )

        assertEquals(2, questions.size)
        questions.forEach { question ->
            assertEquals(4, question.options.size)
            assertEquals(1, question.options.count { it.isCorrect })
        }
    }

    @Test
    fun handlesEmptyInputGracefully() {
        val questions = VocabQuizGenerator.generateQuestions(
            unitItems = emptyList(),
            direction = VocabQuizDirection.JP_TO_MEANING,
        )
        assertTrue(questions.isEmpty())
    }
}
