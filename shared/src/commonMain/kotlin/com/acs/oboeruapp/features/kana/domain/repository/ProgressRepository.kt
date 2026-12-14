package com.acs.oboeruapp.features.kana.domain.repository

import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.PracticeAccuracyTotals
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import kotlinx.coroutines.flow.Flow

interface ProgressRepository {
    fun observeDueReviewCount(): Flow<Int>
    fun observeDueReviewCount(itemType: StudyItemType): Flow<Int>
    fun observeScheduledReviewTimestamps(): Flow<List<Long>>
    fun observePracticeTotals(): Flow<PracticeAccuracyTotals>
    suspend fun getDueKanaItems(): List<KanaItemWithProgress>
    suspend fun getDueReviewCards(): List<ReviewCard>
    suspend fun recordReview(itemType: StudyItemType, itemId: String, rating: SrsRating)
    suspend fun setManualMastery(itemType: StudyItemType, itemId: String, mastered: Boolean)
    suspend fun recordReadingQuizResult(
        passageId: String,
        passed: Boolean,
        correctDelta: Int,
        wrongDelta: Int,
    )
    suspend fun setReadingCompleted(
        passageId: String,
        completed: Boolean,
    )
}
