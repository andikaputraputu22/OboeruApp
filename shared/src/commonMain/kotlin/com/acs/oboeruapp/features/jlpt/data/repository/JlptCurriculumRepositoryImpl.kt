package com.acs.oboeruapp.features.jlpt.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.acs.oboeruapp.core.domain.entitlement.EntitlementProvider
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.db.Curriculum_unit
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class JlptCurriculumRepositoryImpl(
    private val database: OboeruDatabase,
    private val entitlementProvider: EntitlementProvider,
    private val timeProvider: TimeProvider,
) : JlptCurriculumRepository {

    override fun observeModuleSummaries(level: JlptLevel): Flow<List<JlptModuleSummary>> {
        val levelCode = level.code
        val unitsFlow = database.curriculumUnitQueries
            .selectByLevel(jlptLevel = levelCode)
            .asFlow()
            .mapToList(Dispatchers.IO)

        val vocabFlow = database.vocabItemQueries
            .selectVocabLevelMasterySummary(jlptLevel = levelCode)
            .asFlow()
            .mapToOne(Dispatchers.IO)

        val kanjiFlow = database.kanjiItemQueries
            .selectKanjiLevelMasterySummary(jlptLevel = levelCode)
            .asFlow()
            .mapToOne(Dispatchers.IO)

        val grammarFlow = database.grammarItemQueries
            .selectGrammarLevelMasterySummary(jlptLevel = levelCode)
            .asFlow()
            .mapToOne(Dispatchers.IO)

        return combine(
            unitsFlow,
            vocabFlow,
            kanjiFlow,
            grammarFlow,
        ) { units, vocabSummary, kanjiSummary, grammarSummary ->
            val unitCountByModule = units.groupingBy { JlptModuleType.fromString(it.module_type) }.eachCount()

            listOf(
                JlptModuleSummary(
                    level = level,
                    moduleType = JlptModuleType.VOCABULARY,
                    masteredCount = (vocabSummary.mastered_count ?: 0L).toInt(),
                    learningCount = (vocabSummary.learning_count ?: 0L).toInt(),
                    totalCount = vocabSummary.total_count.toInt(),
                    unitCount = unitCountByModule[JlptModuleType.VOCABULARY] ?: 0,
                ),
                JlptModuleSummary(
                    level = level,
                    moduleType = JlptModuleType.KANJI,
                    masteredCount = (kanjiSummary.mastered_count ?: 0L).toInt(),
                    learningCount = (kanjiSummary.learning_count ?: 0L).toInt(),
                    totalCount = kanjiSummary.total_count.toInt(),
                    unitCount = unitCountByModule[JlptModuleType.KANJI] ?: 0,
                ),
                JlptModuleSummary(
                    level = level,
                    moduleType = JlptModuleType.GRAMMAR,
                    masteredCount = (grammarSummary.mastered_count ?: 0L).toInt(),
                    learningCount = (grammarSummary.learning_count ?: 0L).toInt(),
                    totalCount = grammarSummary.total_count.toInt(),
                    unitCount = unitCountByModule[JlptModuleType.GRAMMAR] ?: 0,
                ),
            )
        }
    }

    override fun observeUnitsWithProgress(
        level: JlptLevel,
        moduleType: JlptModuleType,
    ): Flow<List<CurriculumUnitWithProgress>> {
        val levelCode = level.code
        val unitsFlow = database.curriculumUnitQueries
            .selectByLevelAndModule(
                jlptLevel = levelCode,
                moduleType = moduleType.name,
            )
            .asFlow()
            .mapToList(Dispatchers.IO)

        val progressByUnitFlow: Flow<Map<String, UnitMasteryRow>> = when (moduleType) {
            JlptModuleType.VOCABULARY -> database.vocabItemQueries
                .selectVocabUnitMasteryByLevel(jlptLevel = levelCode)
                .asFlow()
                .mapToList(Dispatchers.IO)
                .map { rows ->
                    rows.associate { row ->
                        row.unit_id to UnitMasteryRow(
                            totalCount = row.total_count.toInt(),
                            masteredCount = row.mastered_count.toInt(),
                            learningCount = row.learning_count.toInt(),
                        )
                    }
                }

            JlptModuleType.KANJI -> database.kanjiItemQueries
                .selectKanjiUnitMasteryByLevel(jlptLevel = levelCode)
                .asFlow()
                .mapToList(Dispatchers.IO)
                .map { rows ->
                    rows.associate { row ->
                        row.unit_id to UnitMasteryRow(
                            totalCount = row.total_count.toInt(),
                            masteredCount = row.mastered_count.toInt(),
                            learningCount = row.learning_count.toInt(),
                        )
                    }
                }

            JlptModuleType.GRAMMAR -> database.grammarItemQueries
                .selectGrammarUnitMasteryByLevel(jlptLevel = levelCode)
                .asFlow()
                .mapToList(Dispatchers.IO)
                .map { rows ->
                    rows.associate { row ->
                        row.unit_id to UnitMasteryRow(
                            totalCount = row.total_count.toInt(),
                            masteredCount = row.mastered_count.toInt(),
                            learningCount = row.learning_count.toInt(),
                        )
                    }
                }

            JlptModuleType.READING,
            JlptModuleType.LISTENING -> flowOf(emptyMap())
        }

        return combine(
            unitsFlow,
            progressByUnitFlow,
            entitlementProvider.isPro,
        ) { units, masteryMap, isPro ->
            units.map { entity ->
                val domainUnit = entity.toDomain()
                val progress = masteryMap[domainUnit.id]
                CurriculumUnitWithProgress(
                    unit = domainUnit,
                    masteredCount = progress?.masteredCount ?: 0,
                    learningCount = progress?.learningCount ?: 0,
                    actualItemCount = progress?.totalCount ?: domainUnit.itemCount,
                    isUnlocked = domainUnit.isFree || isPro,
                )
            }
        }
    }

    override fun observeDueReviewCount(level: JlptLevel): Flow<Int> =
        database.curriculumUnitQueries
            .selectScheduledJlptReviewTimestampsByLevel(jlptLevel = level.code)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { timestamps ->
                val now = timeProvider.nowEpochMillis()
                timestamps.count { it <= now }
            }
            .distinctUntilChanged()

    private fun Curriculum_unit.toDomain(): CurriculumUnit = CurriculumUnit(
        id = id,
        level = JlptLevel.fromString(jlpt_level),
        moduleType = JlptModuleType.fromString(module_type),
        unitNumber = unit_number.toInt(),
        title = title,
        subtitle = subtitle,
        itemCount = item_count.toInt(),
        isFree = is_free != 0L,
        sortOrder = sort_order.toInt(),
    )

    private data class UnitMasteryRow(
        val totalCount: Int,
        val masteredCount: Int,
        val learningCount: Int,
    )
}
