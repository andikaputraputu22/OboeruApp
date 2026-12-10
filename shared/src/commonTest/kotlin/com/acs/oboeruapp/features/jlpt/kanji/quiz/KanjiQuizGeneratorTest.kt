package com.acs.oboeruapp.features.jlpt.kanji.quiz

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KanjiQuizGeneratorTest {

    private fun sampleTimeUnit(): List<KanjiItemWithProgress> = listOf(
        // Intentionally includes 日 & 火 which share the Kun'yomi reading "ひ"
        makeKanji("k1", "日", "Day / Sun", listOf("ニチ", "ジツ"), listOf("ひ", "か"), ProgressStatus.LEARNING, 0),
        makeKanji("k2", "月", "Month / Moon", listOf("ゲツ", "ガツ"), listOf("つき"), ProgressStatus.LEARNING, 1),
        makeKanji("k3", "火", "Fire", listOf("カ"), listOf("ひ"), ProgressStatus.NEW, 2),
        makeKanji("k4", "水", "Water", listOf("スイ"), listOf("みず"), ProgressStatus.NEW, 3),
        makeKanji("k5", "木", "Tree / Wood", listOf("モク"), listOf("き"), ProgressStatus.NEW, 4),
        makeKanji("k6", "金", "Gold / Money", listOf("キン"), listOf("かね"), ProgressStatus.NEW, 5),
        makeKanji("k7", "土", "Earth / Soil", listOf("ド"), listOf("つち"), ProgressStatus.NEW, 6),
        makeKanji("k8", "年", "Year", listOf("ネン"), listOf("とし"), ProgressStatus.MASTERED, 7),
        makeKanji("k9", "時", "Time / Hour", listOf("ジ"), listOf("とき"), ProgressStatus.MASTERED, 8),
        makeKanji("k10", "分", "Minute / Part", listOf("ブン"), listOf("わ.ける"), ProgressStatus.MASTERED, 9),
    )

    private fun makeKanji(
        id: String,
        char: String,
        meaning: String,
        onyomi: List<String>,
        kunyomi: List<String>,
        status: ProgressStatus = ProgressStatus.NEW,
        sortOrder: Int = 0,
    ): KanjiItemWithProgress = KanjiItemWithProgress(
        item = KanjiItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_kanji_u02",
            character = char,
            meaning = meaning,
            onyomi = onyomi,
            kunyomi = kunyomi,
            strokeCount = 4,
            radicalHint = null,
            examples = listOf(KanjiExample(char, kunyomi.firstOrNull() ?: onyomi.first(), "ex", meaning)),
            sortOrder = sortOrder,
        ),
        status = status,
    )

    @Test
    fun generatesTenUniqueQuestionsAcrossMeaningAndReadingModes() {
        val unitItems = sampleTimeUnit()

        KanjiQuizDirection.entries.forEach { direction ->
            val questions = KanjiQuizGenerator.generateQuestions(
                unitItems = unitItems,
                direction = direction,
                questionCount = 10,
                random = Random(77),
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
                    KanjiQuizGenerator.correctLabelFor(question.target, direction),
                    correct.primaryLabel,
                )

                if (direction == KanjiQuizDirection.KANJI_TO_READING) {
                    assertNotNull(correct.secondaryLabel)
                    assertTrue(correct.secondaryLabel.isNotBlank())
                } else {
                    assertNull(correct.secondaryLabel)
                }
            }
        }
    }

    @Test
    fun neverIncludesHomophoneDistractorInReadingQuiz() {
        val unitItems = sampleTimeUnit()
        val sunTarget = unitItems.first { it.item.character == "日" }

        repeat(20) { seed ->
            val questions = KanjiQuizGenerator.buildQuestionsForTargets(
                targets = listOf(sunTarget),
                primaryDistractorPool = unitItems,
                direction = KanjiQuizDirection.KANJI_TO_READING,
                random = Random(seed),
            )
            val optionLabels = questions.first().options.map { it.primaryLabel.replace(".", "") }
            assertEquals(4, optionLabels.toSet().size)
            assertTrue(questions.first().options.none { it.itemId == "k3" }) // 火 shares "ひ"
        }
    }

    @Test
    fun fallsBackToFallbackPoolWhenUnitHasFewerThanFourKanji() {
        val smallUnit = sampleTimeUnit().take(2)
        val fallbackPool = sampleTimeUnit().drop(3)

        val questions = KanjiQuizGenerator.generateQuestions(
            unitItems = smallUnit,
            direction = KanjiQuizDirection.KANJI_TO_MEANING,
            questionCount = 10,
            fallbackDistractorPool = fallbackPool,
            random = Random(5),
        )

        assertEquals(2, questions.size)
        questions.forEach { question ->
            assertEquals(4, question.options.size)
            assertEquals(1, question.options.count { it.isCorrect })
        }
    }

    @Test
    fun handlesEmptyInputGracefully() {
        val questions = KanjiQuizGenerator.generateQuestions(
            unitItems = emptyList(),
            direction = KanjiQuizDirection.KANJI_TO_MEANING,
        )
        assertTrue(questions.isEmpty())
    }
}
