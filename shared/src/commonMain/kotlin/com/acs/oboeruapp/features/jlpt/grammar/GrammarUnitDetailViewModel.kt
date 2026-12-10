package com.acs.oboeruapp.features.jlpt.grammar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.repository.GrammarRepository
import com.acs.oboeruapp.features.jlpt.grammar.ui.GrammarListFilter
import com.acs.oboeruapp.features.jlpt.grammar.ui.GrammarUnitDetailUiState
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GrammarUnitDetailViewModel(
    private val unitId: String,
    private val grammarRepository: GrammarRepository,
    private val progressRepository: ProgressRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(GrammarListFilter.ALL)
    private val selectedItemId = MutableStateFlow<String?>(null)
    private val isTogglingMastery = MutableStateFlow(false)

    val uiState: StateFlow<GrammarUnitDetailUiState> = combine(
        grammarRepository.observeUnit(unitId),
        grammarRepository.observeItemsByUnit(unitId),
        selectedFilter,
        studyPreferencesStore.showFurigana,
        selectedItemId,
    ) { unit, items, filter, showFurigana, activeItemId ->
        GrammarUnitDetailUiState(
            isLoading = false,
            unit = unit,
            allItems = items,
            selectedFilter = filter,
            showFurigana = showFurigana,
            selectedItemId = activeItemId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GrammarUnitDetailUiState(),
    )

    fun onFilterSelected(filter: GrammarListFilter) {
        selectedFilter.value = filter
    }

    fun onItemClick(item: GrammarItemWithProgress) {
        selectedItemId.value = item.item.id
    }

    fun onDismissDetail() {
        selectedItemId.value = null
    }

    fun onPreviousLesson() {
        val state = uiState.value
        if (!state.hasPreviousLesson) return
        val prevIndex = state.selectedIndex - 1
        state.allItems.getOrNull(prevIndex)?.let { prev ->
            selectedItemId.value = prev.item.id
        }
    }

    fun onNextLesson() {
        val state = uiState.value
        if (!state.hasNextLesson) return
        val nextIndex = state.selectedIndex + 1
        state.allItems.getOrNull(nextIndex)?.let { next ->
            selectedItemId.value = next.item.id
        }
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onToggleMastery(itemWithProgress: GrammarItemWithProgress) {
        if (!isTogglingMastery.compareAndSet(expect = false, update = true)) return
        val nextMastered = itemWithProgress.status != ProgressStatus.MASTERED
        viewModelScope.launch {
            try {
                progressRepository.setManualMastery(
                    itemType = StudyItemType.GRAMMAR,
                    itemId = itemWithProgress.item.id,
                    mastered = nextMastered,
                )
            } finally {
                isTogglingMastery.value = false
            }
        }
    }
}
