package com.acs.oboeruapp.features.jlpt.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.acs.oboeruapp.core.data.local.N5GrammarSeeder
import com.acs.oboeruapp.core.data.local.N5KanjiSeeder
import com.acs.oboeruapp.core.data.local.N5ReadingSeeder
import com.acs.oboeruapp.core.data.local.N5VocabSeeder
import com.acs.oboeruapp.core.domain.entitlement.EntitlementProvider
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.i18n.LocalizedContentApplier
import com.acs.oboeruapp.core.i18n.LocalizedContentStore
import com.acs.oboeruapp.db.OboeruDatabase
import com.acs.oboeruapp.features.jlpt.data.mapper.toDomain
import com.acs.oboeruapp.features.jlpt.domain.model.ActiveModuleUnit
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class JlptCurriculumRepositoryImpl(
    private val database: OboeruDatabase,
    private val n5VocabSeeder: N5VocabSeeder,
    private val n5KanjiSeeder: N5KanjiSeeder,
    private val n5GrammarSeeder: N5GrammarSeeder,
    private val n5ReadingSeeder: N5ReadingSeeder,
    private val entitlementProvider: EntitlementProvider,
    private val timeProvider: TimeProvider,
    private val localizedContentStore: LocalizedContentStore,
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

        val readingFlow = database.readingPassageQueries
            .selectReadingLevelMasterySummary(jlptLevel = levelCode)
            .asFlow()
            .mapToOne(Dispatchers.IO)

        return combine(
            unitsFlow,
            vocabFlow,
            kanjiFlow,
            grammarFlow,
            readingFlow,
        ) { units, vocabSummary, kanjiSummary, grammarSummary, readingSummary ->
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
                JlptModuleSummary(
                    level = level,
                    moduleType = JlptModuleType.READING,
                    masteredCount = (readingSummary.mastered_count ?: 0L).toInt(),
                    learningCount = (readingSummary.learning_count ?: 0L).toInt(),
                    totalCount = readingSummary.total_count.toInt(),
                    unitCount = unitCountByModule[JlptModuleType.READING] ?: 0,
                ),
            )
        }.onStart {
            if (level == JlptLevel.N5) {
                n5VocabSeeder.ensureSeeded()
                n5KanjiSeeder.ensureSeeded()
                n5GrammarSeeder.ensureSeeded()
                n5ReadingSeeder.ensureSeeded()
            }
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

            JlptModuleType.READING -> database.readingPassageQueries
                .selectReadingUnitMasteryByLevel(jlptLevel = levelCode)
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

            JlptModuleType.LISTENING -> flowOf(emptyMap())
        }

        return combine(
            unitsFlow,
            progressByUnitFlow,
            entitlementProvider.isPro,
            localizedContentStore.currentBundle,
        ) { units, masteryMap, isPro, bundle ->
            units.map { entity ->
                val domainUnit = LocalizedContentApplier.applyToUnit(entity.toDomain(), bundle)
                val progress = masteryMap[domainUnit.id]
                CurriculumUnitWithProgress(
                    unit = domainUnit,
                    masteredCount = progress?.masteredCount ?: 0,
                    learningCount = progress?.learningCount ?: 0,
                    actualItemCount = progress?.totalCount ?: domainUnit.itemCount,
                    isUnlocked = domainUnit.isFree || isPro,
                )
            }
        }.onStart {
            if (level == JlptLevel.N5) {
                when (moduleType) {
                    JlptModuleType.VOCABULARY -> n5VocabSeeder.ensureSeeded()
                    JlptModuleType.KANJI -> n5KanjiSeeder.ensureSeeded()
                    JlptModuleType.GRAMMAR -> n5GrammarSeeder.ensureSeeded()
                    JlptModuleType.READING -> n5ReadingSeeder.ensureSeeded()
                    else -> Unit
                }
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

    override fun observeActiveModuleUnits(level: JlptLevel): Flow<Map<JlptModuleType, ActiveModuleUnit>> =
        combine(
            observeUnitsWithProgress(level, JlptModuleType.VOCABULARY),
            observeUnitsWithProgress(level, JlptModuleType.KANJI),
            observeUnitsWithProgress(level, JlptModuleType.GRAMMAR),
            observeUnitsWithProgress(level, JlptModuleType.READING),
        ) { vocabUnits, kanjiUnits, grammarUnits, readingUnits ->
            buildMap {
                resolveActiveUnit(vocabUnits)?.let { put(JlptModuleType.VOCABULARY, it) }
                resolveActiveUnit(kanjiUnits)?.let { put(JlptModuleType.KANJI, it) }
                resolveActiveUnit(grammarUnits)?.let { put(JlptModuleType.GRAMMAR, it) }
                resolveActiveUnit(readingUnits)?.let { put(JlptModuleType.READING, it) }
            }
        }.distinctUntilChanged()

    override suspend fun resolveNextPracticeUnitId(
        level: JlptLevel,
        moduleType: JlptModuleType,
    ): String? {
        val units = observeUnitsWithProgress(level, moduleType).first()
        return resolveActiveUnit(units)?.unit?.id
    }

    private fun resolveActiveUnit(units: List<CurriculumUnitWithProgress>): ActiveModuleUnit? {
        val unlocked = units.filter { it.isUnlocked }
        if (unlocked.isEmpty()) return null
        val nextIncomplete = unlocked.firstOrNull { !it.isCompleted }
        return if (nextIncomplete != null) {
            ActiveModuleUnit(unit = nextIncomplete.unit, allUnitsCompleted = false)
        } else {
            unlocked.firstOrNull()?.let { first ->
                ActiveModuleUnit(unit = first.unit, allUnitsCompleted = true)
            }
        }
    }

    private data class UnitMasteryRow(
        val totalCount: Int,
        val masteredCount: Int,
        val learningCount: Int,
    )
}
