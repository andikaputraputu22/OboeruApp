package com.acs.oboeruapp.features.jlpt.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.ActiveModuleUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import kotlinx.coroutines.flow.Flow

interface JlptCurriculumRepository {
    fun observeModuleSummaries(level: JlptLevel): Flow<List<JlptModuleSummary>>

    fun observeUnitsWithProgress(
        level: JlptLevel,
        moduleType: JlptModuleType,
    ): Flow<List<CurriculumUnitWithProgress>>

    fun observeDueReviewCount(level: JlptLevel): Flow<Int>

    fun observeActiveModuleUnits(level: JlptLevel): Flow<Map<JlptModuleType, ActiveModuleUnit>>

    suspend fun resolveNextPracticeUnitId(
        level: JlptLevel,
        moduleType: JlptModuleType,
    ): String?
}
