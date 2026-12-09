package com.acs.oboeruapp.features.jlpt.kanji.domain.model

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import kotlinx.serialization.Serializable

@Serializable
data class KanjiExample(
    val word: String,
    val reading: String,
    val romaji: String,
    val meaning: String,
)

data class KanjiItem(
    val id: String,
    val level: JlptLevel,
    val unitId: String,
    val character: String,
    val meaning: String,
    val onyomi: List<String>,
    val kunyomi: List<String>,
    val strokeCount: Int,
    val radicalHint: String?,
    val examples: List<KanjiExample>,
    val sortOrder: Int,
) {
    /**
     * Concise primary reading shown on compact Kanji cards and Reading Quiz options.
     * Prefers the first Kun'yomi reading (with okurigana separator removed for readability)
     * and falls back to the first On'yomi reading when no N5 Kun'yomi exists.
     */
    val primaryReading: String
        get() = kunyomi.firstOrNull()
            ?: onyomi.firstOrNull()
            ?: ""

    val primarySpokenReading: String
        get() = primaryReading.replace(".", "")

    companion object {
        fun parseReadings(raw: String): List<String> = raw
            .split('・', ',', '、')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}

data class KanjiItemWithProgress(
    val item: KanjiItem,
    val status: ProgressStatus = ProgressStatus.NEW,
    val srsStage: Int = 0,
    val nextReviewAt: Long? = null,
    val lastReviewedAt: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
)
