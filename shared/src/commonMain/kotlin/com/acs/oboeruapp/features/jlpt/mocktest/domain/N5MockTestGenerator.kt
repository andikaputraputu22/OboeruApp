package com.acs.oboeruapp.features.jlpt.mocktest.domain

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointGenerator
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlin.random.Random

object N5MockTestGenerator {

    fun allN5UnitIds(moduleType: JlptModuleType): List<String> =
        MatomeCheckpointCatalog
            .checkpointsFor(level = JlptLevel.N5, moduleType = moduleType)
            .flatMap { it.unitIds }
            .distinct()

    fun generateExam(
        vocabByUnit: Map<String, List<VocabItemWithProgress>>,
        vocabUnitIds: List<String> = allN5UnitIds(JlptModuleType.VOCABULARY),
        kanjiByUnit: Map<String, List<KanjiItemWithProgress>>,
        kanjiUnitIds: List<String> = allN5UnitIds(JlptModuleType.KANJI),
        grammarByUnit: Map<String, List<GrammarItemWithProgress>>,
        grammarUnitIds: List<String> = allN5UnitIds(JlptModuleType.GRAMMAR),
        readingPassages: List<ReadingPassageWithProgress>,
        vocabCount: Int = N5MockTestSpec.VOCAB_QUESTION_COUNT,
        kanjiCount: Int = N5MockTestSpec.KANJI_QUESTION_COUNT,
        grammarCount: Int = N5MockTestSpec.GRAMMAR_QUESTION_COUNT,
        readingPassageCount: Int = N5MockTestSpec.READING_PASSAGE_COUNT,
        readingQuestionsPerPassage: Int = N5MockTestSpec.READING_QUESTIONS_PER_PASSAGE,
        random: Random = Random.Default,
    ): List<MockTestQuestion> {
        val vocabQuestions = MatomeCheckpointGenerator
            .generateVocabCheckpoint(
                itemsByUnit = vocabByUnit,
                unitIds = vocabUnitIds,
                questionCount = vocabCount,
                random = random,
            )
            .map { MockTestQuestion.Vocab(it.question) }

        val kanjiQuestions = MatomeCheckpointGenerator
            .generateKanjiCheckpoint(
                itemsByUnit = kanjiByUnit,
                unitIds = kanjiUnitIds,
                questionCount = kanjiCount,
                random = random,
            )
            .map { MockTestQuestion.Kanji(it.question) }

        val grammarQuestions = MatomeCheckpointGenerator
            .generateGrammarCheckpoint(
                itemsByUnit = grammarByUnit,
                unitIds = grammarUnitIds,
                questionCount = grammarCount,
                random = random,
            )
            .map { MockTestQuestion.Grammar(it.question) }

        val readingQuestions = buildReadingSection(
            passages = readingPassages,
            passageCount = readingPassageCount,
            questionsPerPassage = readingQuestionsPerPassage,
            random = random,
        )

        return (vocabQuestions + kanjiQuestions + grammarQuestions + readingQuestions)
            .distinctBy { it.id }
    }

    internal fun buildReadingSection(
        passages: List<ReadingPassageWithProgress>,
        passageCount: Int = N5MockTestSpec.READING_PASSAGE_COUNT,
        questionsPerPassage: Int = N5MockTestSpec.READING_QUESTIONS_PER_PASSAGE,
        random: Random = Random.Default,
    ): List<MockTestQuestion.Reading> {
        if (passages.isEmpty() || passageCount <= 0 || questionsPerPassage <= 0) return emptyList()

        val eligible = passages.mapNotNull { entry ->
            val validQuestions = entry.passage.questions.filter { q ->
                q.options.isNotEmpty() && q.correctIndex in q.options.indices
            }
            if (validQuestions.isEmpty()) null else entry to validQuestions
        }
        if (eligible.isEmpty()) return emptyList()

        // Prefer passages with full question quota (>= questionsPerPassage) so exam hits target size cleanly
        val fullQuota = eligible.filter { (_, qs) -> qs.size >= questionsPerPassage }
        val partialQuota = eligible.filter { (_, qs) -> qs.size < questionsPerPassage }

        val orderedCandidates = prioritizePassages(fullQuota, random) + prioritizePassages(partialQuota, random)

        // Pick distinct units first when possible for topical variety across the mock exam
        val selected = mutableListOf<Pair<ReadingPassageWithProgress, List<ReadingQuestion>>>()
        val usedPassageIds = mutableSetOf<String>()
        val usedUnitIds = mutableSetOf<String>()

        for (candidate in orderedCandidates) {
            if (selected.size >= passageCount) break
            val passage = candidate.first.passage
            if (passage.id in usedPassageIds) continue
            if (passage.unitId in usedUnitIds) continue
            usedPassageIds.add(passage.id)
            usedUnitIds.add(passage.unitId)
            selected.add(candidate)
        }

        if (selected.size < passageCount) {
            for (candidate in orderedCandidates) {
                if (selected.size >= passageCount) break
                val passage = candidate.first.passage
                if (usedPassageIds.add(passage.id)) {
                    selected.add(candidate)
                }
            }
        }

        val result = mutableListOf<MockTestQuestion.Reading>()
        selected.forEachIndexed { pIdx, (entry, validQuestions) ->
            val chosenQuestions = validQuestions.take(questionsPerPassage)
            chosenQuestions.forEachIndexed { qIdx, question ->
                result.add(
                    MockTestQuestion.Reading(
                        passage = entry.passage,
                        question = question,
                        passageIndex = pIdx + 1,
                        questionNumberInPassage = qIdx + 1,
                        totalQuestionsInPassage = chosenQuestions.size,
                    )
                )
            }
        }
        return result
    }

    private fun <T> prioritizePassages(
        entries: List<Pair<ReadingPassageWithProgress, T>>,
        random: Random,
    ): List<Pair<ReadingPassageWithProgress, T>> {
        val unreadOrLearning = entries
            .filter { (entry, _) -> entry.status != ProgressStatus.MASTERED }
            .shuffled(random)
        val completed = entries
            .filter { (entry, _) -> entry.status == ProgressStatus.MASTERED }
            .shuffled(random)
        return unreadOrLearning + completed
    }
}
