package com.acs.oboeruapp.features.jlpt.grammar

import com.acs.oboeruapp.core.data.local.GrammarPackSeedDto
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.grammar.ui.GrammarListFilter
import com.acs.oboeruapp.features.jlpt.grammar.ui.GrammarUnitDetailUiState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class N5GrammarSeedValidationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesGrammarPackSeedDtoCleanly() {
        val sampleJson = """
            {
              "packId": "n5_grammar",
              "jlptLevel": "N5",
              "moduleType": "GRAMMAR",
              "version": 1,
              "units": [
                {
                  "id": "n5_grammar_u01",
                  "unitNumber": 1,
                  "title": "Basic Sentences & Copula",
                  "subtitle": "Core sentence structure",
                  "isFree": true,
                  "items": [
                    {
                      "id": "n5_grammar_001",
                      "pattern": "〜は〜です",
                      "title": "Topic & Polite Copula",
                      "shortMeaning": "A is B",
                      "formation": "Noun A + は + Noun B + です",
                      "explanation": "Marks the topic and equates A with B.",
                      "examples": [
                        {
                          "jp": "私は学生です。",
                          "reading": "わたしはがくせいです。",
                          "romaji": "Watashi wa gakusei desu.",
                          "en": "I am a student."
                        }
                      ],
                      "quiz": [
                        {
                          "sentenceJp": "私___学生です。",
                          "sentenceReading": "わたし___がくせいです。",
                          "sentenceRomaji": "Watashi ___ gakusei desu.",
                          "sentenceEn": "I am a student.",
                          "correctAnswer": "は",
                          "distractors": ["を", "で", "へ"]
                        }
                      ]
                    }
                  ]
                },
                {
                  "id": "n5_grammar_u02",
                  "unitNumber": 2,
                  "title": "Core Particles",
                  "subtitle": "Subjects & objects",
                  "isFree": false,
                  "items": []
                }
              ]
            }
        """.trimIndent()

        val pack = json.decodeFromString<GrammarPackSeedDto>(sampleJson)
        assertEquals("n5_grammar", pack.packId)
        assertEquals("N5", pack.jlptLevel)
        assertEquals("GRAMMAR", pack.moduleType)
        assertEquals(1, pack.version)
        assertEquals(2, pack.units.size)
        assertTrue(pack.units[0].isFree)
        assertFalse(pack.units[1].isFree)
        val firstPattern = pack.units[0].items.first()
        assertEquals("n5_grammar_001", firstPattern.id)
        assertEquals("〜は〜です", firstPattern.pattern)
        assertEquals(1, firstPattern.examples.size)
        assertEquals(1, firstPattern.quiz.size)
        assertEquals("は", firstPattern.quiz.first().correctAnswer)
        assertEquals(3, firstPattern.quiz.first().distractors.size)
    }

    @Test
    fun filtersGrammarItemsAndResolvesPrevNextLessonBounds() {
        val sampleEx = GrammarExample("私は学生です。", "わたしはがくせいです。", "Watashi wa gakusei desu.", "I am a student.")
        val sampleQuiz = GrammarQuizPrompt("私___学生です。", "わたし___がくせいです。", "Watashi ___ gakusei desu.", "I am a student.", "は", listOf("を", "で", "へ"))
        val items = listOf(
            GrammarItemWithProgress(
                item = GrammarItem("g1", JlptLevel.N5, "u1", "〜は〜です", "Copula", "A is B", "N + は + N + です", "Exp", listOf(sampleEx), listOf(sampleQuiz), 0),
                status = ProgressStatus.MASTERED,
            ),
            GrammarItemWithProgress(
                item = GrammarItem("g2", JlptLevel.N5, "u1", "〜か", "Question", "Is it ~?", "Sentence + か", "Exp", listOf(sampleEx), listOf(sampleQuiz), 1),
                status = ProgressStatus.LEARNING,
            ),
            GrammarItemWithProgress(
                item = GrammarItem("g3", JlptLevel.N5, "u1", "〜も", "Also", "Also / too", "N + も", "Exp", listOf(sampleEx), listOf(sampleQuiz), 2),
                status = ProgressStatus.NEW,
            ),
        )

        val firstSelected = GrammarUnitDetailUiState(
            isLoading = false,
            allItems = items,
            selectedFilter = GrammarListFilter.ALL,
            selectedItemId = "g1",
        )
        assertEquals(3, firstSelected.totalCount)
        assertEquals(1, firstSelected.masteredCount)
        assertEquals(1, firstSelected.learningCount)
        assertEquals(2, firstSelected.unmasteredCount)
        assertEquals(33, firstSelected.masteryPercent)
        assertEquals(0, firstSelected.selectedIndex)
        assertFalse(firstSelected.hasPreviousLesson)
        assertTrue(firstSelected.hasNextLesson)

        val middleSelected = firstSelected.copy(selectedItemId = "g2")
        assertTrue(middleSelected.hasPreviousLesson)
        assertTrue(middleSelected.hasNextLesson)

        val lastSelected = firstSelected.copy(selectedItemId = "g3")
        assertTrue(lastSelected.hasPreviousLesson)
        assertFalse(lastSelected.hasNextLesson)

        val unmasteredState = firstSelected.copy(selectedFilter = GrammarListFilter.UNMASTERED, selectedItemId = "missing")
        assertEquals(listOf("g2", "g3"), unmasteredState.filteredItems.map { it.item.id })
        assertNull(unmasteredState.selectedItem)
        assertFalse(unmasteredState.hasPreviousLesson)
        assertFalse(unmasteredState.hasNextLesson)

        val masteredState = firstSelected.copy(selectedFilter = GrammarListFilter.MASTERED)
        assertEquals(listOf("g1"), masteredState.filteredItems.map { it.item.id })
    }
}
