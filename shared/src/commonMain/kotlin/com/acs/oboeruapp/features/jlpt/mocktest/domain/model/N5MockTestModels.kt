package com.acs.oboeruapp.features.jlpt.mocktest.domain.model

import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizQuestion
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizQuestion

object N5MockTestSpec {
    const val CHECKPOINT_ID = "n5_matome_full_mock"
    const val MODULE_CODE = "FULL_MOCK"
    const val PASS_THRESHOLD_PERCENT = 70
    const val TIMED_DURATION_SEC = 15 * 60
    const val LOW_TIME_WARNING_SEC = 2 * 60

    const val VOCAB_QUESTION_COUNT = 6
    const val KANJI_QUESTION_COUNT = 6
    const val GRAMMAR_QUESTION_COUNT = 6
    const val READING_PASSAGE_COUNT = 2
    const val READING_QUESTIONS_PER_PASSAGE = 3
    const val TARGET_TOTAL_QUESTIONS =
        VOCAB_QUESTION_COUNT + KANJI_QUESTION_COUNT + GRAMMAR_QUESTION_COUNT +
            (READING_PASSAGE_COUNT * READING_QUESTIONS_PER_PASSAGE)

    const val DAILY_LOG_BLOCK_ID = "activity_n5_full_mock"
    val LEVEL = JlptLevel.N5
}

enum class MockTestMode(val label: String) {
    TIMED("Timed · 15 min"),
    UNTIMED("Untimed"),
}

enum class MockTestSection(
    val sectionNumber: Int,
    val title: String,
    val jpTitle: String,
    val subtitle: String,
) {
    LANGUAGE_KNOWLEDGE(
        sectionNumber = 1,
        title = "Language Knowledge",
        jpTitle = "文字・語彙",
        subtitle = "Vocabulary & Kanji recognition",
    ),
    GRAMMAR(
        sectionNumber = 2,
        title = "Grammar",
        jpTitle = "文法",
        subtitle = "Cloze sentences & grammar patterns",
    ),
    READING(
        sectionNumber = 3,
        title = "Reading Comprehension",
        jpTitle = "読解",
        subtitle = "Short N5 passages & questions",
    );

    val sectionLabel: String
        get() = "SECTION $sectionNumber OF ${entries.size}"
}

enum class MockTestSkill(
    val label: String,
    val jpLabel: String,
) {
    VOCAB("Vocabulary", "語彙"),
    KANJI("Kanji", "漢字"),
    GRAMMAR("Grammar", "文法"),
    READING("Reading", "読解"),
}

sealed interface MockTestQuestion {
    val id: String
    val section: MockTestSection
    val skill: MockTestSkill
    val modeBadge: String

    fun localizedModeBadge(language: AppLanguage): String

    data class Vocab(
        val question: VocabQuizQuestion,
    ) : MockTestQuestion {
        override val id: String = "mock_v_${question.target.item.id}_${question.direction.name}"
        override val section: MockTestSection = MockTestSection.LANGUAGE_KNOWLEDGE
        override val skill: MockTestSkill = MockTestSkill.VOCAB
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.direction) {
            VocabQuizDirection.JP_TO_MEANING -> language.tr("VOCAB · JP → EN", "KOSAKATA · JP → ARTI")
            VocabQuizDirection.MEANING_TO_JP -> language.tr("VOCAB · EN → JP", "KOSAKATA · ARTI → JP")
            VocabQuizDirection.AUDIO_TO_MEANING -> language.tr("VOCAB · LISTEN", "KOSAKATA · DENGARKAN")
        }
    }

    data class Kanji(
        val question: KanjiQuizQuestion,
    ) : MockTestQuestion {
        override val id: String = "mock_k_${question.target.item.id}_${question.direction.name}"
        override val section: MockTestSection = MockTestSection.LANGUAGE_KNOWLEDGE
        override val skill: MockTestSkill = MockTestSkill.KANJI
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.direction) {
            KanjiQuizDirection.KANJI_TO_MEANING -> language.tr("KANJI · MEANING", "KANJI · ARTI")
            KanjiQuizDirection.KANJI_TO_READING -> language.tr("KANJI · READING", "KANJI · BACAAN")
        }
    }

    data class Grammar(
        val question: GrammarQuizQuestion,
    ) : MockTestQuestion {
        override val id: String = "mock_g_${question.target.item.id}_${question.mode.name}"
        override val section: MockTestSection = MockTestSection.GRAMMAR
        override val skill: MockTestSkill = MockTestSkill.GRAMMAR
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.mode) {
            GrammarQuizMode.FILL_BLANK -> language.tr("GRAMMAR · FILL BLANK", "TATA BAHASA · ISI KOSONG")
            GrammarQuizMode.MEANING_TO_PATTERN -> language.tr("GRAMMAR · PATTERN", "TATA BAHASA · POLA")
        }
    }

    data class Reading(
        val passage: ReadingPassage,
        val question: ReadingQuestion,
        val passageIndex: Int,
        val questionNumberInPassage: Int,
        val totalQuestionsInPassage: Int,
    ) : MockTestQuestion {
        override val id: String = "mock_r_${passage.id}_${question.id}"
        override val section: MockTestSection = MockTestSection.READING
        override val skill: MockTestSkill = MockTestSkill.READING
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = language.tr(
            "READING · PASSAGE $passageIndex ($questionNumberInPassage/$totalQuestionsInPassage)",
            "MEMBACA · BACAAN $passageIndex ($questionNumberInPassage/$totalQuestionsInPassage)",
        )
    }
}

data class MockTestSkillScore(
    val skill: MockTestSkill,
    val correctCount: Int,
    val totalCount: Int,
    val percent: Int,
) {
    val progressFraction: Float
        get() = if (totalCount <= 0) 0f else (correctCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

data class MockTestReviewItem(
    val questionNumber: Int,
    val question: MockTestQuestion,
    val promptSummary: String,
    val chosenOptionId: String?,
    val chosenLabel: String?,
    val correctLabel: String,
    val isCorrect: Boolean,
    val romajiHint: String? = null,
    val explanation: String? = null,
    val chosenRomaji: String? = null,
    val correctRomaji: String? = null,
)

data class MockTestReport(
    val totalCorrect: Int,
    val totalQuestions: Int,
    val answeredCount: Int,
    val overallPercent: Int,
    val passed: Boolean,
    val passThresholdPercent: Int,
    val skillScores: List<MockTestSkillScore>,
    val reviewItems: List<MockTestReviewItem>,
    val elapsedSec: Int,
    val timedOut: Boolean,
    val isNewBest: Boolean = false,
) {
    val missedCount: Int
        get() = (totalQuestions - totalCorrect).coerceAtLeast(0)
}
