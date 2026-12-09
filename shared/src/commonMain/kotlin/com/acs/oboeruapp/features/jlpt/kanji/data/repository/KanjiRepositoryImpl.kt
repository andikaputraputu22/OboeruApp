package com.acs.oboeruapp.features.jlpt.kanji.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.acs.oboeruapp.core.data.local.N5KanjiSeeder
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.SelectKanjiByUnitWithProgress
import com.acs.oboeruapp.features.jlpt.data.mapper.toDomain
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class KanjiRepositoryImpl(
    private val database: OboeruDatabase,
    private val seeder: N5KanjiSeeder,
) : KanjiRepository {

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

    override fun observeItemsByUnit(unitId: String): Flow<List<KanjiItemWithProgress>> =
        database.kanjiItemQueries
            .selectKanjiByUnitWithProgress(unitId = unitId)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain(json) } }
            .onStart { seeder.ensureSeeded() }

    override suspend fun getItemsByUnit(unitId: String): List<KanjiItemWithProgress> =
        withContext(Dispatchers.IO) {
            seeder.ensureSeeded()
            database.kanjiItemQueries
                .selectKanjiByUnitWithProgress(unitId = unitId)
                .executeAsList()
                .map { it.toDomain(json) }
        }
}

private fun SelectKanjiByUnitWithProgress.toDomain(json: Json): KanjiItemWithProgress {
    val parsedExamples = runCatching {
        json.decodeFromString<List<KanjiExample>>(examples_json)
    }.getOrDefault(emptyList())

    return KanjiItemWithProgress(
        item = KanjiItem(
            id = id,
            level = JlptLevel.fromString(jlpt_level),
            unitId = unit_id,
            character = character,
            meaning = meaning,
            onyomi = KanjiItem.parseReadings(onyomi),
            kunyomi = KanjiItem.parseReadings(kunyomi),
            strokeCount = stroke_count.toInt(),
            radicalHint = radical_hint,
            examples = parsedExamples,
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
