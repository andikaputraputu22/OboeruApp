package com.acs.oboeruapp.features.jlpt

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiListFilter
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiUnitDetailUiState
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabListFilter
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabUnitDetailUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DetailStepperStateTest {

    @Test
    fun kanjiDetailUiStateTracksStepperIndexAndBounds() {
        val items = listOf(
            sampleKanji("k1", "一", ProgressStatus.MASTERED, 0),
            sampleKanji("k2", "二", ProgressStatus.LEARNING, 1),
            sampleKanji("k3", "三", ProgressStatus.NEW, 2),
        )

        val first = KanjiUnitDetailUiState(
            isLoading = false,
            allItems = items,
            selectedFilter = KanjiListFilter.UNMASTERED,
            selectedItemId = "k1",
        )
        assertEquals(0, first.selectedIndex)
        assertEquals("k1", first.selectedItem?.item?.id)
        assertFalse(first.hasPreviousItem)
        assertTrue(first.hasNextItem)

        val middle = first.copy(selectedItemId = "k2")
        assertEquals(1, middle.selectedIndex)
        assertTrue(middle.hasPreviousItem)
        assertTrue(middle.hasNextItem)

        val last = first.copy(selectedItemId = "k3")
        assertEquals(2, last.selectedIndex)
        assertTrue(last.hasPreviousItem)
        assertFalse(last.hasNextItem)

        val missing = first.copy(selectedItemId = "unknown")
        assertEquals(-1, missing.selectedIndex)
        assertNull(missing.selectedItem)
        assertFalse(missing.hasPreviousItem)
        assertFalse(missing.hasNextItem)
    }

    @Test
    fun vocabDetailUiStateTracksStepperIndexAndBounds() {
        val items = listOf(
            sampleVocab("v1", "私", ProgressStatus.MASTERED, 0),
            sampleVocab("v2", "友達", ProgressStatus.NEW, 1),
        )

        val first = VocabUnitDetailUiState(
            isLoading = false,
            allItems = items,
            selectedFilter = VocabListFilter.UNMASTERED,
            selectedItemId = "v1",
        )
        assertEquals(0, first.selectedIndex)
        assertEquals("v1", first.selectedItem?.item?.id)
        assertFalse(first.hasPreviousItem)
        assertTrue(first.hasNextItem)

        val last = first.copy(selectedItemId = "v2")
        assertEquals(1, last.selectedIndex)
        assertTrue(last.hasPreviousItem)
        assertFalse(last.hasNextItem)

        val single = VocabUnitDetailUiState(
            isLoading = false,
            allItems = listOf(items.first()),
            selectedItemId = "v1",
        )
        assertFalse(single.hasPreviousItem)
        assertFalse(single.hasNextItem)
    }

    private fun sampleKanji(
        id: String,
        character: String,
        status: ProgressStatus,
        sortOrder: Int,
    ) = KanjiItemWithProgress(
        item = KanjiItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_kanji_u01",
            character = character,
            meaning = "Number",
            onyomi = listOf("イチ"),
            kunyomi = listOf("ひと"),
            strokeCount = 1,
            radicalHint = null,
            examples = emptyList(),
            sortOrder = sortOrder,
        ),
        status = status,
    )

    private fun sampleVocab(
        id: String,
        word: String,
        status: ProgressStatus,
        sortOrder: Int,
    ) = VocabItemWithProgress(
        item = VocabItem(
            id = id,
            level = JlptLevel.N5,
            unitId = "n5_vocab_u01",
            word = word,
            reading = "わたし",
            romaji = "watashi",
            meaning = "I",
            partOfSpeech = "Pronoun",
            exampleJp = null,
            exampleReading = null,
            exampleRomaji = null,
            exampleEn = null,
            sortOrder = sortOrder,
        ),
        status = status,
    )
}
