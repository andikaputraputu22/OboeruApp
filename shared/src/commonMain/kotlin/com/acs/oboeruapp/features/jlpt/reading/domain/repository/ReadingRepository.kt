package com.acs.oboeruapp.features.jlpt.reading.domain.repository

import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import kotlinx.coroutines.flow.Flow

interface ReadingRepository {
    suspend fun ensureSeeded()
    fun observePassagesByLevel(level: JlptLevel): Flow<List<ReadingPassageWithProgress>>
    fun observePassagesByUnit(unitId: String): Flow<List<ReadingPassageWithProgress>>
    fun observePassageById(passageId: String): Flow<ReadingPassageWithProgress?>
    suspend fun getPassagesByLevel(level: JlptLevel): List<ReadingPassageWithProgress>
    suspend fun getPassageById(passageId: String): ReadingPassageWithProgress?
}
