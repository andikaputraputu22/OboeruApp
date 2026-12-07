package com.acs.oboeruapp.features.jlpt.vocab.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import kotlinx.coroutines.flow.Flow

interface VocabRepository {
    suspend fun ensureSeeded()

    fun observeUnit(unitId: String): Flow<CurriculumUnit?>

    fun observeItemsByUnit(unitId: String): Flow<List<VocabItemWithProgress>>

    suspend fun getItemsByUnit(unitId: String): List<VocabItemWithProgress>
}
