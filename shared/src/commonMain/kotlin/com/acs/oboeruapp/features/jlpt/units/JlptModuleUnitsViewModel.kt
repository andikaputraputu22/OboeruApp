package com.acs.oboeruapp.features.jlpt.units

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointWithResult
import com.acs.oboeruapp.features.jlpt.matome.domain.repository.MatomeRepository
import com.acs.oboeruapp.features.jlpt.units.ui.JlptModuleUnitsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class JlptModuleUnitsViewModel(
    private val level: JlptLevel,
    initialModule: JlptModuleType,
    private val curriculumRepository: JlptCurriculumRepository,
    private val matomeRepository: MatomeRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val selectedModule = MutableStateFlow(
        if (initialModule.isCoreStudyModule) initialModule else JlptModuleType.VOCABULARY
    )

    private val unitsFlow = selectedModule.flatMapLatest { module ->
        curriculumRepository.observeUnitsWithProgress(
            level = level,
            moduleType = module,
        )
    }

    private val matomeResultsFlow = selectedModule.flatMapLatest { module ->
        matomeRepository.observeResultsByLevelAndModule(
            level = level,
            moduleCode = module.name,
        )
    }

    val uiState: StateFlow<JlptModuleUnitsUiState> = combine(
        selectedModule,
        unitsFlow,
        matomeResultsFlow,
        studyPreferencesStore.showFurigana,
    ) { module, units, resultsById, showFurigana ->
        val moduleUnits = units.filter { it.unit.moduleType == module }
        val unitsById = moduleUnits.associateBy { it.unit.id }
        val checkpointsByAfterUnit = MatomeCheckpointCatalog
            .checkpointsFor(level = level, moduleType = module)
            .associate { spec ->
                val coveredUnits = spec.unitIds.mapNotNull { unitsById[it] }
                val unlocked = coveredUnits.isNotEmpty() && coveredUnits.all { it.isUnlocked }
                spec.afterUnitNumber to MatomeCheckpointWithResult(
                    spec = spec,
                    result = resultsById[spec.id],
                    isUnlocked = unlocked,
                )
            }

        JlptModuleUnitsUiState(
            isLoading = false,
            level = level,
            selectedModule = module,
            units = moduleUnits,
            checkpointsByAfterUnit = checkpointsByAfterUnit,
            showFurigana = showFurigana,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JlptModuleUnitsUiState(
            level = level,
            selectedModule = selectedModule.value,
        ),
    )

    fun onModuleSelected(module: JlptModuleType) {
        if (!module.isCoreStudyModule || selectedModule.value == module) return
        selectedModule.value = module
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }
}
