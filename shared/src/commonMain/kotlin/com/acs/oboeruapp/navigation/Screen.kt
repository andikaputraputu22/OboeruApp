package com.acs.oboeruapp.navigation

import kotlinx.serialization.Serializable

sealed class Screen {

    @Serializable
    data object Onboarding : Screen()

    @Serializable
    data object Landing : Screen()

    @Serializable
    data object Home : Screen()

    @Serializable
    data object MyJapanese : Screen()

    @Serializable
    data object Profile : Screen()

    @Serializable
    data class KanaChart(val script: String) : Screen()

    @Serializable
    data class KanaFlashcard(
        val script: String,
        val blockId: String? = null,
    ) : Screen()

    @Serializable
    data class KanaQuiz(
        val script: String,
        val blockId: String? = null,
    ) : Screen()

    @Serializable
    data class ReviewSession(
        val blockId: String? = null,
    ) : Screen()

    @Serializable
    data class JlptModuleUnits(
        val level: String,
        val moduleType: String,
        val lockToModule: Boolean = false,
    ) : Screen()

    @Serializable
    data class VocabUnitDetail(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class VocabFlashcard(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class VocabQuiz(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class KanjiUnitDetail(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class KanjiFlashcard(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class KanjiQuiz(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class GrammarUnitDetail(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class GrammarFlashcard(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class GrammarQuiz(
        val unitId: String,
    ) : Screen()

    @Serializable
    data class ReadingUnits(
        val level: String = "N5",
    ) : Screen()

    @Serializable
    data class ReadingPassage(
        val passageId: String,
    ) : Screen()

    @Serializable
    data class MatomeCheckpoint(
        val checkpointId: String,
    ) : Screen()

    @Serializable
    data object N5MockTest : Screen()
}
