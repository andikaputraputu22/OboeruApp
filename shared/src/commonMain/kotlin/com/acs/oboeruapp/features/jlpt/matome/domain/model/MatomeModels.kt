package com.acs.oboeruapp.features.jlpt.matome.domain.model

import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizQuestion
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizQuestion
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizQuestion
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType

data class MatomeCheckpointSpec(
    val id: String,
    val level: JlptLevel,
    val moduleType: JlptModuleType,
    val checkpointNumber: Int,
    val unitNumbers: IntRange,
    val unitIds: List<String>,
    val questionCount: Int,
    val passThresholdPercent: Int = DEFAULT_PASS_THRESHOLD_PERCENT,
) {
    val title: String
        get() = "Checkpoint $checkpointNumber · Units ${unitNumbers.first}–${unitNumbers.last}"

    val shortTitle: String
        get() = "Matome $checkpointNumber"

    val unitRangeLabel: String
        get() = localizedUnitRangeLabel(AppLanguage.DEFAULT)

    fun localizedUnitRangeLabel(language: AppLanguage): String =
        language.tr(
            "Units ${unitNumbers.first}–${unitNumbers.last}",
            "Unit ${unitNumbers.first}–${unitNumbers.last}",
        )

    val afterUnitNumber: Int
        get() = unitNumbers.last

    val subtitle: String
        get() = "$questionCount mixed questions · Pass ≥ $passThresholdPercent%"

    companion object {
        const val DEFAULT_PASS_THRESHOLD_PERCENT = 75
    }
}

data class MatomeResultRecord(
    val checkpointId: String,
    val level: JlptLevel,
    val moduleCode: String,
    val bestScore: Int,
    val totalQuestions: Int,
    val bestPercent: Int,
    val passed: Boolean,
    val attemptCount: Int,
    val lastAttemptedAt: Long,
)

data class MatomeCheckpointWithResult(
    val spec: MatomeCheckpointSpec,
    val result: MatomeResultRecord? = null,
    val isUnlocked: Boolean = true,
) {
    val isPassed: Boolean
        get() = result?.passed == true

    val bestPercent: Int?
        get() = result?.bestPercent
}

sealed interface MatomeQuestion {
    val id: String
    val studyItemType: StudyItemType
    val studyItemId: String
    val modeBadge: String

    fun localizedModeBadge(language: AppLanguage): String

    data class Vocab(
        val question: VocabQuizQuestion,
    ) : MatomeQuestion {
        override val id: String = "v_${question.target.item.id}_${question.direction.name}"
        override val studyItemType: StudyItemType = StudyItemType.VOCAB
        override val studyItemId: String = question.target.item.id
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.direction) {
            VocabQuizDirection.JP_TO_MEANING -> language.tr("VOCAB · JP → EN", "KOSAKATA · JP → ARTI")
            VocabQuizDirection.MEANING_TO_JP -> language.tr("VOCAB · EN → JP", "KOSAKATA · ARTI → JP")
            VocabQuizDirection.AUDIO_TO_MEANING -> language.tr("VOCAB · LISTEN", "KOSAKATA · DENGARKAN")
        }
    }

    data class Kanji(
        val question: KanjiQuizQuestion,
    ) : MatomeQuestion {
        override val id: String = "k_${question.target.item.id}_${question.direction.name}"
        override val studyItemType: StudyItemType = StudyItemType.KANJI
        override val studyItemId: String = question.target.item.id
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.direction) {
            KanjiQuizDirection.KANJI_TO_MEANING -> language.tr("KANJI · MEANING", "KANJI · ARTI")
            KanjiQuizDirection.KANJI_TO_READING -> language.tr("KANJI · READING", "KANJI · BACAAN")
        }
    }

    data class Grammar(
        val question: GrammarQuizQuestion,
    ) : MatomeQuestion {
        override val id: String = "g_${question.target.item.id}_${question.mode.name}"
        override val studyItemType: StudyItemType = StudyItemType.GRAMMAR
        override val studyItemId: String = question.target.item.id
        override val modeBadge: String = localizedModeBadge(AppLanguage.DEFAULT)

        override fun localizedModeBadge(language: AppLanguage): String = when (question.mode) {
            GrammarQuizMode.FILL_BLANK -> language.tr("GRAMMAR · FILL BLANK", "TATA BAHASA · ISI KOSONG")
            GrammarQuizMode.MEANING_TO_PATTERN -> language.tr("GRAMMAR · PATTERN", "TATA BAHASA · POLA")
        }
    }
}

data class MatomeMissedItem(
    val question: MatomeQuestion,
    val promptSummary: String,
    val chosenLabel: String,
    val correctLabel: String,
    val romajiHint: String? = null,
)

data class MatomeScoreSummary(
    val correctCount: Int,
    val wrongCount: Int,
    val totalQuestions: Int,
    val accuracyPercent: Int,
    val passed: Boolean,
    val passThresholdPercent: Int,
    val missedItems: List<MatomeMissedItem>,
    val isNewBest: Boolean = false,
)
