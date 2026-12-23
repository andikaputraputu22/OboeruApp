package com.acs.oboeruapp.core.data.sync

import com.acs.oboeruapp.core.data.local.StarterBlockSeedState
import com.acs.oboeruapp.core.data.sync.dto.UserDailyLogDto
import com.acs.oboeruapp.core.data.sync.dto.UserDeckBlockDto
import com.acs.oboeruapp.core.data.sync.dto.UserItemProgressDto
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.db.User_daily_log
import com.acs.oboeruapp.db.User_deck_block
import com.acs.oboeruapp.db.User_item_progress
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class SyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

enum class SyncErrorKind {
    TABLES_NOT_SETUP,
    SCHEMA_OUT_OF_DATE,
    SESSION_EXPIRED,
    NETWORK_UNREACHABLE,
    GENERIC;

    fun localizedMessage(language: AppLanguage): String = when (this) {
        TABLES_NOT_SETUP -> language.tr(
            "Cloud sync tables are not set up yet.",
            "Tabel sinkronisasi cloud belum disiapkan.",
        )
        SCHEMA_OUT_OF_DATE -> language.tr(
            "Cloud sync schema is out of date. Please apply the latest migration.",
            "Skema sinkronisasi cloud sudah usang. Terapkan migrasi terbaru.",
        )
        SESSION_EXPIRED -> language.tr(
            "Session expired. Please sign in again to sync.",
            "Sesi berakhir. Silakan masuk lagi untuk sinkronisasi.",
        )
        NETWORK_UNREACHABLE -> language.tr(
            "Unable to reach server. Your progress is safely stored on this device.",
            "Tidak dapat terhubung ke server. Progres belajarmu aman tersimpan di perangkat ini.",
        )
        GENERIC -> language.tr(
            "Sync failed. Your progress is saved locally — try again later.",
            "Sinkronisasi gagal. Progres belajarmu tersimpan secara lokal — coba lagi nanti.",
        )
    }
}

data class SyncState(
    val status: SyncStatus = SyncStatus.IDLE,
    val lastSyncedAtMillis: Long? = null,
    val pendingCount: Int = 0,
    val lastErrorMessage: String? = null,
    val lastErrorKind: SyncErrorKind? = null,
)

/**
 * Lightweight scheduler interface injected into local repositories to trigger
 * debounced background sync after mutations without creating circular DI graphs.
 */
interface SyncScheduler {
    fun scheduleSync()
}

interface SyncManager : SyncScheduler {
    val syncState: StateFlow<SyncState>
    val sessionInvalidationSignals: Flow<Unit>
    suspend fun syncNow(): Result<Unit>
    fun syncInBackground()
    suspend fun syncBestEffortBeforeSignOut()
    suspend fun clearLocalUserData()
}

class SupabaseSyncManager(
    private val database: OboeruDatabase,
    private val supabase: SupabaseClient,
    private val preferencesStore: SyncPreferencesStore,
    private val starterBlockSeedState: StarterBlockSeedState,
    private val timeProvider: TimeProvider,
) : SyncManager {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val debounceLock = Mutex()
    private var debounceJob: Job? = null
    @Volatile
    private var consecutiveFollowUpSyncs: Int = 0

    private val _syncState = MutableStateFlow(SyncState())
    override val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _sessionInvalidationSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sessionInvalidationSignals: Flow<Unit> = _sessionInvalidationSignals.asSharedFlow()

    init {
        syncScope.launch {
            preferencesStore.metadata.collect { meta ->
                _syncState.update { current ->
                    current.copy(
                        lastSyncedAtMillis = meta.lastSyncedAtMillis,
                        status = if (current.status == SyncStatus.IDLE && meta.lastSyncedAtMillis != null) {
                            SyncStatus.SYNCED
                        } else {
                            current.status
                        },
                    )
                }
            }
        }
        syncScope.launch {
            refreshPendingCount()
        }
    }

    override fun scheduleSync() {
        scheduleSyncInternal(isFollowUp = false)
    }

    private fun scheduleSyncInternal(isFollowUp: Boolean) {
        syncScope.launch {
            debounceLock.withLock {
                if (supabase.auth.currentUserOrNull() == null) return@withLock
                if (!isFollowUp) {
                    consecutiveFollowUpSyncs = 0
                }
                debounceJob?.cancel()
                debounceJob = syncScope.launch {
                    delay(DEBOUNCE_MILLIS)
                    syncNowInternal(showErrorState = false)
                }
            }
            refreshPendingCount()
        }
    }

    override fun syncInBackground() {
        syncScope.launch {
            syncNowInternal(showErrorState = false)
        }
    }

    override suspend fun syncNow(): Result<Unit> {
        cancelPendingDebounce(resetFollowUp = true)
        return syncNowInternal(showErrorState = true)
    }

    override suspend fun syncBestEffortBeforeSignOut() {
        cancelPendingDebounce(resetFollowUp = true)
        withTimeoutOrNull(SIGN_OUT_SYNC_TIMEOUT_MILLIS) {
            runCatching { syncNowInternal(showErrorState = false) }
        }
    }

    override suspend fun clearLocalUserData() {
        cancelPendingDebounce(resetFollowUp = true)
        syncMutex.withLock {
            withContext(Dispatchers.IO) {
                database.transaction {
                    database.userDeckBlockQueries.deleteAll()
                    database.userItemProgressQueries.deleteAll()
                    database.userDailyLogQueries.deleteAll()
                    database.matomeResultQueries.deleteAll()
                }
            }
            starterBlockSeedState.reset()
            preferencesStore.clear()
            _syncState.value = SyncState()
        }
    }

    private suspend fun cancelPendingDebounce(resetFollowUp: Boolean = false) {
        debounceLock.withLock {
            debounceJob?.cancel()
            debounceJob = null
            if (resetFollowUp) {
                consecutiveFollowUpSyncs = 0
            }
        }
    }

    private suspend fun syncNowInternal(showErrorState: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val userId = supabase.auth.currentUserOrNull()?.id
                ?: return@withLock Result.success(Unit)

            _syncState.update {
                it.copy(
                    status = SyncStatus.SYNCING,
                    lastErrorMessage = null,
                    lastErrorKind = null,
                )
            }

            return@withLock try {
                val remainingPending = executeSyncCycle(userId)

                if (remainingPending > 0 && consecutiveFollowUpSyncs < MAX_FOLLOW_UP_SYNCS) {
                    // Local writes occurred while this sync was in flight; schedule a bounded follow-up pass.
                    consecutiveFollowUpSyncs++
                    scheduleSyncInternal(isFollowUp = true)
                } else {
                    consecutiveFollowUpSyncs = 0
                }

                Result.success(Unit)
            } catch (e: CancellationException) {
                _syncState.update { current ->
                    current.copy(
                        status = if (current.lastSyncedAtMillis != null) SyncStatus.SYNCED else SyncStatus.IDLE,
                    )
                }
                throw e
            } catch (e: Exception) {
                val pending = countUnsyncedRows()
                val errorKind = classifySyncError(e)
                val friendlyMessage = errorKind.localizedMessage(AppLanguage.DEFAULT)
                _syncState.update { current ->
                    current.copy(
                        status = if (showErrorState) SyncStatus.ERROR else {
                            if (current.lastSyncedAtMillis != null) SyncStatus.SYNCED else SyncStatus.IDLE
                        },
                        pendingCount = pending,
                        lastErrorMessage = if (showErrorState) friendlyMessage else current.lastErrorMessage,
                        lastErrorKind = if (showErrorState) errorKind else current.lastErrorKind,
                    )
                }
                if (errorKind == SyncErrorKind.SESSION_EXPIRED) {
                    _sessionInvalidationSignals.tryEmit(Unit)
                }
                Result.failure(e)
            }
        }
    }

    private suspend fun executeSyncCycle(userId: String): Int {
        var metadata = preferencesStore.getMetadata()

        // Multi-account safety: if another user's cached local data is present, wipe before pulling.
        if (metadata.lastSyncedUserId != null && metadata.lastSyncedUserId != userId) {
            database.transaction {
                database.userDeckBlockQueries.deleteAll()
                database.userItemProgressQueries.deleteAll()
                database.userDailyLogQueries.deleteAll()
                database.matomeResultQueries.deleteAll()
            }
            starterBlockSeedState.reset()
            preferencesStore.clear()
            metadata = SyncMetadata()
        }

        val pullSince = SyncMergeEngine.computePullSinceWatermark(metadata.lastRemoteWatermarkMillis)

        // 1. Pull remote delta in parallel (1 RTT for all 3 tables)
        val (remoteBlocks, remoteProgress, remoteLogs) = coroutineScope {
            val blocksDeferred = async { pullDeckBlocks(userId, pullSince) }
            val progressDeferred = async { pullItemProgress(userId, pullSince) }
            val logsDeferred = async { pullDailyLogs(userId, pullSince) }
            Triple(blocksDeferred.await(), progressDeferred.await(), logsDeferred.await())
        }

        // 2. Merge remote rows into local SQLite atomically using Last-Write-Wins / monotonic max
        mergeRemoteIntoLocal(
            remoteBlocks = remoteBlocks,
            remoteProgress = remoteProgress,
            remoteLogs = remoteLogs,
        )

        if (remoteBlocks.isNotEmpty()) {
            starterBlockSeedState.markChecked()
        }

        // 3. Push remaining dirty local rows in batches
        val pushedUpdatedAtValues = mutableListOf<Long>()
        pushDirtyDeckBlocks(userId, pushedUpdatedAtValues)
        pushDirtyItemProgress(userId, pushedUpdatedAtValues)
        pushDirtyDailyLogs(userId, pushedUpdatedAtValues)

        // 4. Advance watermark & save sync metadata
        val observedUpdatedAt = buildList {
            remoteBlocks.forEach { add(it.updatedAt) }
            remoteProgress.forEach { add(it.updatedAt) }
            remoteLogs.forEach { add(it.updatedAt) }
            addAll(pushedUpdatedAtValues)
        }
        val nextWatermark = SyncMergeEngine.computeNextWatermark(
            previousWatermarkMillis = metadata.lastRemoteWatermarkMillis,
            observedUpdatedAtValues = observedUpdatedAt,
        )
        val syncedAtMillis = timeProvider.nowEpochMillis()
        preferencesStore.saveSyncSuccess(
            userId = userId,
            syncedAtMillis = syncedAtMillis,
            remoteWatermarkMillis = nextWatermark,
        )

        val remainingPending = countUnsyncedRows()
        _syncState.value = SyncState(
            status = SyncStatus.SYNCED,
            lastSyncedAtMillis = syncedAtMillis,
            pendingCount = remainingPending,
            lastErrorMessage = null,
            lastErrorKind = null,
        )
        return remainingPending
    }

    private suspend fun pullDeckBlocks(userId: String, pullSince: Long): List<UserDeckBlockDto> =
        supabase.from(TABLE_DECK_BLOCKS)
            .select {
                filter {
                    eq("user_id", userId)
                    if (pullSince > 0L) {
                        gte("updated_at", pullSince)
                    }
                }
            }
            .decodeList<UserDeckBlockDto>()

    private suspend fun pullItemProgress(userId: String, pullSince: Long): List<UserItemProgressDto> =
        supabase.from(TABLE_ITEM_PROGRESS)
            .select {
                filter {
                    eq("user_id", userId)
                    if (pullSince > 0L) {
                        gte("updated_at", pullSince)
                    }
                }
            }
            .decodeList<UserItemProgressDto>()

    private suspend fun pullDailyLogs(userId: String, pullSince: Long): List<UserDailyLogDto> =
        supabase.from(TABLE_DAILY_LOGS)
            .select {
                filter {
                    eq("user_id", userId)
                    if (pullSince > 0L) {
                        gte("updated_at", pullSince)
                    }
                }
            }
            .decodeList<UserDailyLogDto>()

    private fun mergeRemoteIntoLocal(
        remoteBlocks: List<UserDeckBlockDto>,
        remoteProgress: List<UserItemProgressDto>,
        remoteLogs: List<UserDailyLogDto>,
    ) {
        if (remoteBlocks.isEmpty() && remoteProgress.isEmpty() && remoteLogs.isEmpty()) return

        database.transaction {
            remoteBlocks.forEach { remote ->
                val local = database.userDeckBlockQueries
                    .selectById(id = remote.id)
                    .executeAsOneOrNull()
                    ?.toLocalRecord()

                if (SyncMergeEngine.resolveDeckBlock(local, remote) == MergeAction.APPLY_REMOTE_AS_SYNCED) {
                    database.userDeckBlockQueries.upsert(
                        id = remote.id,
                        topic = remote.topic,
                        activityType = remote.activityType,
                        dailyTarget = remote.dailyTarget.toLong(),
                        sortOrder = remote.sortOrder.toLong(),
                        createdAt = remote.createdAt,
                        updatedAt = remote.updatedAt,
                        deletedAt = remote.deletedAt,
                        isSynced = 1L,
                        customTitle = remote.customTitle,
                        customIcon = remote.customIcon,
                    )
                }
            }

            remoteProgress.forEach { remote ->
                val local = database.userItemProgressQueries
                    .selectByKey(itemType = remote.itemType, itemId = remote.itemId)
                    .executeAsOneOrNull()
                    ?.toLocalRecord()

                if (SyncMergeEngine.resolveItemProgress(local, remote) == MergeAction.APPLY_REMOTE_AS_SYNCED) {
                    database.userItemProgressQueries.upsert(
                        itemType = remote.itemType,
                        itemId = remote.itemId,
                        status = remote.status,
                        srsStage = remote.srsStage.toLong(),
                        nextReviewAt = remote.nextReviewAt,
                        lastReviewedAt = remote.lastReviewedAt,
                        correctCount = remote.correctCount.toLong(),
                        wrongCount = remote.wrongCount.toLong(),
                        updatedAt = remote.updatedAt,
                        isSynced = 1L,
                    )
                }
            }

            remoteLogs.forEach { remote ->
                val local = database.userDailyLogQueries
                    .selectByBlockAndDate(blockId = remote.blockId, logDate = remote.logDate)
                    .executeAsOneOrNull()
                    ?.toLocalRecord()

                val mergeResult = SyncMergeEngine.resolveDailyLog(local, remote)
                when (mergeResult.action) {
                    MergeAction.APPLY_REMOTE_AS_SYNCED -> {
                        database.userDailyLogQueries.upsert(
                            blockId = remote.blockId,
                            logDate = remote.logDate,
                            completedCount = mergeResult.mergedCount.toLong(),
                            updatedAt = mergeResult.mergedUpdatedAt,
                            isSynced = 1L,
                        )
                    }
                    MergeAction.APPLY_MERGED_AS_DIRTY -> {
                        database.userDailyLogQueries.upsert(
                            blockId = remote.blockId,
                            logDate = remote.logDate,
                            completedCount = mergeResult.mergedCount.toLong(),
                            updatedAt = mergeResult.mergedUpdatedAt,
                            isSynced = 0L,
                        )
                    }
                    MergeAction.KEEP_LOCAL -> Unit
                }
            }
        }
    }

    private suspend fun pushDirtyDeckBlocks(userId: String, pushedUpdatedAtSink: MutableList<Long>) {
        val dirtyRows = database.userDeckBlockQueries.selectUnsynced().executeAsList()
        if (dirtyRows.isEmpty()) return

        dirtyRows.chunked(PUSH_BATCH_SIZE).forEach { batch ->
            val dtos = batch.map { row ->
                UserDeckBlockDto(
                    userId = userId,
                    id = row.id,
                    topic = row.topic,
                    activityType = row.activity_type,
                    dailyTarget = row.daily_target.toInt(),
                    sortOrder = row.sort_order.toInt(),
                    createdAt = row.created_at,
                    updatedAt = row.updated_at,
                    deletedAt = row.deleted_at,
                    customTitle = row.custom_title,
                    customIcon = row.custom_icon,
                )
            }
            supabase.from(TABLE_DECK_BLOCKS).upsert(dtos) {
                onConflict = "user_id,id"
            }
            database.transaction {
                batch.forEach { row ->
                    database.userDeckBlockQueries.markSynced(
                        id = row.id,
                        updatedAt = row.updated_at,
                    )
                    pushedUpdatedAtSink.add(row.updated_at)
                }
            }
        }
    }

    private suspend fun pushDirtyItemProgress(userId: String, pushedUpdatedAtSink: MutableList<Long>) {
        val dirtyRows = database.userItemProgressQueries.selectUnsynced().executeAsList()
        if (dirtyRows.isEmpty()) return

        dirtyRows.chunked(PUSH_BATCH_SIZE).forEach { batch ->
            val dtos = batch.map { row ->
                UserItemProgressDto(
                    userId = userId,
                    itemType = row.item_type,
                    itemId = row.item_id,
                    status = row.status,
                    srsStage = row.srs_stage.toInt(),
                    nextReviewAt = row.next_review_at,
                    lastReviewedAt = row.last_reviewed_at,
                    correctCount = row.correct_count.toInt(),
                    wrongCount = row.wrong_count.toInt(),
                    updatedAt = row.updated_at,
                )
            }
            supabase.from(TABLE_ITEM_PROGRESS).upsert(dtos) {
                onConflict = "user_id,item_type,item_id"
            }
            database.transaction {
                batch.forEach { row ->
                    database.userItemProgressQueries.markSynced(
                        itemType = row.item_type,
                        itemId = row.item_id,
                        updatedAt = row.updated_at,
                    )
                    pushedUpdatedAtSink.add(row.updated_at)
                }
            }
        }
    }

    private suspend fun pushDirtyDailyLogs(userId: String, pushedUpdatedAtSink: MutableList<Long>) {
        val dirtyRows = database.userDailyLogQueries.selectUnsynced().executeAsList()
        if (dirtyRows.isEmpty()) return

        dirtyRows.chunked(PUSH_BATCH_SIZE).forEach { batch ->
            val dtos = batch.map { row ->
                UserDailyLogDto(
                    userId = userId,
                    blockId = row.block_id,
                    logDate = row.log_date,
                    completedCount = row.completed_count.toInt(),
                    updatedAt = row.updated_at,
                )
            }
            supabase.from(TABLE_DAILY_LOGS).upsert(dtos) {
                onConflict = "user_id,block_id,log_date"
            }
            database.transaction {
                batch.forEach { row ->
                    database.userDailyLogQueries.markSynced(
                        blockId = row.block_id,
                        logDate = row.log_date,
                        updatedAt = row.updated_at,
                    )
                    pushedUpdatedAtSink.add(row.updated_at)
                }
            }
        }
    }

    private suspend fun refreshPendingCount() {
        val count = withContext(Dispatchers.IO) { countUnsyncedRows() }
        _syncState.update { it.copy(pendingCount = count) }
    }

    private fun countUnsyncedRows(): Int =
        database.userDeckBlockQueries.selectUnsynced().executeAsList().size +
            database.userItemProgressQueries.selectUnsynced().executeAsList().size +
            database.userDailyLogQueries.selectUnsynced().executeAsList().size

    private fun classifySyncError(error: Exception): SyncErrorKind {
        val raw = buildString {
            append(error::class.simpleName.orEmpty())
            append(' ')
            append(error.message.orEmpty())
        }
        return when {
            raw.contains("42P01", ignoreCase = true) ||
                raw.contains("Could not find the table", ignoreCase = true) ->
                SyncErrorKind.TABLES_NOT_SETUP
            raw.contains("42703", ignoreCase = true) ||
                raw.contains("PGRST204", ignoreCase = true) ||
                raw.contains("MissingField", ignoreCase = true) ||
                raw.contains("is required for type", ignoreCase = true) ||
                (raw.contains("column", ignoreCase = true) && raw.contains("does not exist", ignoreCase = true)) ||
                (raw.contains("column", ignoreCase = true) && raw.contains("Could not find", ignoreCase = true)) ->
                SyncErrorKind.SCHEMA_OUT_OF_DATE
            raw.contains("JWT", ignoreCase = true) ||
                raw.contains("401", ignoreCase = true) ||
                raw.contains("Unauthorized", ignoreCase = true) ||
                raw.contains("23503", ignoreCase = true) ||
                raw.contains("user_not_found", ignoreCase = true) ||
                raw.contains("foreign key", ignoreCase = true) ->
                SyncErrorKind.SESSION_EXPIRED
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("ConnectException", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ||
                raw.contains("offline", ignoreCase = true) ||
                raw.contains("network", ignoreCase = true) ->
                SyncErrorKind.NETWORK_UNREACHABLE
            else -> SyncErrorKind.GENERIC
        }
    }

    private fun User_deck_block.toLocalRecord(): LocalDeckBlockRecord = LocalDeckBlockRecord(
        id = id,
        topic = topic,
        activityType = activity_type,
        dailyTarget = daily_target.toInt(),
        sortOrder = sort_order.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        isSynced = is_synced == 1L,
    )

    private fun User_item_progress.toLocalRecord(): LocalItemProgressRecord = LocalItemProgressRecord(
        itemType = item_type,
        itemId = item_id,
        status = status,
        srsStage = srs_stage.toInt(),
        nextReviewAt = next_review_at,
        lastReviewedAt = last_reviewed_at,
        correctCount = correct_count.toInt(),
        wrongCount = wrong_count.toInt(),
        updatedAt = updated_at,
        isSynced = is_synced == 1L,
    )

    private fun User_daily_log.toLocalRecord(): LocalDailyLogRecord = LocalDailyLogRecord(
        blockId = block_id,
        logDate = log_date,
        completedCount = completed_count.toInt(),
        updatedAt = updated_at,
        isSynced = is_synced == 1L,
    )

    private companion object {
        const val TABLE_DECK_BLOCKS = "user_deck_blocks"
        const val TABLE_ITEM_PROGRESS = "user_item_progress"
        const val TABLE_DAILY_LOGS = "user_daily_logs"
        const val DEBOUNCE_MILLIS = 2_500L
        const val SIGN_OUT_SYNC_TIMEOUT_MILLIS = 3_000L
        const val PUSH_BATCH_SIZE = 200
        const val MAX_FOLLOW_UP_SYNCS = 2
    }
}
