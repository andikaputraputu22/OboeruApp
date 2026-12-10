package com.acs.oboeruapp.features.jlpt.grammar.domain.model

import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import kotlinx.serialization.Serializable

@Serializable
data class GrammarExample(
    val jp: String,
    val reading: String,
    val romaji: String,
    val en: String,
)

@Serializable
data class GrammarQuizPrompt(
    val sentenceJp: String,
    val sentenceReading: String,
    val sentenceRomaji: String,
    val sentenceEn: String,
    val correctAnswer: String,
    val distractors: List<String>,
)

data class GrammarItem(
    val id: String,
    val level: JlptLevel,
    val unitId: String,
    val pattern: String,
    val title: String,
    val shortMeaning: String,
    val formation: String,
    val explanation: String,
    val examples: List<GrammarExample>,
    val quizPrompts: List<GrammarQuizPrompt>,
    val sortOrder: Int,
)

data class GrammarItemWithProgress(
    val item: GrammarItem,
    val status: ProgressStatus = ProgressStatus.NEW,
    val srsStage: Int = 0,
    val nextReviewAt: Long? = null,
    val lastReviewedAt: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
)
