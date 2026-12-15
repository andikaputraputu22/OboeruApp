package com.acs.oboeruapp.features.jlpt.mocktest.domain

import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizGenerator
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizGenerator
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReport
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReviewItem
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkill
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkillScore
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizGenerator

object N5MockTestScorer {

    fun readingOptionId(questionId: String, optionIndex: Int): String =
        "${questionId}_opt_$optionIndex"

    fun formatDuration(seconds: Int): String {
        val safeSec = seconds.coerceAtLeast(0)
        val mins = safeSec / 60
        val secs = safeSec % 60
        val minStr = mins.toString().padStart(2, '0')
        val secStr = secs.toString().padStart(2, '0')
        return "$minStr:$secStr"
    }

    fun evaluateExam(
        questions: List<MockTestQuestion>,
        answers: Map<String, String>,
        elapsedSec: Int,
        timedOut: Boolean,
        passThresholdPercent: Int = N5MockTestSpec.PASS_THRESHOLD_PERCENT,
    ): MockTestReport {
        val reviewItems = questions.mapIndexed { index, question ->
            evaluateQuestion(
                questionNumber = index + 1,
                question = question,
                selectedOptionId = answers[question.id],
            )
        }

        val totalCorrect = reviewItems.count { it.isCorrect }
        val totalQuestions = reviewItems.size
        val answeredCount = reviewItems.count { it.chosenOptionId != null }
        val overallPercent = MatomeCheckpointCatalog.calculatePercent(totalCorrect, totalQuestions)
        val passed = totalQuestions > 0 && overallPercent >= passThresholdPercent

        val skillScores = MockTestSkill.entries.map { skill ->
            val itemsForSkill = reviewItems.filter { it.question.skill == skill }
            val skillCorrect = itemsForSkill.count { it.isCorrect }
            val skillTotal = itemsForSkill.size
            MockTestSkillScore(
                skill = skill,
                correctCount = skillCorrect,
                totalCount = skillTotal,
                percent = MatomeCheckpointCatalog.calculatePercent(skillCorrect, skillTotal),
            )
        }

        return MockTestReport(
            totalCorrect = totalCorrect,
            totalQuestions = totalQuestions,
            answeredCount = answeredCount,
            overallPercent = overallPercent,
            passed = passed,
            passThresholdPercent = passThresholdPercent,
            skillScores = skillScores,
            reviewItems = reviewItems,
            elapsedSec = elapsedSec.coerceAtLeast(0),
            timedOut = timedOut,
            isNewBest = false,
        )
    }

    private fun evaluateQuestion(
        questionNumber: Int,
        question: MockTestQuestion,
        selectedOptionId: String?,
    ): MockTestReviewItem = when (question) {
        is MockTestQuestion.Vocab -> {
            val q = question.question
            val item = q.target.item
            val selectedOpt = selectedOptionId?.let { id ->
                q.options.firstOrNull { it.itemId == id }
            }
            val correctLabel = VocabQuizGenerator.correctLabelFor(q.target, q.direction)
            val prompt = when (q.direction) {
                VocabQuizDirection.JP_TO_MEANING -> item.word
                VocabQuizDirection.MEANING_TO_JP -> item.meaning
                VocabQuizDirection.AUDIO_TO_MEANING -> "${item.word} (Audio)"
            }
            val promptRomaji = when (q.direction) {
                VocabQuizDirection.JP_TO_MEANING,
                VocabQuizDirection.AUDIO_TO_MEANING -> item.romaji.takeIf { it.isNotBlank() }
                VocabQuizDirection.MEANING_TO_JP -> null
            }
            val chosenRomaji = when (q.direction) {
                VocabQuizDirection.MEANING_TO_JP -> when {
                    selectedOpt == null -> null
                    selectedOpt.isCorrect -> item.romaji.takeIf { it.isNotBlank() }
                    else -> selectedOpt.reading?.let { KanaRomajiConverter.toRomaji(it) }
                        ?.takeIf { it.isNotBlank() }
                }
                else -> null
            }
            val correctRomaji = when (q.direction) {
                VocabQuizDirection.MEANING_TO_JP -> item.romaji.takeIf { it.isNotBlank() }
                else -> null
            }
            val explanation = listOfNotNull(
                item.exampleJp?.takeIf { it.isNotBlank() },
                item.exampleRomaji?.takeIf { it.isNotBlank() },
                item.exampleEn?.takeIf { it.isNotBlank() },
            ).takeIf { it.isNotEmpty() }?.joinToString("\n")

            MockTestReviewItem(
                questionNumber = questionNumber,
                question = question,
                promptSummary = prompt,
                chosenOptionId = selectedOpt?.itemId,
                chosenLabel = selectedOpt?.primaryLabel,
                correctLabel = correctLabel,
                isCorrect = selectedOpt?.isCorrect == true,
                romajiHint = promptRomaji,
                explanation = explanation,
                chosenRomaji = chosenRomaji,
                correctRomaji = correctRomaji,
            )
        }

        is MockTestQuestion.Kanji -> {
            val q = question.question
            val item = q.target.item
            val selectedOpt = selectedOptionId?.let { id ->
                q.options.firstOrNull { it.itemId == id }
            }
            val correctLabel = KanjiQuizGenerator.correctLabelFor(q.target, q.direction)
            val prompt = when (q.direction) {
                KanjiQuizDirection.KANJI_TO_MEANING -> "${item.character} · Meaning"
                KanjiQuizDirection.KANJI_TO_READING -> "${item.character} · Reading"
            }
            val primaryRomaji = KanaRomajiConverter.toRomaji(item.primaryReading)
            val promptRomaji = if (primaryRomaji.isNotBlank()) {
                "${item.primaryReading} ($primaryRomaji)"
            } else {
                item.primaryReading.takeIf { it.isNotBlank() }
            }
            val chosenRomaji = when (q.direction) {
                KanjiQuizDirection.KANJI_TO_READING -> selectedOpt?.secondaryLabel
                    ?.takeIf { it.isNotBlank() }
                    ?: selectedOpt?.primaryLabel?.let { KanaRomajiConverter.toRomaji(it) }
                        ?.takeIf { it.isNotBlank() }
                KanjiQuizDirection.KANJI_TO_MEANING -> null
            }
            val correctRomaji = when (q.direction) {
                KanjiQuizDirection.KANJI_TO_READING -> primaryRomaji.takeIf { it.isNotBlank() }
                KanjiQuizDirection.KANJI_TO_MEANING -> null
            }
            val explanation = item.examples.firstOrNull()?.let { ex ->
                val exRomaji = ex.romaji.ifBlank { KanaRomajiConverter.toRomaji(ex.reading) }
                val readingWithRomaji = if (exRomaji.isNotBlank()) {
                    "${ex.reading} · $exRomaji"
                } else {
                    ex.reading
                }
                "${ex.word} ($readingWithRomaji) — ${ex.meaning}"
            }

            MockTestReviewItem(
                questionNumber = questionNumber,
                question = question,
                promptSummary = prompt,
                chosenOptionId = selectedOpt?.itemId,
                chosenLabel = selectedOpt?.primaryLabel,
                correctLabel = correctLabel,
                isCorrect = selectedOpt?.isCorrect == true,
                romajiHint = promptRomaji,
                explanation = explanation,
                chosenRomaji = chosenRomaji,
                correctRomaji = correctRomaji,
            )
        }

        is MockTestQuestion.Grammar -> {
            val q = question.question
            val item = q.target.item
            val selectedOpt = selectedOptionId?.let { id ->
                q.options.firstOrNull { it.optionId == id }
            }
            val correctLabel = GrammarQuizGenerator.correctLabelFor(q)
            val prompt = when (q.mode) {
                GrammarQuizMode.FILL_BLANK -> q.clozePrompt?.sentenceJp ?: item.title
                GrammarQuizMode.MEANING_TO_PATTERN -> item.shortMeaning
            }
            val romaji = when (q.mode) {
                GrammarQuizMode.FILL_BLANK -> q.clozePrompt?.let { GrammarQuizGenerator.filledSentenceRomaji(it) }
                GrammarQuizMode.MEANING_TO_PATTERN -> item.examples.firstOrNull()?.let { ex ->
                    listOfNotNull(
                        ex.jp.takeIf { it.isNotBlank() },
                        ex.romaji.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                }
            }
            val chosenRomaji = selectedOpt?.label
                ?.let { GrammarQuizGenerator.optionRomajiFor(it) }
                ?.takeIf { it.isNotBlank() }
            val correctRomaji = when (q.mode) {
                GrammarQuizMode.FILL_BLANK -> q.clozePrompt
                    ?.let { GrammarQuizGenerator.answerRomajiFor(it) }
                    ?.takeIf { it.isNotBlank() }
                GrammarQuizMode.MEANING_TO_PATTERN -> GrammarQuizGenerator
                    .optionRomajiFor(correctLabel)
                    .takeIf { it.isNotBlank() }
            }
            val patternRomaji = GrammarQuizGenerator.optionRomajiFor(item.pattern)
            val patternWithRomaji = if (patternRomaji.isNotBlank()) {
                "${item.pattern} ($patternRomaji)"
            } else {
                item.pattern
            }
            val explanation = "$patternWithRomaji · ${item.shortMeaning}"

            MockTestReviewItem(
                questionNumber = questionNumber,
                question = question,
                promptSummary = prompt,
                chosenOptionId = selectedOpt?.optionId,
                chosenLabel = selectedOpt?.label,
                correctLabel = correctLabel,
                isCorrect = selectedOpt?.isCorrect == true,
                romajiHint = romaji?.takeIf { it.isNotBlank() },
                explanation = explanation,
                chosenRomaji = chosenRomaji,
                correctRomaji = correctRomaji,
            )
        }

        is MockTestQuestion.Reading -> {
            val rq = question.question
            val options = rq.options
            val indexedOptions = options.mapIndexed { idx, opt ->
                readingOptionId(question.id, idx) to Pair(idx, opt)
            }.toMap()

            val selectedEntry = selectedOptionId?.let { indexedOptions[it] }
            val correctOption = options.getOrNull(rq.correctIndex)
            val isCorrect = selectedEntry != null && selectedEntry.first == rq.correctIndex

            MockTestReviewItem(
                questionNumber = questionNumber,
                question = question,
                promptSummary = "${question.passage.title}: ${rq.promptJp}",
                chosenOptionId = selectedEntry?.let { selectedOptionId },
                chosenLabel = selectedEntry?.second?.jp,
                correctLabel = correctOption?.jp.orEmpty(),
                isCorrect = isCorrect,
                romajiHint = rq.resolvedPromptRomaji.takeIf { it.isNotBlank() },
                explanation = rq.explanation.takeIf { it.isNotBlank() },
                chosenRomaji = selectedEntry?.second?.resolvedRomaji?.takeIf { it.isNotBlank() },
                correctRomaji = correctOption?.resolvedRomaji?.takeIf { it.isNotBlank() },
            )
        }
    }
}
