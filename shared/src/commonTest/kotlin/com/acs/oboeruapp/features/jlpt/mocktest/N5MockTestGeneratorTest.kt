package com.acs.oboeruapp.features.jlpt.mocktest

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.mocktest.domain.N5MockTestGenerator
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSection
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkill
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class N5MockTestGeneratorTest {

    @Test
    fun allN5UnitIdsCoversAllCataloguedVocabKanjiAndGrammarUnits() {
        assertEquals(12, N5MockTestGenerator.allN5UnitIds(JlptModuleType.VOCABULARY).size)
        assertEquals(8, N5MockTestGenerator.allN5UnitIds(JlptModuleType.KANJI).size)
        assertEquals(8, N5MockTestGenerator.allN5UnitIds(JlptModuleType.GRAMMAR).size)
    }

    @Test
    fun generates24QuestionFullMockOrderedAcrossAllThreeSections() {
        val vocabUnits = listOf("n5_vocab_u01", "n5_vocab_u02", "n5_vocab_u03")
        val kanjiUnits = listOf("n5_kanji_u01", "n5_kanji_u02")
        val grammarUnits = listOf("n5_grammar_u01", "n5_grammar_u02")

        val vocabByUnit = vocabUnits.associateWith { unitId ->
            (1..5).map { idx -> sampleVocab(unitId, idx) }
        }
        val kanjiByUnit = kanjiUnits.associateWith { unitId ->
            (1..5).map { idx -> sampleKanji(unitId, idx) }
        }
        val grammarByUnit = grammarUnits.associateWith { unitId ->
            (1..5).map { idx -> sampleGrammar(unitId, idx) }
        }
        val readingPassages = listOf(
            samplePassage("n5_reading_001", "n5_reading_u01", questionCount = 2),
            samplePassage("n5_reading_004", "n5_reading_u01", questionCount = 3),
            samplePassage("n5_reading_007", "n5_reading_u02", questionCount = 3),
            samplePassage("n5_reading_010", "n5_reading_u03", questionCount = 3),
        )

        val exam = N5MockTestGenerator.generateExam(
            vocabByUnit = vocabByUnit,
            vocabUnitIds = vocabUnits,
            kanjiByUnit = kanjiByUnit,
            kanjiUnitIds = kanjiUnits,
            grammarByUnit = grammarByUnit,
            grammarUnitIds = grammarUnits,
            readingPassages = readingPassages,
            random = Random(42),
        )

        assertEquals(N5MockTestSpec.TARGET_TOTAL_QUESTIONS, exam.size)
        assertEquals(exam.size, exam.map { it.id }.toSet().size)

        // Section composition: 6 Vocab + 6 Kanji (Section 1), 6 Grammar (Section 2), 6 Reading (Section 3)
        assertEquals(6, exam.count { it.skill == MockTestSkill.VOCAB })
        assertEquals(6, exam.count { it.skill == MockTestSkill.KANJI })
        assertEquals(6, exam.count { it.skill == MockTestSkill.GRAMMAR })
        assertEquals(6, exam.count { it.skill == MockTestSkill.READING })

        // Sections must appear in strict ascending order (1 -> 2 -> 3)
        val sectionNumbers = exam.map { it.section.sectionNumber }
        assertEquals(sectionNumbers.sorted(), sectionNumbers)
        assertEquals(
            listOf(
                MockTestSection.LANGUAGE_KNOWLEDGE,
                MockTestSection.GRAMMAR,
                MockTestSection.READING,
            ),
            exam.map { it.section }.distinct(),
        )

        // Reading section should pick 2 distinct 3-question passages from distinct units
        val readingQs = exam.filterIsInstance<MockTestQuestion.Reading>()
        assertEquals(6, readingQs.size)
        val selectedPassageIds = readingQs.map { it.passage.id }.distinct()
        assertEquals(2, selectedPassageIds.size)
        assertEquals(2, readingQs.map { it.passage.unitId }.distinct().size)
        assertEquals(listOf(1, 2, 3), readingQs.take(3).map { it.questionNumberInPassage })
        assertEquals(listOf(1, 2, 3), readingQs.drop(3).map { it.questionNumberInPassage })
    }

    @Test
    fun readingSectionFallsBackGracefullyWhenOnlyPartialPassagesExist() {
        val partialPassages = listOf(
            samplePassage("p_short_1", "u1", questionCount = 2),
            samplePassage("p_empty", "u2", questionCount = 0),
        )

        val readingQs = N5MockTestGenerator.buildReadingSection(
            passages = partialPassages,
            passageCount = 2,
            questionsPerPassage = 3,
            random = Random(7),
        )

        assertEquals(2, readingQs.size)
        assertTrue(readingQs.all { it.passage.id == "p_short_1" })
        assertEquals(listOf(1, 2), readingQs.map { it.questionNumberInPassage })
        assertTrue(readingQs.all { it.totalQuestionsInPassage == 2 })
    }

    private fun sampleVocab(unitId: String, idx: Int): VocabItemWithProgress = VocabItemWithProgress(
        item = VocabItem(
            id = "${unitId}_v$idx",
            level = JlptLevel.N5,
            unitId = unitId,
            word = "単語_${unitId}_$idx",
            reading = "たんご_${unitId}_$idx",
            romaji = "tango_${unitId}_$idx",
            meaning = "Vocab Meaning $unitId #$idx",
            partOfSpeech = "noun",
            exampleJp = null,
            exampleReading = null,
            exampleRomaji = null,
            exampleEn = null,
            sortOrder = idx,
        ),
        status = ProgressStatus.NEW,
    )

    private fun sampleKanji(unitId: String, idx: Int): KanjiItemWithProgress = KanjiItemWithProgress(
        item = KanjiItem(
            id = "${unitId}_k$idx",
            level = JlptLevel.N5,
            unitId = unitId,
            character = "${unitId.last()}$idx",
            meaning = "Kanji Meaning $unitId #$idx",
            onyomi = listOf("オン_${unitId}_$idx"),
            kunyomi = listOf("くん_${unitId}_$idx"),
            strokeCount = idx + 1,
            radicalHint = null,
            examples = emptyList(),
            sortOrder = idx,
        ),
    )

    private fun sampleGrammar(unitId: String, idx: Int): GrammarItemWithProgress = GrammarItemWithProgress(
        item = GrammarItem(
            id = "${unitId}_g$idx",
            level = JlptLevel.N5,
            unitId = unitId,
            pattern = "〜文法_${unitId}_$idx",
            title = "Grammar $unitId #$idx",
            shortMeaning = "Grammar Meaning $unitId #$idx",
            formation = "N + pattern",
            explanation = "Explanation",
            examples = listOf(GrammarExample("例文", "れいぶん", "Reibun", "Example")),
            quizPrompts = listOf(
                GrammarQuizPrompt(
                    sentenceJp = "私___学生です ($unitId $idx)。",
                    sentenceReading = "わたし___がくせいです。",
                    sentenceRomaji = "Watashi ___ gakusei desu.",
                    sentenceEn = "I am a student.",
                    correctAnswer = "は",
                    distractors = listOf("を", "で", "へ"),
                ),
            ),
            sortOrder = idx,
        ),
    )

    private fun samplePassage(
        id: String,
        unitId: String,
        questionCount: Int,
    ): ReadingPassageWithProgress = ReadingPassageWithProgress(
        passage = ReadingPassage(
            id = id,
            level = JlptLevel.N5,
            unitId = unitId,
            title = "タイトル_$id",
            titleReading = "たいとる_$id",
            titleEn = "Title $id",
            category = "Memo",
            readingTimeSec = 60,
            paragraphs = listOf(
                ReadingParagraph("こんにちは。", "こんにちは。", "Konnichiwa.", "Hello."),
            ),
            keyVocabulary = emptyList(),
            questions = (1..questionCount).map { qIdx ->
                ReadingQuestion(
                    id = "${id}_q$qIdx",
                    promptJp = "質問$qIdx",
                    promptReading = "しつもん$qIdx",
                    promptEn = "Question $qIdx",
                    options = listOf(
                        ReadingQuestionOption("選択肢A", "せんたくしA", "Option A", "sentakushi A"),
                        ReadingQuestionOption("選択肢B", "せんたくしB", "Option B", "sentakushi B"),
                        ReadingQuestionOption("選択肢C", "せんたくしC", "Option C", "sentakushi C"),
                        ReadingQuestionOption("選択肢D", "せんたくしD", "Option D", "sentakushi D"),
                    ),
                    correctIndex = (qIdx - 1) % 4,
                    explanation = "Explanation $qIdx",
                    promptRomaji = "Shitsumon $qIdx",
                )
            },
            sortOrder = 1,
        ),
        status = ProgressStatus.NEW,
    )
}
