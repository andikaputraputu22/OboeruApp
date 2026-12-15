package com.acs.oboeruapp.features.jlpt.matome.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.Matome_result
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MatomeRepositoryImpl(
    private val database: OboeruDatabase,
    private val timeProvider: TimeProvider,
) : MatomeRepository {

    override fun observeResultsByLevelAndModule(
        level: JlptLevel,
        moduleCode: String,
    ): Flow<Map<String, MatomeResultRecord>> =
        database.matomeResultQueries
            .selectByLevelAndModule(
                jlptLevel = level.code,
                moduleType = moduleCode,
            )
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.associate { row ->
                    val domain = row.toDomain()
                    domain.checkpointId to domain
                }
            }

    override fun observeResult(checkpointId: String): Flow<MatomeResultRecord?> =
        database.matomeResultQueries
            .selectByCheckpointId(checkpointId = checkpointId)
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it?.toDomain() }

    override suspend fun getResult(checkpointId: String): MatomeResultRecord? =
        withContext(Dispatchers.IO) {
            database.matomeResultQueries
                .selectByCheckpointId(checkpointId = checkpointId)
                .executeAsOneOrNull()
                ?.toDomain()
        }

    override suspend fun recordAttempt(
        checkpointId: String,
        level: JlptLevel,
        moduleCode: String,
        score: Int,
        totalQuestions: Int,
        passThresholdPercent: Int,
    ): Pair<MatomeResultRecord, Boolean> = withContext(Dispatchers.IO) {
        val now = timeProvider.nowEpochMillis()
        database.transactionWithResult {
            val existing = database.matomeResultQueries
                .selectByCheckpointId(checkpointId = checkpointId)
                .executeAsOneOrNull()
                ?.toDomain()

            val (merged, isNewBest) = MatomeCheckpointCatalog.mergeAttemptResult(
                existing = existing,
                checkpointId = checkpointId,
                level = level,
                moduleCode = moduleCode,
                score = score,
                totalQuestions = totalQuestions,
                passThresholdPercent = passThresholdPercent,
                nowEpochMillis = now,
            )

            database.matomeResultQueries.upsert(
                checkpointId = merged.checkpointId,
                jlptLevel = merged.level.code,
                moduleType = merged.moduleCode,
                bestScore = merged.bestScore.toLong(),
                totalQuestions = merged.totalQuestions.toLong(),
                bestPercent = merged.bestPercent.toLong(),
                passed = if (merged.passed) 1L else 0L,
                attemptCount = merged.attemptCount.toLong(),
                lastAttemptedAt = merged.lastAttemptedAt,
            )

            merged to isNewBest
        }
    }
}

private fun Matome_result.toDomain(): MatomeResultRecord = MatomeResultRecord(
    checkpointId = checkpoint_id,
    level = JlptLevel.fromString(jlpt_level),
    moduleCode = module_type,
    bestScore = best_score.toInt(),
    totalQuestions = total_questions.toInt(),
    bestPercent = best_percent.toInt(),
    passed = passed != 0L,
    attemptCount = attempt_count.toInt(),
    lastAttemptedAt = last_attempted_at,
)
