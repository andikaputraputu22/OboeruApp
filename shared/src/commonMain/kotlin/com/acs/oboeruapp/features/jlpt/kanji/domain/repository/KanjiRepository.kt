package com.acs.oboeruapp.features.jlpt.kanji.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import kotlinx.coroutines.flow.Flow

interface KanjiRepository {
    suspend fun ensureSeeded()

    fun observeUnit(unitId: String): Flow<CurriculumUnit?>

    fun observeItemsByUnit(unitId: String): Flow<List<KanjiItemWithProgress>>

    suspend fun getItemsByUnit(unitId: String): List<KanjiItemWithProgress>
}
