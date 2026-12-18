package com.acs.oboeruapp.core.data.sync.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Note: Nullable columns intentionally omit default values so kotlinx.serialization
 * always explicitly encodes `null` during Supabase upserts (e.g., clearing `next_review_at`
 * or `deleted_at` on the remote row).
 */
@Serializable
data class UserDeckBlockDto(
    @SerialName("user_id") val userId: String,
    @SerialName("id") val id: String,
    @SerialName("topic") val topic: String,
    @SerialName("activity_type") val activityType: String,
    @SerialName("daily_target") val dailyTarget: Int,
    @SerialName("sort_order") val sortOrder: Int,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long?,
    @SerialName("custom_title") val customTitle: String?,
    @SerialName("custom_icon") val customIcon: String?,
)

@Serializable
data class UserItemProgressDto(
    @SerialName("user_id") val userId: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("status") val status: String,
    @SerialName("srs_stage") val srsStage: Int,
    @SerialName("next_review_at") val nextReviewAt: Long?,
    @SerialName("last_reviewed_at") val lastReviewedAt: Long?,
    @SerialName("correct_count") val correctCount: Int,
    @SerialName("wrong_count") val wrongCount: Int,
    @SerialName("updated_at") val updatedAt: Long,
)

@Serializable
data class UserDailyLogDto(
    @SerialName("user_id") val userId: String,
    @SerialName("block_id") val blockId: String,
    @SerialName("log_date") val logDate: String,
    @SerialName("completed_count") val completedCount: Int,
    @SerialName("updated_at") val updatedAt: Long,
)
