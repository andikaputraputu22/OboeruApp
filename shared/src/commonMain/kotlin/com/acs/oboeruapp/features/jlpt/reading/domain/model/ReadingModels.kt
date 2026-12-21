package com.acs.oboeruapp.features.jlpt.reading.domain.model

import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import kotlinx.serialization.Serializable

@Serializable
data class ReadingParagraph(
    val jp: String,
    val reading: String,
    val romaji: String,
    val en: String,
)

@Serializable
data class ReadingKeyWord(
    val word: String,
    val reading: String,
    val romaji: String,
    val meaning: String,
)

@Serializable
data class ReadingQuestionOption(
    val jp: String,
    val reading: String,
    val en: String,
    val romaji: String = "",
) {
    val resolvedRomaji: String
        get() = romaji.ifBlank { KanaRomajiConverter.toRomaji(reading) }
}

@Serializable
data class ReadingQuestion(
    val id: String,
    val promptJp: String,
    val promptReading: String,
    val promptEn: String,
    val options: List<ReadingQuestionOption>,
    val correctIndex: Int,
    val explanation: String,
    val promptRomaji: String = "",
) {
    val resolvedPromptRomaji: String
        get() = promptRomaji.ifBlank { KanaRomajiConverter.toRomaji(promptReading) }
}

data class ReadingPassage(
    val id: String,
    val level: JlptLevel,
    val unitId: String,
    val title: String,
    val titleReading: String,
    val titleEn: String,
    val category: String,
    val readingTimeSec: Int,
    val paragraphs: List<ReadingParagraph>,
    val keyVocabulary: List<ReadingKeyWord>,
    val questions: List<ReadingQuestion>,
    val sortOrder: Int,
) {
    val estimatedMinutes: Int
        get() = ((readingTimeSec + 59) / 60).coerceAtLeast(1)

    val readingTimeLabel: String
        get() = localizedReadingTimeLabel(AppLanguage.DEFAULT)

    val questionCountLabel: String
        get() = localizedQuestionCountLabel(AppLanguage.DEFAULT)

    fun localizedReadingTimeLabel(language: AppLanguage): String =
        language.tr("~$estimatedMinutes min", "~$estimatedMinutes mnt")

    fun localizedQuestionCountLabel(language: AppLanguage): String =
        if (questions.size == 1) {
            language.tr("1 question", "1 soal")
        } else {
            language.tr("${questions.size} questions", "${questions.size} soal")
        }
}

data class ReadingPassageWithProgress(
    val passage: ReadingPassage,
    val status: ProgressStatus = ProgressStatus.NEW,
    val lastReviewedAt: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
) {
    val isCompleted: Boolean
        get() = status == ProgressStatus.MASTERED
}

data class ReadingUnitSection(
    val unitWithProgress: CurriculumUnitWithProgress,
    val passages: List<ReadingPassageWithProgress>,
)
