package com.acs.oboeruapp.features.jlpt.kanji

import com.acs.oboeruapp.core.data.local.KanjiPackSeedDto
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiListFilter
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiUnitDetailUiState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class N5KanjiSeedValidationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesKanjiPackSeedDtoCleanly() {
        val sampleJson = """
            {
              "packId": "n5_kanji",
              "jlptLevel": "N5",
              "moduleType": "KANJI",
              "version": 1,
              "units": [
                {
                  "id": "n5_kanji_u01",
                  "unitNumber": 1,
                  "title": "Numbers 1–10",
                  "subtitle": "Essential digits & basic counting",
                  "isFree": true,
                  "items": [
                    {
                      "id": "n5_kanji_001",
                      "character": "一",
                      "meaning": "One",
                      "onyomi": "イチ・イツ",
                      "kunyomi": "ひと.つ",
                      "strokeCount": 1,
                      "radicalHint": "Single horizontal stroke",
                      "examples": [
                        {
                          "word": "一つ",
                          "reading": "ひとつ",
                          "romaji": "hitotsu",
                          "meaning": "One (thing)"
                        }
                      ]
                    }
                  ]
                },
                {
                  "id": "n5_kanji_u02",
                  "unitNumber": 2,
                  "title": "Time & Calendar",
                  "subtitle": "Days of the week & clock time",
                  "isFree": false,
                  "items": []
                }
              ]
            }
        """.trimIndent()

        val pack = json.decodeFromString<KanjiPackSeedDto>(sampleJson)
        assertEquals("n5_kanji", pack.packId)
        assertEquals("N5", pack.jlptLevel)
        assertEquals("KANJI", pack.moduleType)
        assertEquals(1, pack.version)
        assertEquals(2, pack.units.size)
        assertTrue(pack.units[0].isFree)
        assertFalse(pack.units[1].isFree)
        val firstKanji = pack.units[0].items.first()
        assertEquals("n5_kanji_001", firstKanji.id)
        assertEquals("一", firstKanji.character)
        assertEquals(1, firstKanji.strokeCount)
        assertEquals(1, firstKanji.examples.size)
        assertEquals("ひとつ", firstKanji.examples.first().reading)
    }

    @Test
    fun parsesReadingsAndResolvesPrimaryReadingAccurately() {
        assertEquals(listOf("ニチ", "ジツ"), KanjiItem.parseReadings("ニチ・ジツ"))
        assertEquals(emptyList(), KanjiItem.parseReadings(""))
        assertEquals(listOf("た.べる"), KanjiItem.parseReadings(" た.べる "))

        val withKun = KanjiItem(
            id = "n5_kanji_001",
            level = JlptLevel.N5,
            unitId = "n5_kanji_u01",
            character = "一",
            meaning = "One",
            onyomi = listOf("イチ", "イツ"),
            kunyomi = listOf("ひと.つ"),
            strokeCount = 1,
            radicalHint = null,
            examples = emptyList(),
            sortOrder = 0,
        )
        assertEquals("ひと.つ", withKun.primaryReading)
        assertEquals("ひとつ", withKun.primarySpokenReading)

        val onyomiOnly = withKun.copy(
            id = "n5_kanji_025",
            character = "気",
            onyomi = listOf("キ", "ケ"),
            kunyomi = emptyList(),
        )
        assertEquals("キ", onyomiOnly.primaryReading)
        assertEquals("キ", onyomiOnly.primarySpokenReading)
    }

    @Test
    fun filtersKanjiUnitItemsAndComputesMasteryAccurately() {
        val sampleExample = KanjiExample("毎日", "まいにち", "mainichi", "Every day")
        val items = listOf(
            KanjiItemWithProgress(
                item = KanjiItem("k1", JlptLevel.N5, "u1", "日", "Day / Sun", listOf("ニチ"), listOf("ひ"), 4, null, listOf(sampleExample), 0),
                status = ProgressStatus.MASTERED,
            ),
            KanjiItemWithProgress(
                item = KanjiItem("k2", JlptLevel.N5, "u1", "月", "Month / Moon", listOf("ゲツ"), listOf("つき"), 4, null, listOf(sampleExample), 1),
                status = ProgressStatus.LEARNING,
            ),
            KanjiItemWithProgress(
                item = KanjiItem("k3", JlptLevel.N5, "u1", "火", "Fire", listOf("カ"), listOf("ひ"), 4, null, listOf(sampleExample), 2),
                status = ProgressStatus.NEW,
            ),
            KanjiItemWithProgress(
                item = KanjiItem("k4", JlptLevel.N5, "u1", "水", "Water", listOf("スイ"), listOf("みず"), 4, null, listOf(sampleExample), 3),
                status = ProgressStatus.MASTERED,
            ),
        )

        val allState = KanjiUnitDetailUiState(
            isLoading = false,
            allItems = items,
            selectedFilter = KanjiListFilter.ALL,
            selectedItemId = "k2",
        )
        assertEquals(4, allState.totalCount)
        assertEquals(2, allState.masteredCount)
        assertEquals(1, allState.learningCount)
        assertEquals(2, allState.unmasteredCount)
        assertEquals(0.5f, allState.masteryFraction)
        assertEquals(50, allState.masteryPercent)
        assertEquals(4, allState.filteredItems.size)
        assertEquals("k2", allState.selectedItem?.item?.id)

        val unmasteredState = allState.copy(selectedFilter = KanjiListFilter.UNMASTERED, selectedItemId = "missing")
        assertEquals(listOf("k2", "k3"), unmasteredState.filteredItems.map { it.item.id })
        assertNull(unmasteredState.selectedItem)

        val masteredState = allState.copy(selectedFilter = KanjiListFilter.MASTERED)
        assertEquals(listOf("k1", "k4"), masteredState.filteredItems.map { it.item.id })
    }

    @Test
    fun convertsOnyomiAndKunyomiReadingsToRomajiAccurately() {
        assertEquals("ichi", KanaRomajiConverter.toRomaji("イチ"))
        assertEquals("kyuu", KanaRomajiConverter.toRomaji("キュウ"))
        assertEquals("gyou", KanaRomajiConverter.toRomaji("ギョウ"))
        assertEquals("hitotsu", KanaRomajiConverter.toRomaji("ひと.つ"))
        assertEquals("mittsu", KanaRomajiConverter.toRomaji("みっ.つ"))
        assertEquals("atarashii", KanaRomajiConverter.toRomaji("あたら.しい"))
        assertEquals("shougakkou", KanaRomajiConverter.toRomaji("しょうがっこう"))
        assertEquals("", KanaRomajiConverter.toRomaji(""))
    }
}
