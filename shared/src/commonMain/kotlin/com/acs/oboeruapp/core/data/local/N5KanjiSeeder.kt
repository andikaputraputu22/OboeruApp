package com.acs.oboeruapp.core.data.local

import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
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
internal data class KanjiPackSeedDto(
    val packId: String,
    val jlptLevel: String,
    val moduleType: String,
    val version: Int,
    val units: List<KanjiUnitSeedDto>,
)

@Serializable
internal data class KanjiUnitSeedDto(
    val id: String,
    val unitNumber: Int,
    val title: String,
    val subtitle: String,
    val isFree: Boolean = true,
    val items: List<KanjiItemSeedDto>,
)

@Serializable
internal data class KanjiItemSeedDto(
    val id: String,
    val character: String,
    val meaning: String,
    val onyomi: String,
    val kunyomi: String,
    val strokeCount: Int,
    val radicalHint: String? = null,
    val examples: List<KanjiExample> = emptyList(),
)

class N5KanjiSeeder(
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
                val existingItemCount = database.kanjiItemQueries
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
                            database.kanjiItemQueries.insertOrReplace(
                                id = item.id,
                                jlptLevel = pack.jlptLevel,
                                unitId = unit.id,
                                character = item.character,
                                meaning = item.meaning,
                                onyomi = item.onyomi,
                                kunyomi = item.kunyomi,
                                strokeCount = item.strokeCount.toLong(),
                                radicalHint = item.radicalHint,
                                examplesJson = json.encodeToString(item.examples),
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

    internal fun parsePack(rawJson: String): KanjiPackSeedDto =
        json.decodeFromString(rawJson)

    internal companion object {
        const val ASSET_PATH = "files/n5_kanji_data.json"
        const val PACK_ID = "n5_kanji"
        const val LEVEL_CODE = "N5"
        const val PACK_VERSION = 1L
        const val EXPECTED_ITEM_COUNT = 80L
    }
}
