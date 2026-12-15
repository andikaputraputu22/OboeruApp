package com.acs.oboeruapp.features.jlpt.matome.domain

import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointSpec
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import kotlin.math.roundToInt

object MatomeCheckpointCatalog {

    val n5Checkpoints: List<MatomeCheckpointSpec> = listOf(
        // Vocabulary: 3 checkpoints (Units 1–4, 5–8, 9–12)
        MatomeCheckpointSpec(
            id = "n5_matome_vocab_cp1",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.VOCABULARY,
            checkpointNumber = 1,
            unitNumbers = 1..4,
            unitIds = listOf("n5_vocab_u01", "n5_vocab_u02", "n5_vocab_u03", "n5_vocab_u04"),
            questionCount = 15,
        ),
        MatomeCheckpointSpec(
            id = "n5_matome_vocab_cp2",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.VOCABULARY,
            checkpointNumber = 2,
            unitNumbers = 5..8,
            unitIds = listOf("n5_vocab_u05", "n5_vocab_u06", "n5_vocab_u07", "n5_vocab_u08"),
            questionCount = 15,
        ),
        MatomeCheckpointSpec(
            id = "n5_matome_vocab_cp3",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.VOCABULARY,
            checkpointNumber = 3,
            unitNumbers = 9..12,
            unitIds = listOf("n5_vocab_u09", "n5_vocab_u10", "n5_vocab_u11", "n5_vocab_u12"),
            questionCount = 15,
        ),

        // Kanji: 2 checkpoints (Units 1–4, 5–8)
        MatomeCheckpointSpec(
            id = "n5_matome_kanji_cp1",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.KANJI,
            checkpointNumber = 1,
            unitNumbers = 1..4,
            unitIds = listOf("n5_kanji_u01", "n5_kanji_u02", "n5_kanji_u03", "n5_kanji_u04"),
            questionCount = 12,
        ),
        MatomeCheckpointSpec(
            id = "n5_matome_kanji_cp2",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.KANJI,
            checkpointNumber = 2,
            unitNumbers = 5..8,
            unitIds = listOf("n5_kanji_u05", "n5_kanji_u06", "n5_kanji_u07", "n5_kanji_u08"),
            questionCount = 12,
        ),

        // Grammar: 2 checkpoints (Units 1–4, 5–8)
        MatomeCheckpointSpec(
            id = "n5_matome_grammar_cp1",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.GRAMMAR,
            checkpointNumber = 1,
            unitNumbers = 1..4,
            unitIds = listOf("n5_grammar_u01", "n5_grammar_u02", "n5_grammar_u03", "n5_grammar_u04"),
            questionCount = 12,
        ),
        MatomeCheckpointSpec(
            id = "n5_matome_grammar_cp2",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.GRAMMAR,
            checkpointNumber = 2,
            unitNumbers = 5..8,
            unitIds = listOf("n5_grammar_u05", "n5_grammar_u06", "n5_grammar_u07", "n5_grammar_u08"),
            questionCount = 12,
        ),
    )

    fun checkpointsFor(
        level: JlptLevel,
        moduleType: JlptModuleType,
    ): List<MatomeCheckpointSpec> = when (level) {
        JlptLevel.N5 -> n5Checkpoints.filter { it.moduleType == moduleType }
        else -> emptyList()
    }

    fun findById(checkpointId: String): MatomeCheckpointSpec? =
        n5Checkpoints.firstOrNull { it.id == checkpointId }

    fun calculatePercent(score: Int, totalQuestions: Int): Int {
        if (totalQuestions <= 0) return 0
        val clamped = score.coerceIn(0, totalQuestions)
        return ((clamped * 100.0) / totalQuestions.toDouble()).roundToInt()
    }

    fun mergeAttemptResult(
        existing: MatomeResultRecord?,
        checkpointId: String,
        level: JlptLevel,
        moduleCode: String,
        score: Int,
        totalQuestions: Int,
        passThresholdPercent: Int,
        nowEpochMillis: Long,
    ): Pair<MatomeResultRecord, Boolean> {
        val safeTotal = totalQuestions.coerceAtLeast(0)
        val safeScore = score.coerceIn(0, safeTotal)
        val attemptPercent = calculatePercent(safeScore, safeTotal)
        val attemptPassed = safeTotal > 0 && attemptPercent >= passThresholdPercent

        val isNewBest = existing == null ||
            attemptPercent > existing.bestPercent ||
            (attemptPercent == existing.bestPercent && safeScore > existing.bestScore)

        val merged = MatomeResultRecord(
            checkpointId = checkpointId,
            level = level,
            moduleCode = moduleCode,
            bestScore = if (isNewBest) safeScore else existing?.bestScore ?: safeScore,
            totalQuestions = if (isNewBest) safeTotal else existing?.totalQuestions ?: safeTotal,
            bestPercent = if (isNewBest) attemptPercent else existing?.bestPercent ?: attemptPercent,
            passed = (existing?.passed == true) || attemptPassed,
            attemptCount = (existing?.attemptCount ?: 0) + 1,
            lastAttemptedAt = nowEpochMillis,
        )

        return merged to isNewBest
    }
}
