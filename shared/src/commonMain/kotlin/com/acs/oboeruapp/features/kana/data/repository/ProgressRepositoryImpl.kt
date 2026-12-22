package com.acs.oboeruapp.features.kana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.acs.oboeruapp.core.data.local.KanaDatabaseSeeder
import com.acs.oboeruapp.core.data.local.N5GrammarSeeder
import com.acs.oboeruapp.core.data.local.N5KanjiSeeder
import com.acs.oboeruapp.core.data.local.N5VocabSeeder
import com.acs.oboeruapp.core.data.sync.SyncScheduler
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.domain.srs.SrsCalculator
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.core.domain.srs.SrsState
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.i18n.LocalizedContentApplier
import com.acs.oboeruapp.core.i18n.LocalizedContentStore
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.SelectDueGrammarWithProgress
import com.acs.oboeruapp.db.SelectDueKanaWithProgress
import com.acs.oboeruapp.db.SelectDueKanjiWithProgress
import com.acs.oboeruapp.db.SelectDueVocabWithProgress
import com.acs.oboeruapp.db.User_item_progress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ProgressRepositoryImpl(
    private val database: OboeruDatabase,
    private val seeder: KanaDatabaseSeeder,
    private val n5VocabSeeder: N5VocabSeeder,
    private val n5KanjiSeeder: N5KanjiSeeder,
    private val n5GrammarSeeder: N5GrammarSeeder,
    private val timeProvider: TimeProvider,
    private val syncScheduler: SyncScheduler,
    private val localizedContentStore: LocalizedContentStore,
) : ProgressRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override fun observeDueReviewCount(): Flow<Int> =
        observeScheduledReviewTimestamps()
            .map { timestamps ->
                val now = timeProvider.nowEpochMillis()
                timestamps.count { it <= now }
            }
            .distinctUntilChanged()

    override fun observeDueReviewCount(itemType: StudyItemType): Flow<Int> =
        database.userItemProgressQueries
            .selectScheduledReviewTimestampsByType(itemType = itemType.name)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { timestamps ->
                val now = timeProvider.nowEpochMillis()
                timestamps.count { it <= now }
            }
            .distinctUntilChanged()

    override fun observeScheduledReviewTimestamps(): Flow<List<Long>> =
        database.userItemProgressQueries
            .selectScheduledReviewTimestamps()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .distinctUntilChanged()

    override fun observePracticeTotals(): Flow<PracticeAccuracyTotals> =
        database.userItemProgressQueries
            .selectPracticeTotals()
            .asFlow()
            .mapToOne(Dispatchers.IO)
            .map { row ->
                PracticeAccuracyTotals(
                    totalCorrect = row.total_correct.toInt(),
                    totalWrong = row.total_wrong.toInt(),
                    totalMastered = row.total_mastered.toInt(),
                )
            }
            .distinctUntilChanged()

    override suspend fun getDueKanaItems(): List<KanaItemWithProgress> = withContext(Dispatchers.IO) {
        seeder.ensureSeeded()
        val bundle = localizedContentStore.getCurrentBundle()
        val now = timeProvider.nowEpochMillis()
        database.kanaItemQueries
            .selectDueKanaWithProgress(nowEpochMillis = now)
            .executeAsList()
            .map { LocalizedContentApplier.applyToKanaWithProgress(it.toDomain(), bundle) }
    }

    override suspend fun getDueReviewCards(): List<ReviewCard> = withContext(Dispatchers.IO) {
        seeder.ensureSeeded()
        n5VocabSeeder.ensureSeeded()
        n5KanjiSeeder.ensureSeeded()
        n5GrammarSeeder.ensureSeeded()

        val bundle = localizedContentStore.getCurrentBundle()
        val now = timeProvider.nowEpochMillis()
        val kanaCards = database.kanaItemQueries
            .selectDueKanaWithProgress(nowEpochMillis = now)
            .executeAsList()
            .map { ReviewCard.Kana(LocalizedContentApplier.applyToKanaWithProgress(it.toDomain(), bundle)) }

        val vocabCards = database.vocabItemQueries
            .selectDueVocabWithProgress(nowEpochMillis = now)
            .executeAsList()
            .map { ReviewCard.Vocab(LocalizedContentApplier.applyToVocabWithProgress(it.toDomain(), bundle)) }

        val kanjiCards = database.kanjiItemQueries
            .selectDueKanjiWithProgress(nowEpochMillis = now)
            .executeAsList()
            .map { ReviewCard.Kanji(LocalizedContentApplier.applyToKanjiWithProgress(it.toDomain(json), bundle)) }

        val grammarCards = database.grammarItemQueries
            .selectDueGrammarWithProgress(nowEpochMillis = now)
            .executeAsList()
            .map { ReviewCard.Grammar(LocalizedContentApplier.applyToGrammarWithProgress(it.toDomain(json), bundle)) }

        kanaCards + vocabCards + kanjiCards + grammarCards
    }

    override suspend fun recordReview(
        itemType: StudyItemType,
        itemId: String,
        rating: SrsRating,
    ) = withContext(Dispatchers.IO) {
        val now = timeProvider.nowEpochMillis()
        database.transaction {
            val current = database.userItemProgressQueries
                .selectByKey(itemType = itemType.name, itemId = itemId)
                .executeAsOneOrNull()
                ?.toSrsState()

            val next = SrsCalculator.calculateNext(
                current = current,
                rating = rating,
                nowEpochMillis = now,
            )

            database.userItemProgressQueries.upsert(
                itemType = itemType.name,
                itemId = itemId,
                status = next.status.name,
                srsStage = next.srsStage.toLong(),
                nextReviewAt = next.nextReviewAt,
                lastReviewedAt = now,
                correctCount = next.correctCount.toLong(),
                wrongCount = next.wrongCount.toLong(),
                updatedAt = now,
                isSynced = 0L,
            )
        }
        syncScheduler.scheduleSync()
    }

    override suspend fun setManualMastery(
        itemType: StudyItemType,
        itemId: String,
        mastered: Boolean,
    ) = withContext(Dispatchers.IO) {
        val now = timeProvider.nowEpochMillis()
        database.transaction {
            val existing = database.userItemProgressQueries
                .selectByKey(itemType = itemType.name, itemId = itemId)
                .executeAsOneOrNull()

            val next = SrsCalculator.manualMasteryToggle(
                current = existing?.toSrsState(),
                mastered = mastered,
                nowEpochMillis = now,
            )

            database.userItemProgressQueries.upsert(
                itemType = itemType.name,
                itemId = itemId,
                status = next.status.name,
                srsStage = next.srsStage.toLong(),
                nextReviewAt = next.nextReviewAt,
                lastReviewedAt = existing?.last_reviewed_at ?: now,
                correctCount = next.correctCount.toLong(),
                wrongCount = next.wrongCount.toLong(),
                updatedAt = now,
                isSynced = 0L,
            )
        }
        syncScheduler.scheduleSync()
    }

    override suspend fun recordReadingQuizResult(
        passageId: String,
        passed: Boolean,
        correctDelta: Int,
        wrongDelta: Int,
    ) = withContext(Dispatchers.IO) {
        val now = timeProvider.nowEpochMillis()
        val safeCorrect = correctDelta.coerceAtLeast(0)
        val safeWrong = wrongDelta.coerceAtLeast(0)

        database.transaction {
            val existing = database.userItemProgressQueries
                .selectByKey(itemType = StudyItemType.READING.name, itemId = passageId)
                .executeAsOneOrNull()

            val alreadyMastered = existing?.status == ProgressStatus.MASTERED.name
            val nextStatus = if (passed || alreadyMastered) {
                ProgressStatus.MASTERED
            } else {
                ProgressStatus.LEARNING
            }
            val nextStage = if (nextStatus == ProgressStatus.MASTERED) {
                maxOf(existing?.srs_stage?.toInt() ?: 0, SrsCalculator.MASTERED_STAGE_THRESHOLD)
                    .coerceAtMost(SrsCalculator.MAX_STAGE)
            } else {
                0
            }

            database.userItemProgressQueries.upsert(
                itemType = StudyItemType.READING.name,
                itemId = passageId,
                status = nextStatus.name,
                srsStage = nextStage.toLong(),
                nextReviewAt = null,
                lastReviewedAt = now,
                correctCount = (existing?.correct_count ?: 0L) + safeCorrect.toLong(),
                wrongCount = (existing?.wrong_count ?: 0L) + safeWrong.toLong(),
                updatedAt = now,
                isSynced = 0L,
            )
        }
        syncScheduler.scheduleSync()
    }

    override suspend fun setReadingCompleted(
        passageId: String,
        completed: Boolean,
    ) = withContext(Dispatchers.IO) {
        val now = timeProvider.nowEpochMillis()
        database.transaction {
            val existing = database.userItemProgressQueries
                .selectByKey(itemType = StudyItemType.READING.name, itemId = passageId)
                .executeAsOneOrNull()

            val existingCorrect = existing?.correct_count ?: 0L
            val existingWrong = existing?.wrong_count ?: 0L
            val nextStatus = when {
                completed -> ProgressStatus.MASTERED
                existingCorrect + existingWrong > 0L -> ProgressStatus.LEARNING
                else -> ProgressStatus.NEW
            }
            val nextStage = if (completed) {
                maxOf(existing?.srs_stage?.toInt() ?: 0, SrsCalculator.MASTERED_STAGE_THRESHOLD)
                    .coerceAtMost(SrsCalculator.MAX_STAGE)
            } else {
                0
            }

            database.userItemProgressQueries.upsert(
                itemType = StudyItemType.READING.name,
                itemId = passageId,
                status = nextStatus.name,
                srsStage = nextStage.toLong(),
                nextReviewAt = null,
                lastReviewedAt = existing?.last_reviewed_at ?: now,
                correctCount = existingCorrect,
                wrongCount = existingWrong,
                updatedAt = now,
                isSynced = 0L,
            )
        }
        syncScheduler.scheduleSync()
    }
}

private fun User_item_progress.toSrsState(): SrsState = SrsState(
    status = ProgressStatus.fromString(status),
    srsStage = srs_stage.toInt(),
    nextReviewAt = next_review_at,
    correctCount = correct_count.toInt(),
    wrongCount = wrong_count.toInt(),
)

private fun SelectDueKanaWithProgress.toDomain(): KanaItemWithProgress = KanaItemWithProgress(
    item = KanaItem(
        id = id,
        script = KanaScript.fromString(script_type),
        category = KanaCategory.fromString(category),
        groupKey = group_key,
        character = character,
        romaji = romaji,
        exampleWord = example_word,
        exampleMeaning = example_meaning,
        rowIndex = row_index.toInt(),
        colIndex = col_index.toInt(),
        sortOrder = sort_order.toInt(),
    ),
    status = ProgressStatus.fromString(progress_status),
    srsStage = srs_stage.toInt(),
    nextReviewAt = next_review_at,
    lastReviewedAt = last_reviewed_at,
    correctCount = correct_count.toInt(),
    wrongCount = wrong_count.toInt(),
)

private fun SelectDueVocabWithProgress.toDomain(): VocabItemWithProgress = VocabItemWithProgress(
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

private fun SelectDueKanjiWithProgress.toDomain(json: Json): KanjiItemWithProgress {
    val parsedExamples = runCatching {
        json.decodeFromString<List<KanjiExample>>(examples_json)
    }.getOrElse { emptyList() }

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

private fun SelectDueGrammarWithProgress.toDomain(json: Json): GrammarItemWithProgress {
    val parsedExamples = runCatching {
        json.decodeFromString<List<GrammarExample>>(examples_json)
    }.getOrElse { emptyList() }

    val parsedQuiz = runCatching {
        json.decodeFromString<List<GrammarQuizPrompt>>(quiz_json)
    }.getOrElse { emptyList() }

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
            quizPrompts = parsedQuiz,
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
