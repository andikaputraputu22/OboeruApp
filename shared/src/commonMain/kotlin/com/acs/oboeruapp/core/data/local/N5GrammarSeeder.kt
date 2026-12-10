package com.acs.oboeruapp.core.data.local

import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import oboeruapp.shared.generated.resources.Res

@Serializable
internal data class GrammarPackSeedDto(
    val packId: String,
    val jlptLevel: String,
    val moduleType: String,
    val version: Int,
    val units: List<GrammarUnitSeedDto>,
)

@Serializable
internal data class GrammarUnitSeedDto(
    val id: String,
    val unitNumber: Int,
    val title: String,
    val subtitle: String,
    val isFree: Boolean = true,
    val items: List<GrammarItemSeedDto>,
)

@Serializable
internal data class GrammarItemSeedDto(
    val id: String,
    val pattern: String,
    val title: String,
    val shortMeaning: String,
    val formation: String,
    val explanation: String,
    val examples: List<GrammarExample> = emptyList(),
    val quiz: List<GrammarQuizPrompt> = emptyList(),
)

class N5GrammarSeeder(
    private val database: OboeruDatabase,
    private val timeProvider: TimeProvider,
) {
    private val seedMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var isSeeded = false

    suspend fun ensureSeeded() {
        if (isSeeded) return
        seedMutex.withLock {
            if (isSeeded) return
            withContext(Dispatchers.IO) {
                val installedPack = database.contentPackVersionQueries
                    .selectByPackId(packId = PACK_ID)
                    .executeAsOneOrNull()
                val existingItemCount = database.grammarItemQueries
                    .countByLevel(jlptLevel = LEVEL_CODE)
                    .executeAsOne()

                if (
                    installedPack != null &&
                    installedPack.version >= PACK_VERSION &&
                    existingItemCount >= EXPECTED_ITEM_COUNT
                ) {
                    isSeeded = true
                    return@withContext
                }

                val rawJson = Res.readBytes(ASSET_PATH).decodeToString()
                val pack = parsePack(rawJson)
                val now = timeProvider.nowEpochMillis()

                database.transaction {
                    pack.units.forEachIndexed { unitIdx, unit ->
                        database.curriculumUnitQueries.insertOrReplace(
                            id = unit.id,
                            jlptLevel = pack.jlptLevel,
                            moduleType = pack.moduleType,
                            unitNumber = unit.unitNumber.toLong(),
                            title = unit.title,
                            subtitle = unit.subtitle,
                            itemCount = unit.items.size.toLong(),
                            isFree = if (unit.isFree) 1L else 0L,
                            sortOrder = unitIdx.toLong(),
                        )

                        unit.items.forEachIndexed { itemIdx, item ->
                            database.grammarItemQueries.insertOrReplace(
                                id = item.id,
                                jlptLevel = pack.jlptLevel,
                                unitId = unit.id,
                                pattern = item.pattern,
                                title = item.title,
                                shortMeaning = item.shortMeaning,
                                formation = item.formation,
                                explanation = item.explanation,
                                examplesJson = json.encodeToString(item.examples),
                                quizJson = json.encodeToString(item.quiz),
                                sortOrder = itemIdx.toLong(),
                            )
                        }
                    }

                    database.contentPackVersionQueries.upsert(
                        packId = pack.packId,
                        jlptLevel = pack.jlptLevel,
                        moduleType = pack.moduleType,
                        version = pack.version.toLong(),
                        updatedAt = now,
                    )
                }

                isSeeded = true
            }
        }
    }

    internal fun parsePack(rawJson: String): GrammarPackSeedDto =
        json.decodeFromString(rawJson)

    internal companion object {
        const val ASSET_PATH = "files/n5_grammar_data.json"
        const val PACK_ID = "n5_grammar"
        const val LEVEL_CODE = "N5"
        const val PACK_VERSION = 2L
        const val EXPECTED_ITEM_COUNT = 48L
    }
}
