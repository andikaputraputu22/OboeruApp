package com.acs.oboeruapp.features.jlpt.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingUnitSection
import com.acs.oboeruapp.features.jlpt.reading.domain.repository.ReadingRepository
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingListFilter
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingUnitsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReadingUnitsViewModel(
    private val level: JlptLevel,
    private val curriculumRepository: JlptCurriculumRepository,
    private val readingRepository: ReadingRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(ReadingListFilter.ALL)
    private val previewPassageId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ReadingUnitsUiState> = combine(
        curriculumRepository.observeUnitsWithProgress(
            level = level,
            moduleType = JlptModuleType.READING,
        ),
        readingRepository.observePassagesByLevel(level = level),
        selectedFilter,
        studyPreferencesStore.showFurigana,
        previewPassageId,
    ) { units, passages, filter, showFurigana, activePreviewId ->
        val passagesByUnit = passages.groupBy { it.passage.unitId }
        val sections = units.map { unitWithProgress ->
            ReadingUnitSection(
                unitWithProgress = unitWithProgress,
                passages = passagesByUnit[unitWithProgress.unit.id].orEmpty(),
            )
        }
        ReadingUnitsUiState(
            isLoading = false,
            level = level,
            sections = sections,
            selectedFilter = filter,
            showFurigana = showFurigana,
            previewPassageId = activePreviewId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReadingUnitsUiState(level = level),
    )

    fun onFilterSelected(filter: ReadingListFilter) {
        selectedFilter.value = filter
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onPassagePreview(passageId: String) {
        previewPassageId.value = passageId
    }

    fun onDismissPreview() {
        previewPassageId.value = null
    }
}
