package com.acs.oboeruapp.features.jlpt.reading

import com.acs.oboeruapp.core.data.local.ReadingPackSeedDto
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingUnitSection
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingListFilter
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingUnitsUiState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class N5ReadingSeedValidationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesReadingPackSeedDtoCleanly() {
        val sampleJson = """
            {
              "packId": "n5_reading",
              "jlptLevel": "N5",
              "moduleType": "READING",
              "version": 1,
              "units": [
                {
                  "id": "n5_reading_u01",
                  "unitNumber": 1,
                  "title": "Notes & Short Messages",
                  "subtitle": "Everyday memos, chats & invites",
                  "isFree": true,
                  "passages": [
                    {
                      "id": "n5_reading_001",
                      "title": "机の上のメモ",
                      "titleReading": "つくえのうえのメモ",
                      "titleEn": "A Note on the Desk",
                      "category": "Memo",
                      "readingTimeSec": 60,
                      "paragraphs": [
                        {
                          "jp": "今日は五時に帰ります。",
                          "reading": "きょうはごじにかえります。",
                          "romaji": "Kyou wa goji ni kaerimasu.",
                          "en": "I will come home at 5 o'clock today."
                        }
                      ],
                      "keyVocabulary": [
                        {
                          "word": "机",
                          "reading": "つくえ",
                          "romaji": "tsukue",
                          "meaning": "desk"
                        }
                      ],
                      "questions": [
                        {
                          "id": "n5_reading_001_q1",
                          "promptJp": "ケーキはどこにありますか。",
                          "promptReading": "ケーキはどこにありますか。",
                          "promptEn": "Where is the cake?",
                          "options": [
                            { "jp": "机の上", "reading": "つくえのうえ", "en": "On the desk" },
                            { "jp": "冷蔵庫の中", "reading": "れいぞうこのなか", "en": "Inside the fridge" },
                            { "jp": "駅の前", "reading": "えきのまえ", "en": "In front of the station" },
                            { "jp": "テーブルの下", "reading": "テーブルのした", "en": "Under the table" }
                          ],
                          "correctIndex": 1,
                          "explanation": "There is cake inside the refrigerator."
                        }
                      ]
                    }
                  ]
                },
                {
                  "id": "n5_reading_u02",
                  "unitNumber": 2,
                  "title": "Notices, Posters & Schedules",
                  "subtitle": "Store hours & calendars",
                  "isFree": false,
                  "passages": []
                }
              ]
            }
        """.trimIndent()

        val pack = json.decodeFromString<ReadingPackSeedDto>(sampleJson)
        assertEquals("n5_reading", pack.packId)
        assertEquals("N5", pack.jlptLevel)
        assertEquals("READING", pack.moduleType)
        assertEquals(1, pack.version)
        assertEquals(2, pack.units.size)
        assertTrue(pack.units[0].isFree)
        assertFalse(pack.units[1].isFree)

        val passage = pack.units[0].passages.first()
        assertEquals("n5_reading_001", passage.id)
        assertEquals("Memo", passage.category)
        assertEquals(1, passage.paragraphs.size)
        assertEquals(1, passage.keyVocabulary.size)
        assertEquals(1, passage.questions.size)
        assertEquals(4, passage.questions.first().options.size)
        assertEquals(1, passage.questions.first().correctIndex)
    }

    @Test
    fun computesPassageDisplayLabelsAndFiltersUnitsAccurately() {
        val sampleQuestion = ReadingQuestion(
            id = "q1",
            promptJp = "どこですか。",
            promptReading = "どこですか。",
            promptEn = "Where is it?",
            options = listOf(
                ReadingQuestionOption("A", "A", "A"),
                ReadingQuestionOption("B", "B", "B"),
                ReadingQuestionOption("C", "C", "C"),
                ReadingQuestionOption("D", "D", "D"),
            ),
            correctIndex = 0,
            explanation = "Option A.",
        )

        val passage1 = ReadingPassage(
            id = "p1",
            level = JlptLevel.N5,
            unitId = "u1",
            title = "机の上のメモ",
            titleReading = "つくえのうえのメモ",
            titleEn = "A Note on the Desk",
            category = "Memo",
            readingTimeSec = 60,
            paragraphs = listOf(ReadingParagraph("こんにちは。", "こんにちは。", "Konnichiwa.", "Hello.")),
            keyVocabulary = listOf(ReadingKeyWord("机", "つくえ", "tsukue", "desk")),
            questions = listOf(sampleQuestion),
            sortOrder = 0,
        )
        val passage2 = passage1.copy(
            id = "p2",
            readingTimeSec = 85,
            questions = listOf(sampleQuestion, sampleQuestion.copy(id = "q2")),
            sortOrder = 1,
        )
        val passage3 = passage1.copy(
            id = "p3",
            unitId = "u2",
            readingTimeSec = 40,
            questions = listOf(sampleQuestion, sampleQuestion.copy(id = "q3"), sampleQuestion.copy(id = "q4")),
            sortOrder = 2,
        )

        assertEquals("~1 min", passage1.readingTimeLabel)
        assertEquals("1 question", passage1.questionCountLabel)
        assertEquals("~2 min", passage2.readingTimeLabel)
        assertEquals("2 questions", passage2.questionCountLabel)
        assertEquals("~1 min", passage3.readingTimeLabel)

        val unit1 = CurriculumUnitWithProgress(
            unit = CurriculumUnit("u1", JlptLevel.N5, JlptModuleType.READING, 1, "Unit 1", "Sub 1", 2, true, 0),
            masteredCount = 1,
            actualItemCount = 2,
        )
        val unit2 = CurriculumUnitWithProgress(
            unit = CurriculumUnit("u2", JlptLevel.N5, JlptModuleType.READING, 2, "Unit 2", "Sub 2", 1, false, 1),
            masteredCount = 0,
            actualItemCount = 1,
        )

        val state = ReadingUnitsUiState(
            isLoading = false,
            level = JlptLevel.N5,
            sections = listOf(
                ReadingUnitSection(
                    unitWithProgress = unit1,
                    passages = listOf(
                        ReadingPassageWithProgress(passage1, status = ProgressStatus.MASTERED),
                        ReadingPassageWithProgress(passage2, status = ProgressStatus.NEW),
                    ),
                ),
                ReadingUnitSection(
                    unitWithProgress = unit2,
                    passages = listOf(
                        ReadingPassageWithProgress(passage3, status = ProgressStatus.LEARNING),
                    ),
                ),
            ),
            selectedFilter = ReadingListFilter.ALL,
            previewPassageId = "p2",
        )

        assertEquals(3, state.totalPassages)
        assertEquals(1, state.completedPassages)
        assertEquals(2, state.unreadPassages)
        assertEquals(6, state.totalQuestions)
        assertEquals(33, state.masteryPercent)
        assertEquals(2, state.filteredSections.size)
        assertNotNull(state.previewPassage)
        assertEquals("p2", state.previewPassage?.passage?.id)

        val completedOnly = state.copy(selectedFilter = ReadingListFilter.COMPLETED, previewPassageId = "missing")
        assertEquals(1, completedOnly.filteredSections.size)
        assertEquals(listOf("p1"), completedOnly.filteredSections.first().passages.map { it.passage.id })
        assertNull(completedOnly.previewPassage)

        val unreadOnly = state.copy(selectedFilter = ReadingListFilter.UNREAD)
        assertEquals(2, unreadOnly.filteredSections.size)
        assertEquals(listOf("p2"), unreadOnly.filteredSections[0].passages.map { it.passage.id })
        assertEquals(listOf("p3"), unreadOnly.filteredSections[1].passages.map { it.passage.id })
    }
}
