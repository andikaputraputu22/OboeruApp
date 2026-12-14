package com.acs.oboeruapp.core.data.local

import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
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
internal data class ReadingPackSeedDto(
    val packId: String,
    val jlptLevel: String,
    val moduleType: String,
    val version: Int,
    val units: List<ReadingUnitSeedDto>,
)

@Serializable
internal data class ReadingUnitSeedDto(
    val id: String,
    val unitNumber: Int,
    val title: String,
    val subtitle: String,
    val isFree: Boolean = true,
    val passages: List<ReadingPassageSeedDto>,
)

@Serializable
internal data class ReadingPassageSeedDto(
    val id: String,
    val title: String,
    val titleReading: String,
    val titleEn: String,
    val category: String,
    val readingTimeSec: Int,
    val paragraphs: List<ReadingParagraph> = emptyList(),
    val keyVocabulary: List<ReadingKeyWord> = emptyList(),
    val questions: List<ReadingQuestion> = emptyList(),
)

class N5ReadingSeeder(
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
                val existingPassageCount = database.readingPassageQueries
                    .countByLevel(jlptLevel = LEVEL_CODE)
                    .executeAsOne()

                if (
                    installedPack != null &&
                    installedPack.version >= PACK_VERSION &&
                    existingPassageCount >= EXPECTED_PASSAGE_COUNT
                ) {
                    isSeeded = true
                    return@withContext
                }

                val rawJson = Res.readBytes(ASSET_PATH).decodeToString()
                val pack = parsePack(rawJson)
                val now = timeProvider.nowEpochMillis()

                database.transaction {
                    var globalSortOrder = 0L
                    pack.units.forEachIndexed { unitIdx, unit ->
                        database.curriculumUnitQueries.insertOrReplace(
                            id = unit.id,
                            jlptLevel = pack.jlptLevel,
                            moduleType = pack.moduleType,
                            unitNumber = unit.unitNumber.toLong(),
                            title = unit.title,
                            subtitle = unit.subtitle,
                            itemCount = unit.passages.size.toLong(),
                            isFree = if (unit.isFree) 1L else 0L,
                            sortOrder = unitIdx.toLong(),
                        )

                        unit.passages.forEach { passage ->
                            database.readingPassageQueries.insertOrReplace(
                                id = passage.id,
                                jlptLevel = pack.jlptLevel,
                                unitId = unit.id,
                                title = passage.title,
                                titleReading = passage.titleReading,
                                titleEn = passage.titleEn,
                                category = passage.category,
                                readingTimeSec = passage.readingTimeSec.toLong(),
                                paragraphsJson = json.encodeToString(passage.paragraphs),
                                keyVocabJson = json.encodeToString(passage.keyVocabulary),
                                questionsJson = json.encodeToString(passage.questions),
                                sortOrder = globalSortOrder++,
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

    internal fun parsePack(rawJson: String): ReadingPackSeedDto =
        json.decodeFromString(rawJson)

    internal companion object {
        const val ASSET_PATH = "files/n5_reading_data.json"
        const val PACK_ID = "n5_reading"
        const val LEVEL_CODE = "N5"
        const val PACK_VERSION = 2L
        const val EXPECTED_PASSAGE_COUNT = 16L
    }
}
