package com.acs.oboeruapp.features.jlpt.vocab.domain.model

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel

data class VocabItem(
    val id: String,
    val level: JlptLevel,
    val unitId: String,
    val word: String,
    val reading: String,
    val romaji: String,
    val meaning: String,
    val partOfSpeech: String,
    val exampleJp: String?,
    val exampleReading: String?,
    val exampleRomaji: String? = null,
    val exampleEn: String?,
    val sortOrder: Int,
)

data class VocabItemWithProgress(
    val item: VocabItem,
    val status: ProgressStatus = ProgressStatus.NEW,
    val srsStage: Int = 0,
    val nextReviewAt: Long? = null,
    val lastReviewedAt: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
)
