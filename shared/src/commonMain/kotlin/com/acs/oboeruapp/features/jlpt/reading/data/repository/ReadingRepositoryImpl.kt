package com.acs.oboeruapp.features.jlpt.reading.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.acs.oboeruapp.core.data.local.N5ReadingSeeder
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.LocalizedContentApplier
import com.acs.oboeruapp.core.i18n.LocalizedContentStore
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.SelectReadingPassageByIdWithProgress
import com.acs.oboeruapp.db.SelectReadingPassagesByLevelWithProgress
import com.acs.oboeruapp.db.SelectReadingPassagesByUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.repository.ReadingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ReadingRepositoryImpl(
    private val database: OboeruDatabase,
    private val seeder: N5ReadingSeeder,
    private val localizedContentStore: LocalizedContentStore,
) : ReadingRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun ensureSeeded() {
        seeder.ensureSeeded()
    }

    override fun observePassagesByLevel(level: JlptLevel): Flow<List<ReadingPassageWithProgress>> =
        combine(
            database.readingPassageQueries
                .selectReadingPassagesByLevelWithProgress(jlptLevel = level.code)
                .asFlow()
                .mapToList(Dispatchers.IO),
            localizedContentStore.currentBundle,
        ) { rows, bundle ->
            rows.map { row ->
                LocalizedContentApplier.applyToReadingWithProgress(row.toDomain(json), bundle)
            }
        }.onStart {
            if (level == JlptLevel.N5) {
                seeder.ensureSeeded()
            }
        }

    override fun observePassagesByUnit(unitId: String): Flow<List<ReadingPassageWithProgress>> =
        combine(
            database.readingPassageQueries
                .selectReadingPassagesByUnitWithProgress(unitId = unitId)
                .asFlow()
                .mapToList(Dispatchers.IO),
            localizedContentStore.currentBundle,
        ) { rows, bundle ->
            rows.map { row ->
                LocalizedContentApplier.applyToReadingWithProgress(row.toDomain(json), bundle)
            }
        }.onStart { seeder.ensureSeeded() }

    override fun observePassageById(passageId: String): Flow<ReadingPassageWithProgress?> =
        combine(
            database.readingPassageQueries
                .selectReadingPassageByIdWithProgress(id = passageId)
                .asFlow()
                .mapToOneOrNull(Dispatchers.IO),
            localizedContentStore.currentBundle,
        ) { row, bundle ->
            row?.toDomain(json)?.let { LocalizedContentApplier.applyToReadingWithProgress(it, bundle) }
        }.onStart { seeder.ensureSeeded() }

    override suspend fun getPassagesByLevel(level: JlptLevel): List<ReadingPassageWithProgress> =
        withContext(Dispatchers.IO) {
            if (level == JlptLevel.N5) {
                seeder.ensureSeeded()
            }
            val bundle = localizedContentStore.getCurrentBundle()
            database.readingPassageQueries
                .selectReadingPassagesByLevelWithProgress(jlptLevel = level.code)
                .executeAsList()
                .map { row ->
                    LocalizedContentApplier.applyToReadingWithProgress(row.toDomain(json), bundle)
                }
        }

    override suspend fun getPassageById(passageId: String): ReadingPassageWithProgress? =
        withContext(Dispatchers.IO) {
            seeder.ensureSeeded()
            val bundle = localizedContentStore.getCurrentBundle()
            database.readingPassageQueries
                .selectReadingPassageByIdWithProgress(id = passageId)
                .executeAsOneOrNull()
                ?.toDomain(json)
                ?.let { LocalizedContentApplier.applyToReadingWithProgress(it, bundle) }
        }
}

private fun SelectReadingPassagesByLevelWithProgress.toDomain(json: Json): ReadingPassageWithProgress =
    buildReadingPassageWithProgress(
        id = id,
        jlptLevel = jlpt_level,
        unitId = unit_id,
        title = title,
        titleReading = title_reading,
        titleEn = title_en,
        category = category,
        readingTimeSec = reading_time_sec,
        paragraphsJson = paragraphs_json,
        keyVocabJson = key_vocab_json,
        questionsJson = questions_json,
        sortOrder = sort_order,
        progressStatus = progress_status,
        lastReviewedAt = last_reviewed_at,
        correctCount = correct_count,
        wrongCount = wrong_count,
        json = json,
    )

private fun SelectReadingPassagesByUnitWithProgress.toDomain(json: Json): ReadingPassageWithProgress =
    buildReadingPassageWithProgress(
        id = id,
        jlptLevel = jlpt_level,
        unitId = unit_id,
        title = title,
        titleReading = title_reading,
        titleEn = title_en,
        category = category,
        readingTimeSec = reading_time_sec,
        paragraphsJson = paragraphs_json,
        keyVocabJson = key_vocab_json,
        questionsJson = questions_json,
        sortOrder = sort_order,
        progressStatus = progress_status,
        lastReviewedAt = last_reviewed_at,
        correctCount = correct_count,
        wrongCount = wrong_count,
        json = json,
    )

private fun SelectReadingPassageByIdWithProgress.toDomain(json: Json): ReadingPassageWithProgress =
    buildReadingPassageWithProgress(
        id = id,
        jlptLevel = jlpt_level,
        unitId = unit_id,
        title = title,
        titleReading = title_reading,
        titleEn = title_en,
        category = category,
        readingTimeSec = reading_time_sec,
        paragraphsJson = paragraphs_json,
        keyVocabJson = key_vocab_json,
        questionsJson = questions_json,
        sortOrder = sort_order,
        progressStatus = progress_status,
        lastReviewedAt = last_reviewed_at,
        correctCount = correct_count,
        wrongCount = wrong_count,
        json = json,
    )

private fun buildReadingPassageWithProgress(
    id: String,
    jlptLevel: String,
    unitId: String,
    title: String,
    titleReading: String,
    titleEn: String,
    category: String,
    readingTimeSec: Long,
    paragraphsJson: String,
    keyVocabJson: String,
    questionsJson: String,
    sortOrder: Long,
    progressStatus: String,
    lastReviewedAt: Long?,
    correctCount: Long,
    wrongCount: Long,
    json: Json,
): ReadingPassageWithProgress {
    val paragraphs = runCatching {
        json.decodeFromString<List<ReadingParagraph>>(paragraphsJson)
    }.getOrDefault(emptyList())

    val keyVocabulary = runCatching {
        json.decodeFromString<List<ReadingKeyWord>>(keyVocabJson)
    }.getOrDefault(emptyList())

    val questions = runCatching {
        json.decodeFromString<List<ReadingQuestion>>(questionsJson)
    }.getOrDefault(emptyList())

    return ReadingPassageWithProgress(
        passage = ReadingPassage(
            id = id,
            level = JlptLevel.fromString(jlptLevel),
            unitId = unitId,
            title = title,
            titleReading = titleReading,
            titleEn = titleEn,
            category = category,
            readingTimeSec = readingTimeSec.toInt(),
            paragraphs = paragraphs,
            keyVocabulary = keyVocabulary,
            questions = questions,
            sortOrder = sortOrder.toInt(),
        ),
        status = ProgressStatus.fromString(progressStatus),
        lastReviewedAt = lastReviewedAt,
        correctCount = correctCount.toInt(),
        wrongCount = wrongCount.toInt(),
    )
}
