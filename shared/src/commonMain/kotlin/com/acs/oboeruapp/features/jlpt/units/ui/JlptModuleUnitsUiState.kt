package com.acs.oboeruapp.features.jlpt.units.ui

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointWithResult

data class JlptModuleUnitsUiState(
    val isLoading: Boolean = true,
    val level: JlptLevel = JlptLevel.N5,
    val selectedModule: JlptModuleType = JlptModuleType.VOCABULARY,
    val units: List<CurriculumUnitWithProgress> = emptyList(),
    val checkpointsByAfterUnit: Map<Int, MatomeCheckpointWithResult> = emptyMap(),
    val showFurigana: Boolean = true,
) {
    val totalMastered: Int
        get() = units.sumOf { it.masteredCount }

    val totalItems: Int
        get() = units.sumOf { it.totalCount }
}
