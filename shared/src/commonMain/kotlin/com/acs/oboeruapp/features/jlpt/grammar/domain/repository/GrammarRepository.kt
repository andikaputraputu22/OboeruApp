package com.acs.oboeruapp.features.jlpt.grammar.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import kotlinx.coroutines.flow.Flow

interface GrammarRepository {
    suspend fun ensureSeeded()

    fun observeUnit(unitId: String): Flow<CurriculumUnit?>

    fun observeItemsByUnit(unitId: String): Flow<List<GrammarItemWithProgress>>

    suspend fun getItemsByUnit(unitId: String): List<GrammarItemWithProgress>
}
