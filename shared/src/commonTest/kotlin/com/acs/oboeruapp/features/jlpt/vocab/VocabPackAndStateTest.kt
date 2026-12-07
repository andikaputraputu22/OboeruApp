package com.acs.oboeruapp.features.jlpt.vocab

import com.acs.oboeruapp.core.data.local.VocabPackSeedDto
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabListFilter
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabUnitDetailUiState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VocabPackAndStateTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesVocabPackSeedDtoCleanly() {
        val sampleJson = """
            {
              "packId": "n5_vocab",
              "jlptLevel": "N5",
              "moduleType": "VOCABULARY",
              "version": 1,
              "units": [
                {
                  "id": "n5_vocab_u01",
                  "unitNumber": 1,
                  "title": "Greetings & Essentials",
                  "subtitle": "Daily greetings",
                  "isFree": true,
                  "items": [
                    {
                      "id": "n5_vocab_001",
                      "word": "おはよう",
                      "reading": "おはよう",
                      "romaji": "ohayou",
                      "meaning": "Good morning",
                      "partOfSpeech": "Expression",
                      "exampleJp": "おはようございます。",
                      "exampleReading": "おはようございます。",
                      "exampleRomaji": "Ohayou gozaimasu.",
                      "exampleEn": "Good morning (polite)."
                    }
                  ]
                },
                {
                  "id": "n5_vocab_u02",
                  "unitNumber": 2,
                  "title": "People & Family",
                  "subtitle": "Pronouns & family",
                  "isFree": false,
                  "items": []
                }
              ]
            }
        """.trimIndent()

        val pack = json.decodeFromString<VocabPackSeedDto>(sampleJson)
        assertEquals("n5_vocab", pack.packId)
        assertEquals("N5", pack.jlptLevel)
        assertEquals("VOCABULARY", pack.moduleType)
        assertEquals(1, pack.version)
        assertEquals(2, pack.units.size)
        assertTrue(pack.units[0].isFree)
        assertFalse(pack.units[1].isFree)
        assertEquals("n5_vocab_001", pack.units[0].items.first().id)
        assertEquals("Ohayou gozaimasu.", pack.units[0].items.first().exampleRomaji)
    }

    @Test
    fun filtersVocabUnitItemsAndComputesMasteryAccurately() {
        val items = listOf(
            VocabItemWithProgress(
                item = VocabItem("v1", JlptLevel.N5, "u1", "私", "わたし", "watashi", "I", "Pronoun", null, null, null, null, 0),
                status = ProgressStatus.MASTERED,
            ),
            VocabItemWithProgress(
                item = VocabItem("v2", JlptLevel.N5, "u1", "友達", "ともだち", "tomodachi", "Friend", "Noun", null, null, null, null, 1),
                status = ProgressStatus.LEARNING,
            ),
            VocabItemWithProgress(
                item = VocabItem("v3", JlptLevel.N5, "u1", "先生", "せんせい", "sensei", "Teacher", "Noun", null, null, null, null, 2),
                status = ProgressStatus.NEW,
            ),
            VocabItemWithProgress(
                item = VocabItem("v4", JlptLevel.N5, "u1", "学生", "がくせい", "gakusei", "Student", "Noun", null, null, null, null, 3),
                status = ProgressStatus.MASTERED,
            ),
        )

        val allState = VocabUnitDetailUiState(
            isLoading = false,
            allItems = items,
            selectedFilter = VocabListFilter.ALL,
            selectedItemId = "v2",
        )
        assertEquals(4, allState.totalCount)
        assertEquals(2, allState.masteredCount)
        assertEquals(1, allState.learningCount)
        assertEquals(2, allState.unmasteredCount)
        assertEquals(0.5f, allState.masteryFraction)
        assertEquals(50, allState.masteryPercent)
        assertEquals(4, allState.filteredItems.size)
        assertEquals("v2", allState.selectedItem?.item?.id)

        val unmasteredState = allState.copy(selectedFilter = VocabListFilter.UNMASTERED, selectedItemId = "missing")
        assertEquals(listOf("v2", "v3"), unmasteredState.filteredItems.map { it.item.id })
        assertNull(unmasteredState.selectedItem)

        val masteredState = allState.copy(selectedFilter = VocabListFilter.MASTERED)
        assertEquals(listOf("v1", "v4"), masteredState.filteredItems.map { it.item.id })
    }
}
