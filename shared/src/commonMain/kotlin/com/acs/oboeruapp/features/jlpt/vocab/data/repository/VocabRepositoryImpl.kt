package com.acs.oboeruapp.features.jlpt.vocab.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.acs.oboeruapp.core.data.local.N5VocabSeeder
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.LocalizedContentApplier
import com.acs.oboeruapp.core.i18n.LocalizedContentStore
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.SelectVocabByUnitWithProgress
import com.acs.oboeruapp.features.jlpt.data.mapper.toDomain
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.repository.VocabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class VocabRepositoryImpl(
    private val database: OboeruDatabase,
    private val seeder: N5VocabSeeder,
    private val localizedContentStore: LocalizedContentStore,
) : VocabRepository {

    override suspend fun ensureSeeded() {
        seeder.ensureSeeded()
    }

    override fun observeUnit(unitId: String): Flow<CurriculumUnit?> =
        combine(
            database.curriculumUnitQueries
                .selectById(id = unitId)
                .asFlow()
                .mapToOneOrNull(Dispatchers.IO),
            localizedContentStore.currentBundle,
        ) { entity, bundle ->
            entity?.toDomain()?.let { LocalizedContentApplier.applyToUnit(it, bundle) }
        }.onStart { seeder.ensureSeeded() }

    override fun observeItemsByUnit(unitId: String): Flow<List<VocabItemWithProgress>> =
        combine(
            database.vocabItemQueries
                .selectVocabByUnitWithProgress(unitId = unitId)
                .asFlow()
                .mapToList(Dispatchers.IO),
            localizedContentStore.currentBundle,
        ) { rows, bundle ->
            rows.map { row ->
                LocalizedContentApplier.applyToVocabWithProgress(row.toDomain(), bundle)
            }
        }.onStart { seeder.ensureSeeded() }

    override suspend fun getItemsByUnit(unitId: String): List<VocabItemWithProgress> =
        withContext(Dispatchers.IO) {
            seeder.ensureSeeded()
            val bundle = localizedContentStore.getCurrentBundle()
            database.vocabItemQueries
                .selectVocabByUnitWithProgress(unitId = unitId)
                .executeAsList()
                .map { row ->
                    LocalizedContentApplier.applyToVocabWithProgress(row.toDomain(), bundle)
                }
        }
}

private fun SelectVocabByUnitWithProgress.toDomain(): VocabItemWithProgress = VocabItemWithProgress(
    item = VocabItem(
        id = id,
        level = JlptLevel.fromString(jlpt_level),
        unitId = unit_id,
        word = word,
        reading = reading,
        romaji = romaji,
        meaning = meaning,
        partOfSpeech = part_of_speech,
        exampleJp = example_jp,
        exampleReading = example_reading,
        exampleRomaji = example_romaji,
        exampleEn = example_en,
        sortOrder = sort_order.toInt(),
    ),
    status = ProgressStatus.fromString(progress_status),
    srsStage = srs_stage.toInt(),
    nextReviewAt = next_review_at,
    lastReviewedAt = last_reviewed_at,
    correctCount = correct_count.toInt(),
    wrongCount = wrong_count.toInt(),
)
