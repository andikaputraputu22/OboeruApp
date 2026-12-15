package com.acs.oboeruapp.features.jlpt.matome.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import kotlinx.coroutines.flow.Flow

interface MatomeRepository {
    fun observeResultsByLevelAndModule(
        level: JlptLevel,
        moduleCode: String,
    ): Flow<Map<String, MatomeResultRecord>>

    fun observeResult(checkpointId: String): Flow<MatomeResultRecord?>

    suspend fun getResult(checkpointId: String): MatomeResultRecord?

    suspend fun recordAttempt(
        checkpointId: String,
        level: JlptLevel,
        moduleCode: String,
        score: Int,
        totalQuestions: Int,
        passThresholdPercent: Int,
    ): Pair<MatomeResultRecord, Boolean>
}
