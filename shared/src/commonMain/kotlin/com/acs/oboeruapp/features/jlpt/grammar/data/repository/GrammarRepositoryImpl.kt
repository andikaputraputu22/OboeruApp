package com.acs.oboeruapp.features.jlpt.grammar.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.acs.oboeruapp.core.data.local.N5GrammarSeeder
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.SelectGrammarByUnitWithProgress
import com.acs.oboeruapp.features.jlpt.data.mapper.toDomain
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class GrammarRepositoryImpl(
    private val database: OboeruDatabase,
    private val seeder: N5GrammarSeeder,
) : GrammarRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun ensureSeeded() {
        seeder.ensureSeeded()
    }

    override fun observeUnit(unitId: String): Flow<CurriculumUnit?> =
        database.curriculumUnitQueries
            .selectById(id = unitId)
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { entity -> entity?.toDomain() }
            .onStart { seeder.ensureSeeded() }

    override fun observeItemsByUnit(unitId: String): Flow<List<GrammarItemWithProgress>> =
        database.grammarItemQueries
            .selectGrammarByUnitWithProgress(unitId = unitId)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain(json) } }
            .onStart { seeder.ensureSeeded() }

    override suspend fun getItemsByUnit(unitId: String): List<GrammarItemWithProgress> =
        withContext(Dispatchers.IO) {
            seeder.ensureSeeded()
            database.grammarItemQueries
                .selectGrammarByUnitWithProgress(unitId = unitId)
                .executeAsList()
                .map { it.toDomain(json) }
        }
}

private fun SelectGrammarByUnitWithProgress.toDomain(json: Json): GrammarItemWithProgress {
    val parsedExamples = runCatching {
        json.decodeFromString<List<GrammarExample>>(examples_json)
    }.getOrDefault(emptyList())

    val parsedQuizzes = runCatching {
        json.decodeFromString<List<GrammarQuizPrompt>>(quiz_json)
    }.getOrDefault(emptyList())

    return GrammarItemWithProgress(
        item = GrammarItem(
            id = id,
            level = JlptLevel.fromString(jlpt_level),
            unitId = unit_id,
            pattern = pattern,
            title = title,
            shortMeaning = short_meaning,
            formation = formation,
            explanation = explanation,
            examples = parsedExamples,
            quizPrompts = parsedQuizzes,
            sortOrder = sort_order.toInt(),
        ),
        status = ProgressStatus.fromString(progress_status),
        srsStage = srs_stage.toInt(),
        nextReviewAt = next_review_at,
        lastReviewedAt = last_reviewed_at,
        correctCount = correct_count.toInt(),
        wrongCount = wrong_count.toInt(),
    )
}
