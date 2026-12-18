package com.acs.oboeruapp.features.deck.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.acs.oboeruapp.core.data.local.StarterBlockSeedState
import com.acs.oboeruapp.core.data.sync.SyncMergeEngine
import com.acs.oboeruapp.core.data.sync.SyncScheduler
import com.acs.oboeruapp.core.domain.streak.StreakCalculator
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.deck.domain.model.BlockIconCatalog
import com.acs.oboeruapp.features.deck.domain.model.BlockOptionSpec
import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.normalizeCustomBlockTitle
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DeckRepositoryImpl(
    private val database: OboeruDatabase,
    private val progressRepository: ProgressRepository,
    private val timeProvider: TimeProvider,
    private val starterBlockSeedState: StarterBlockSeedState,
    private val syncScheduler: SyncScheduler,
) : DeckRepository {

    private val seedMutex = Mutex()
    private val writeMutex = Mutex()

    override suspend fun ensureStarterBlocks() {
        if (starterBlockSeedState.isChecked) return
        var seeded = false
        seedMutex.withLock {
            if (starterBlockSeedState.isChecked) return
            withContext(Dispatchers.IO) {
                val existingCount = database.userDeckBlockQueries.countAllBlocks().executeAsOne()
                if (existingCount > 0L) {
                    starterBlockSeedState.markChecked()
                    return@withContext
                }

                val now = timeProvider.nowEpochMillis()
                val starterBlocks = listOf(
                    StarterBlockSpec(
                        id = "starter_hiragana_chart",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.CHART,
                        dailyTarget = 0,
                        sortOrder = 0,
                    ),
                    StarterBlockSpec(
                        id = "starter_hiragana_flashcard",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.FLASHCARD,
                        dailyTarget = DeckActivityType.FLASHCARD.defaultDailyTarget,
                        sortOrder = 1,
                    ),
                    StarterBlockSpec(
                        id = "starter_hiragana_quiz",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.QUIZ,
                        dailyTarget = DeckActivityType.QUIZ.defaultDailyTarget,
                        sortOrder = 2,
                    ),
                    StarterBlockSpec(
                        id = "starter_todays_review",
                        topic = DeckTopic.ALL_REVIEW,
                        activityType = DeckActivityType.REVIEW,
                        dailyTarget = 0,
                        sortOrder = 3,
                    ),
                )

                database.transaction {
                    starterBlocks.forEach { spec ->
                        database.userDeckBlockQueries.upsert(
                            id = spec.id,
                            topic = spec.topic.name,
                            activityType = spec.activityType.name,
                            dailyTarget = spec.dailyTarget.toLong(),
                            sortOrder = spec.sortOrder.toLong(),
                            createdAt = now,
                            updatedAt = SyncMergeEngine.STARTER_DEFAULT_UPDATED_AT,
                            deletedAt = null,
                            isSynced = 0L,
                            customTitle = null,
                            customIcon = null,
                        )
                    }
                }
                starterBlockSeedState.markChecked()
                seeded = true
            }
        }
        if (seeded) {
            syncScheduler.scheduleSync()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeActiveBlocks(): Flow<List<UserDeckBlock>> {
        val blocksFlow = database.userDeckBlockQueries
            .selectActiveBlocks()
            .asFlow()
            .mapToList(Dispatchers.IO)

        val todayLogsFlow = flow {
            emit(timeProvider.todayIsoDate())
        }.flatMapLatest { today ->
            database.userDailyLogQueries
                .selectByDate(logDate = today)
                .asFlow()
                .mapToList(Dispatchers.IO)
        }

        return combine(
            blocksFlow,
            todayLogsFlow,
            progressRepository.observeDueReviewCount(),
        ) { blocks, todayLogs, dueCount ->
            val completedByBlockId = todayLogs.associate { it.block_id to it.completed_count.toInt() }

            blocks.map { row ->
                val topic = DeckTopic.fromString(row.topic)
                val activityType = DeckActivityType.fromString(row.activity_type)
                UserDeckBlock(
                    id = row.id,
                    topic = topic,
                    activityType = activityType,
                    dailyTarget = row.daily_target.toInt(),
                    sortOrder = row.sort_order.toInt(),
                    completedToday = completedByBlockId[row.id] ?: 0,
                    dueCount = if (activityType == DeckActivityType.REVIEW) dueCount else 0,
                    customTitle = row.custom_title,
                    customIcon = row.custom_icon,
                )
            }
        }
            .distinctUntilChanged()
            .onStart { ensureStarterBlocks() }
    }

    override fun observeDailyStreak(): Flow<Int> =
        database.userDailyLogQueries
            .selectActiveDatesDesc()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { dates ->
                StreakCalculator.calculateStreak(
                    activeIsoDates = dates,
                    todayIsoDate = timeProvider.todayIsoDate(),
                )
            }
            .distinctUntilChanged()

    override fun observeDailyActivity(): Flow<List<DailyActivityRecord>> =
        database.userDailyLogQueries
            .selectDailyActivityTotals()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    DailyActivityRecord(
                        isoDate = row.log_date,
                        completedCount = row.total_completed.toInt(),
                    )
                }
            }
            .distinctUntilChanged()

    override suspend fun addBlock(
        topic: DeckTopic,
        activityType: DeckActivityType,
        dailyTarget: Int,
    ): Boolean = addBlocks(
        listOf(
            BlockOptionSpec(
                topic = topic,
                activityType = activityType,
                defaultTarget = dailyTarget,
            )
        )
    ) > 0

    override suspend fun addBlocks(blocks: List<BlockOptionSpec>): Int = withContext(Dispatchers.IO) {
        if (blocks.isEmpty()) return@withContext 0
        val now = timeProvider.nowEpochMillis()

        database.transactionWithResult {
            val activeBlocks = database.userDeckBlockQueries.selectActiveBlocks().executeAsList()
            var nextSortOrder = (activeBlocks.maxOfOrNull { it.sort_order } ?: -1L) + 1L
            var addedCount = 0

            blocks.forEach { spec ->
                val existing = database.userDeckBlockQueries
                    .selectActiveByTopicAndActivity(
                        topic = spec.topic.name,
                        activityType = spec.activityType.name,
                    )
                    .executeAsOneOrNull()

                if (existing == null) {
                    val sanitizedTarget = if (
                        spec.activityType == DeckActivityType.CHART ||
                        spec.activityType == DeckActivityType.UNITS ||
                        spec.activityType == DeckActivityType.REVIEW
                    ) {
                        0L
                    } else {
                        spec.defaultTarget.coerceAtLeast(1).toLong()
                    }

                    val id = "block_${spec.topic.name.lowercase()}_${spec.activityType.name.lowercase()}_${now}_${Random.nextInt(1000, 9999)}"
                    database.userDeckBlockQueries.upsert(
                        id = id,
                        topic = spec.topic.name,
                        activityType = spec.activityType.name,
                        dailyTarget = sanitizedTarget,
                        sortOrder = nextSortOrder,
                        createdAt = now,
                        updatedAt = now,
                        deletedAt = null,
                        isSynced = 0L,
                        customTitle = null,
                        customIcon = null,
                    )
                    nextSortOrder++
                    addedCount++
                }
            }

            addedCount
        }.also { added ->
            if (added > 0) {
                syncScheduler.scheduleSync()
            }
        }
    }

    override suspend fun updateBlock(
        blockId: String,
        dailyTarget: Int,
        customTitle: String?,
        customIcon: String?,
    ) {
        val updated = writeMutex.withLock {
            withContext(NonCancellable + Dispatchers.IO) {
                database.transactionWithResult {
                    val existing = database.userDeckBlockQueries
                        .selectById(id = blockId)
                        .executeAsOneOrNull()
                    if (existing == null || existing.deleted_at != null) {
                        return@transactionWithResult false
                    }

                    val activityType = DeckActivityType.fromString(existing.activity_type)
                    val sanitizedTarget = if (activityType.supportsDailyGoal && existing.daily_target > 0L) {
                        dailyTarget.coerceAtLeast(1).toLong()
                    } else {
                        0L
                    }
                    val sanitizedTitle = normalizeCustomBlockTitle(customTitle)
                    val sanitizedIcon = BlockIconCatalog.normalize(customIcon)

                    if (
                        existing.daily_target == sanitizedTarget &&
                        existing.custom_title == sanitizedTitle &&
                        existing.custom_icon == sanitizedIcon
                    ) {
                        return@transactionWithResult false
                    }

                    database.userDeckBlockQueries.updateBlock(
                        dailyTarget = sanitizedTarget,
                        customTitle = sanitizedTitle,
                        customIcon = sanitizedIcon,
                        updatedAt = timeProvider.nowEpochMillis(),
                        id = blockId,
                    )
                    true
                }
            }
        }
        if (updated) {
            syncScheduler.scheduleSync()
        }
    }

    override suspend fun reorderBlocks(orderedBlockIds: List<String>) {
        if (orderedBlockIds.size <= 1) return
        val changed = writeMutex.withLock {
            withContext(NonCancellable + Dispatchers.IO) {
                val now = timeProvider.nowEpochMillis()
                database.transactionWithResult {
                    val activeById = database.userDeckBlockQueries
                        .selectActiveBlocks()
                        .executeAsList()
                        .associateBy { it.id }

                    val seen = HashSet<String>(orderedBlockIds.size)
                    val normalizedOrder = ArrayList<String>(activeById.size)
                    orderedBlockIds.forEach { id ->
                        if (id in activeById && seen.add(id)) {
                            normalizedOrder.add(id)
                        }
                    }
                    activeById.keys.forEach { id ->
                        if (seen.add(id)) {
                            normalizedOrder.add(id)
                        }
                    }

                    var updatedAny = false
                    normalizedOrder.forEachIndexed { index, id ->
                        val targetOrder = index.toLong()
                        val existing = activeById[id]
                        if (existing != null && existing.sort_order != targetOrder) {
                            database.userDeckBlockQueries.updateSortOrder(
                                sortOrder = targetOrder,
                                updatedAt = now,
                                id = id,
                            )
                            updatedAny = true
                        }
                    }
                    updatedAny
                }
            }
        }
        if (changed) {
            syncScheduler.scheduleSync()
        }
    }

    override suspend fun removeBlock(blockId: String) {
        withContext(Dispatchers.IO) {
            val now = timeProvider.nowEpochMillis()
            database.userDeckBlockQueries.softDelete(
                deletedAt = now,
                updatedAt = now,
                id = blockId,
            )
        }
        syncScheduler.scheduleSync()
    }

    override suspend fun incrementDailyLog(blockId: String, delta: Int) {
        if (delta <= 0) return
        withContext(Dispatchers.IO) {
            val now = timeProvider.nowEpochMillis()
            val today = timeProvider.todayIsoDate()

            database.transaction {
                val existing = database.userDailyLogQueries
                    .selectByBlockAndDate(blockId = blockId, logDate = today)
                    .executeAsOneOrNull()
                val newCount = (existing?.completed_count ?: 0L) + delta.toLong()

                database.userDailyLogQueries.upsert(
                    blockId = blockId,
                    logDate = today,
                    completedCount = newCount,
                    updatedAt = now,
                    isSynced = 0L,
                )
            }
        }
        syncScheduler.scheduleSync()
    }

    override suspend fun incrementDailyActivity(
        topic: DeckTopic,
        activityType: DeckActivityType,
        blockId: String?,
        delta: Int,
    ) {
        if (delta <= 0) return
        withContext(Dispatchers.IO) {
            val now = timeProvider.nowEpochMillis()
            val today = timeProvider.todayIsoDate()

            database.transaction {
                val resolvedBlockId = blockId
                    ?: database.userDeckBlockQueries
                        .selectActiveByTopicAndActivity(
                            topic = topic.name,
                            activityType = activityType.name,
                        )
                        .executeAsOneOrNull()
                        ?.id
                    ?: "activity_${topic.name.lowercase()}_${activityType.name.lowercase()}"

                val existing = database.userDailyLogQueries
                    .selectByBlockAndDate(blockId = resolvedBlockId, logDate = today)
                    .executeAsOneOrNull()
                val newCount = (existing?.completed_count ?: 0L) + delta.toLong()

                database.userDailyLogQueries.upsert(
                    blockId = resolvedBlockId,
                    logDate = today,
                    completedCount = newCount,
                    updatedAt = now,
                    isSynced = 0L,
                )
            }
        }
        syncScheduler.scheduleSync()
    }

    private data class StarterBlockSpec(
        val id: String,
        val topic: DeckTopic,
        val activityType: DeckActivityType,
        val dailyTarget: Int,
        val sortOrder: Int,
    )
}
