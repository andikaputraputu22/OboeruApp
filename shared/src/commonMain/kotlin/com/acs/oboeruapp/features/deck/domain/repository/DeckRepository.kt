package com.acs.oboeruapp.features.deck.domain.repository

import com.acs.oboeruapp.features.deck.domain.model.BlockOptionSpec
import com.acs.oboeruapp.features.deck.domain.model.DailyActivityRecord
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import kotlinx.coroutines.flow.Flow

interface DeckRepository {
    suspend fun ensureStarterBlocks()
    fun observeActiveBlocks(): Flow<List<UserDeckBlock>>
    fun observeDailyStreak(): Flow<Int>
    fun observeDailyActivity(): Flow<List<DailyActivityRecord>>
    suspend fun addBlock(
        topic: DeckTopic,
        activityType: DeckActivityType,
        dailyTarget: Int = activityType.defaultDailyTarget,
    ): Boolean
    suspend fun addBlocks(blocks: List<BlockOptionSpec>): Int
    suspend fun updateBlock(
        blockId: String,
        dailyTarget: Int,
        customTitle: String?,
        customIcon: String?,
    )
    suspend fun reorderBlocks(orderedBlockIds: List<String>)
    suspend fun removeBlock(blockId: String)
    suspend fun incrementDailyLog(blockId: String, delta: Int = 1)
    suspend fun incrementDailyActivity(
        topic: DeckTopic,
        activityType: DeckActivityType,
        blockId: String? = null,
        delta: Int = 1,
    )
}
