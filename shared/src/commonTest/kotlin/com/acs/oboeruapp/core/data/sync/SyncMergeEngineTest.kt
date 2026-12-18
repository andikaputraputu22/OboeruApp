package com.acs.oboeruapp.core.data.sync

import com.acs.oboeruapp.core.data.sync.dto.UserDailyLogDto
import com.acs.oboeruapp.core.data.sync.dto.UserDeckBlockDto
import com.acs.oboeruapp.core.data.sync.dto.UserItemProgressDto
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncMergeEngineTest {

    @Test
    fun deckBlockRemoteWinsOverUntouchedStarterBlock() {
        val localStarter = LocalDeckBlockRecord(
            id = "starter_hiragana_chart",
            topic = "HIRAGANA",
            activityType = "CHART",
            dailyTarget = 0,
            sortOrder = 0,
            createdAt = 20_000L,
            updatedAt = SyncMergeEngine.STARTER_DEFAULT_UPDATED_AT,
            deletedAt = null,
            isSynced = false,
        )
        val remoteDeleted = UserDeckBlockDto(
            userId = "u1",
            id = "starter_hiragana_chart",
            topic = "HIRAGANA",
            activityType = "CHART",
            dailyTarget = 0,
            sortOrder = 0,
            createdAt = 10_000L,
            updatedAt = 15_000L,
            deletedAt = 15_000L,
            customTitle = null,
            customIcon = null,
        )

        assertEquals(
            MergeAction.APPLY_REMOTE_AS_SYNCED,
            SyncMergeEngine.resolveDeckBlock(localStarter, remoteDeleted),
        )
    }

    @Test
    fun deckBlockKeepsLocalWhenLocalIsNewer() {
        val local = LocalDeckBlockRecord(
            id = "b1",
            topic = "HIRAGANA",
            activityType = "FLASHCARD",
            dailyTarget = 25,
            sortOrder = 1,
            createdAt = 10_000L,
            updatedAt = 30_000L,
            deletedAt = null,
            isSynced = false,
        )
        val remote = UserDeckBlockDto(
            userId = "u1",
            id = "b1",
            topic = "HIRAGANA",
            activityType = "FLASHCARD",
            dailyTarget = 15,
            sortOrder = 1,
            createdAt = 10_000L,
            updatedAt = 20_000L,
            deletedAt = null,
            customTitle = null,
            customIcon = null,
        )

        assertEquals(
            MergeAction.KEEP_LOCAL,
            SyncMergeEngine.resolveDeckBlock(local, remote),
        )
    }

    @Test
    fun itemProgressResolvesLastWriteWins() {
        val local = LocalItemProgressRecord(
            itemType = "KANA",
            itemId = "h_a",
            status = "LEARNING",
            srsStage = 1,
            nextReviewAt = 50_000L,
            lastReviewedAt = 10_000L,
            correctCount = 2,
            wrongCount = 1,
            updatedAt = 10_000L,
            isSynced = true,
        )
        val remoteNewer = UserItemProgressDto(
            userId = "u1",
            itemType = "KANA",
            itemId = "h_a",
            status = "MASTERED",
            srsStage = 3,
            nextReviewAt = 90_000L,
            lastReviewedAt = 20_000L,
            correctCount = 5,
            wrongCount = 1,
            updatedAt = 20_000L,
        )
        val remoteOlder = remoteNewer.copy(updatedAt = 5_000L)

        assertEquals(
            MergeAction.APPLY_REMOTE_AS_SYNCED,
            SyncMergeEngine.resolveItemProgress(local, remoteNewer),
        )
        assertEquals(
            MergeAction.APPLY_REMOTE_AS_SYNCED,
            SyncMergeEngine.resolveItemProgress(null, remoteNewer),
        )
        assertEquals(
            MergeAction.KEEP_LOCAL,
            SyncMergeEngine.resolveItemProgress(local, remoteOlder),
        )
    }

    @Test
    fun dailyLogPreservesMonotonicMaxUnderClockSkew() {
        // Offline device had higher count (12) with an older clock (900) than remote (count=7, updatedAt=1000)
        val localHigherOlder = LocalDailyLogRecord(
            blockId = "b1",
            logDate = "2026-12-02",
            completedCount = 12,
            updatedAt = 900L,
            isSynced = false,
        )
        val remoteLowerNewer = UserDailyLogDto(
            userId = "u1",
            blockId = "b1",
            logDate = "2026-12-02",
            completedCount = 7,
            updatedAt = 1_000L,
        )

        val result = SyncMergeEngine.resolveDailyLog(localHigherOlder, remoteLowerNewer)
        assertEquals(MergeAction.APPLY_MERGED_AS_DIRTY, result.action)
        assertEquals(12, result.mergedCount)
        assertEquals(1_001L, result.mergedUpdatedAt)
    }

    @Test
    fun dailyLogAppliesRemoteWhenRemoteHasHigherCountAndNewerTimestamp() {
        val local = LocalDailyLogRecord(
            blockId = "b1",
            logDate = "2026-12-02",
            completedCount = 5,
            updatedAt = 1_000L,
            isSynced = true,
        )
        val remote = UserDailyLogDto(
            userId = "u1",
            blockId = "b1",
            logDate = "2026-12-02",
            completedCount = 14,
            updatedAt = 2_000L,
        )

        val result = SyncMergeEngine.resolveDailyLog(local, remote)
        assertEquals(MergeAction.APPLY_REMOTE_AS_SYNCED, result.action)
        assertEquals(14, result.mergedCount)
        assertEquals(2_000L, result.mergedUpdatedAt)
    }

    @Test
    fun computesWatermarkAndClockSkewBufferCorrectly() {
        assertEquals(0L, SyncMergeEngine.computePullSinceWatermark(0L))
        assertEquals(1L, SyncMergeEngine.computePullSinceWatermark(1_000L))
        assertEquals(
            1_000_000L - SyncMergeEngine.CLOCK_SKEW_BUFFER_MILLIS,
            SyncMergeEngine.computePullSinceWatermark(1_000_000L),
        )
        assertEquals(
            50_000L,
            SyncMergeEngine.computeNextWatermark(
                previousWatermarkMillis = 20_000L,
                observedUpdatedAtValues = listOf(10_000L, 50_000L, 35_000L),
            ),
        )
        assertEquals(
            20_000L,
            SyncMergeEngine.computeNextWatermark(
                previousWatermarkMillis = 20_000L,
                observedUpdatedAtValues = emptyList(),
            ),
        )
    }

    @Test
    fun formatsRelativeSyncTimestampsCleanly() {
        val now = 1_700_000_000_000L
        assertEquals(
            "Not synced yet",
            SyncTimestampFormatter.formatRelative(null, now, null),
        )
        assertEquals(
            "Just now",
            SyncTimestampFormatter.formatRelative(now - 20_000L, now, "2026-12-02"),
        )
        assertEquals(
            "15m ago",
            SyncTimestampFormatter.formatRelative(now - 15 * 60_000L, now, "2026-12-02"),
        )
        assertEquals(
            "3h ago",
            SyncTimestampFormatter.formatRelative(now - 3 * 3_600_000L, now, "2026-12-02"),
        )
        assertEquals(
            "1 Dec",
            SyncTimestampFormatter.formatRelative(now - 30 * 3_600_000L, now, "2026-12-01"),
        )
    }
}
