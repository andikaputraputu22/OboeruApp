package com.acs.oboeruapp.features.review

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.domain.srs.SrsCalculator
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnifiedReviewQueueTest {

    private val now = 1_700_000_000_000L

    private fun kanaCard(id: String, script: KanaScript = KanaScript.HIRAGANA) = ReviewCard.Kana(
        KanaItemWithProgress(
            item = KanaItem(
                id = id,
                script = script,
                category = KanaCategory.BASIC,
                groupKey = "a",
                character = "あ",
                romaji = "a",
                exampleWord = null,
                exampleMeaning = null,
                rowIndex = 0,
                colIndex = 0,
                sortOrder = 0,
            ),
            status = ProgressStatus.LEARNING,
            srsStage = 1,
            nextReviewAt = now - 10_000L,
        )
    )

    private fun vocabCard(id: String, srsStage: Int = 2) = ReviewCard.Vocab(
        VocabItemWithProgress(
            item = VocabItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_vocab_u01",
                word = "友達",
                reading = "ともだち",
                romaji = "tomodachi",
                meaning = "Friend",
                partOfSpeech = "Noun",
                exampleJp = null,
                exampleReading = null,
                exampleRomaji = null,
                exampleEn = null,
                sortOrder = 0,
            ),
            status = ProgressStatus.LEARNING,
            srsStage = srsStage,
            nextReviewAt = now - 5_000L,
        )
    )

    private fun kanjiCard(id: String) = ReviewCard.Kanji(
        KanjiItemWithProgress(
            item = KanjiItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_kanji_u02",
                character = "日",
                meaning = "Day / Sun",
                onyomi = listOf("ニチ"),
                kunyomi = listOf("ひ"),
                strokeCount = 4,
                radicalHint = null,
                examples = emptyList(),
                sortOrder = 0,
            ),
            status = ProgressStatus.LEARNING,
            srsStage = 1,
            nextReviewAt = now - 3_000L,
        )
    )

    private fun grammarCard(id: String) = ReviewCard.Grammar(
        GrammarItemWithProgress(
            item = GrammarItem(
                id = id,
                level = JlptLevel.N5,
                unitId = "n5_grammar_u05",
                pattern = "〜てください",
                title = "Polite Request",
                shortMeaning = "Please do ~",
                formation = "Verb (て-form) + ください",
                explanation = "Makes a polite request.",
                examples = emptyList(),
                quizPrompts = emptyList(),
                sortOrder = 0,
            ),
            status = ProgressStatus.LEARNING,
            srsStage = 3,
            nextReviewAt = now - 1_000L,
        )
    )

    @Test
    fun `unified queue preserves and counts all 4 curriculum item types`() {
        val mixed = listOf(
            kanaCard("h_a", KanaScript.HIRAGANA),
            kanaCard("k_a", KanaScript.KATAKANA),
            vocabCard("n5_vocab_001"),
            kanjiCard("n5_kanji_011"),
            grammarCard("n5_grammar_025"),
        )

        val queue = ReviewQueueBuilder.buildDueQueue(mixed, random = Random(123))
        val counts = ReviewQueueBuilder.countByType(queue)

        assertEquals(5, queue.size)
        assertEquals(2, counts[StudyItemType.KANA])
        assertEquals(1, counts[StudyItemType.VOCAB])
        assertEquals(1, counts[StudyItemType.KANJI])
        assertEquals(1, counts[StudyItemType.GRAMMAR])
    }

    @Test
    fun `polymorphic ReviewCard exposes accurate metadata and updates SRS immutably`() {
        val kana = kanaCard("h_a")
        val vocab = vocabCard("n5_vocab_001")
        val kanji = kanjiCard("n5_kanji_011")
        val grammar = grammarCard("n5_grammar_025")

        assertEquals("HIRAGANA", kana.moduleLabel)
        assertFalse(kana.supportsFurigana)

        assertEquals("N5 VOCAB", vocab.moduleLabel)
        assertTrue(vocab.supportsFurigana)

        assertEquals("N5 KANJI", kanji.moduleLabel)
        assertTrue(kanji.supportsFurigana)

        assertEquals("N5 GRAMMAR", grammar.moduleLabel)
        assertTrue(grammar.supportsFurigana)

        val nextSrs = SrsCalculator.calculateNext(
            current = grammar.srsState,
            rating = SrsRating.AGAIN,
            nowEpochMillis = now,
        )
        val updatedGrammar = grammar.withUpdatedSrs(nextSrs)
        assertEquals(StudyItemType.GRAMMAR, updatedGrammar.itemType)
        assertEquals("n5_grammar_025", updatedGrammar.itemId)
        assertEquals(ProgressStatus.LEARNING, updatedGrammar.srsState.status)
        assertEquals(0, updatedGrammar.srsState.srsStage)
        assertEquals(1, updatedGrammar.srsState.wrongCount)
    }

    @Test
    fun `requeueAfterAgain inserts missed N5 card at offset across mixed curriculum cards`() {
        val missed = grammarCard("n5_grammar_025")
        val remaining = listOf(
            kanaCard("h_a"),
            vocabCard("n5_vocab_001"),
            kanjiCard("n5_kanji_011"),
            vocabCard("n5_vocab_002"),
        )

        val requeued = ReviewQueueBuilder.requeueAfterAgain(
            remainingQueue = remaining,
            missedCard = missed,
            offset = 3,
        )

        assertEquals(
            listOf("h_a", "n5_vocab_001", "n5_kanji_011", "n5_grammar_025", "n5_vocab_002"),
            requeued.map { it.itemId },
        )
    }
}
