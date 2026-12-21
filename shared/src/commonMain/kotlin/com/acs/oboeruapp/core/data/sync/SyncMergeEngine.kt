package com.acs.oboeruapp.core.data.sync

import com.acs.oboeruapp.core.data.sync.dto.UserDailyLogDto
import com.acs.oboeruapp.core.data.sync.dto.UserDeckBlockDto
import com.acs.oboeruapp.core.data.sync.dto.UserItemProgressDto
import com.acs.oboeruapp.core.i18n.AppLanguage
import kotlinx.datetime.LocalDate

data class LocalDeckBlockRecord(
    val id: String,
    val topic: String,
    val activityType: String,
    val dailyTarget: Int,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val isSynced: Boolean,
)

data class LocalItemProgressRecord(
    val itemType: String,
    val itemId: String,
    val status: String,
    val srsStage: Int,
    val nextReviewAt: Long?,
    val lastReviewedAt: Long?,
    val correctCount: Int,
    val wrongCount: Int,
    val updatedAt: Long,
    val isSynced: Boolean,
)

data class LocalDailyLogRecord(
    val blockId: String,
    val logDate: String,
    val completedCount: Int,
    val updatedAt: Long,
    val isSynced: Boolean,
)

enum class MergeAction {
    APPLY_REMOTE_AS_SYNCED,
    APPLY_MERGED_AS_DIRTY,
    KEEP_LOCAL,
}

data class DailyLogMergeResult(
    val action: MergeAction,
    val mergedCount: Int,
    val mergedUpdatedAt: Long,
)

/**
 * Pure KMP merge & delta-cursor logic for offline-first sync.
 *
 * Strategy:
 * - `user_deck_block` & `user_item_progress`: Last-Write-Wins by `updated_at`.
 *   When `remote.updatedAt >= local.updatedAt`, remote wins and is marked synced.
 *   Untouched starter blocks use sentinel `STARTER_DEFAULT_UPDATED_AT = 1L`, so any
 *   real user edit/delete from another device always wins over fresh starter seeds.
 * - `user_daily_log`: Monotonic max for `completed_count` so cross-device progress
 *   for the same day never regresses even under offline concurrent edits.
 */
object SyncMergeEngine {

    const val STARTER_DEFAULT_UPDATED_AT: Long = 1L
    const val CLOCK_SKEW_BUFFER_MILLIS: Long = 5L * 60L * 1000L // 5 minutes

    fun computePullSinceWatermark(lastRemoteWatermarkMillis: Long): Long {
        if (lastRemoteWatermarkMillis <= 0L) return 0L
        return (lastRemoteWatermarkMillis - CLOCK_SKEW_BUFFER_MILLIS).coerceAtLeast(1L)
    }

    fun computeNextWatermark(
        previousWatermarkMillis: Long,
        observedUpdatedAtValues: List<Long>,
    ): Long {
        val maxObserved = observedUpdatedAtValues.maxOrNull() ?: 0L
        return maxOf(previousWatermarkMillis, maxObserved)
    }

    fun resolveDeckBlock(
        local: LocalDeckBlockRecord?,
        remote: UserDeckBlockDto,
    ): MergeAction {
        if (local == null) return MergeAction.APPLY_REMOTE_AS_SYNCED
        return if (remote.updatedAt >= local.updatedAt) {
            MergeAction.APPLY_REMOTE_AS_SYNCED
        } else {
            MergeAction.KEEP_LOCAL
        }
    }

    fun resolveItemProgress(
        local: LocalItemProgressRecord?,
        remote: UserItemProgressDto,
    ): MergeAction {
        if (local == null) return MergeAction.APPLY_REMOTE_AS_SYNCED
        return if (remote.updatedAt >= local.updatedAt) {
            MergeAction.APPLY_REMOTE_AS_SYNCED
        } else {
            MergeAction.KEEP_LOCAL
        }
    }

    fun resolveDailyLog(
        local: LocalDailyLogRecord?,
        remote: UserDailyLogDto,
    ): DailyLogMergeResult {
        if (local == null) {
            return DailyLogMergeResult(
                action = MergeAction.APPLY_REMOTE_AS_SYNCED,
                mergedCount = remote.completedCount,
                mergedUpdatedAt = remote.updatedAt,
            )
        }

        val maxCount = maxOf(local.completedCount, remote.completedCount)
        val maxUpdatedAt = maxOf(local.updatedAt, remote.updatedAt)

        return when {
            maxCount == remote.completedCount && remote.updatedAt >= local.updatedAt -> {
                DailyLogMergeResult(
                    action = MergeAction.APPLY_REMOTE_AS_SYNCED,
                    mergedCount = remote.completedCount,
                    mergedUpdatedAt = remote.updatedAt,
                )
            }
            maxCount == local.completedCount && local.updatedAt > remote.updatedAt -> {
                DailyLogMergeResult(
                    action = MergeAction.KEEP_LOCAL,
                    mergedCount = local.completedCount,
                    mergedUpdatedAt = local.updatedAt,
                )
            }
            else -> {
                // Local had higher count with older timestamp, or remote had higher count with older timestamp:
                // merge to maxCount and keep dirty so the authoritative max propagates to remote.
                val bumpedUpdatedAt = maxOf(maxUpdatedAt, remote.updatedAt + 1L)
                DailyLogMergeResult(
                    action = MergeAction.APPLY_MERGED_AS_DIRTY,
                    mergedCount = maxCount,
                    mergedUpdatedAt = bumpedUpdatedAt,
                )
            }
        }
    }
}

object SyncTimestampFormatter {

    private val shortMonthsEn = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val shortMonthsId = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    fun formatRelative(
        lastSyncedAtMillis: Long?,
        nowEpochMillis: Long,
        lastSyncedIsoDate: String?,
        language: AppLanguage = AppLanguage.DEFAULT,
    ): String {
        if (lastSyncedAtMillis == null || lastSyncedAtMillis <= 0L) {
            return language.tr("Not synced yet", "Belum disinkronkan")
        }

        val diffMillis = (nowEpochMillis - lastSyncedAtMillis).coerceAtLeast(0L)
        val diffMinutes = diffMillis / 60_000L
        val diffHours = diffMillis / 3_600_000L

        return when {
            diffMinutes < 1L -> language.tr("Just now", "Baru saja")
            diffMinutes < 60L -> language.tr("${diffMinutes}m ago", "${diffMinutes} mnt lalu")
            diffHours < 24L -> language.tr("${diffHours}h ago", "${diffHours} jam lalu")
            else -> formatIsoDate(lastSyncedIsoDate, language)
                ?: language.tr("${diffHours / 24L}d ago", "${diffHours / 24L} hari lalu")
        }
    }

    private fun formatIsoDate(isoDate: String?, language: AppLanguage): String? {
        if (isoDate.isNullOrBlank()) return null
        val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return null
        val parts = parsed.toString().split("-")
        val monthIdx = ((parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)) - 1
        val dayNum = (parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 31)
        val months = if (language == AppLanguage.INDONESIAN) shortMonthsId else shortMonthsEn
        return "$dayNum ${months[monthIdx]}"
    }
}
