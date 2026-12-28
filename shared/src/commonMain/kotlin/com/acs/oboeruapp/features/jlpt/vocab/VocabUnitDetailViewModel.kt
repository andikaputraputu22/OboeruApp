package com.acs.oboeruapp.features.jlpt.vocab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.repository.VocabRepository
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabListFilter
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabUnitDetailUiState
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VocabUnitDetailViewModel(
    private val unitId: String,
    private val vocabRepository: VocabRepository,
    private val progressRepository: ProgressRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(VocabListFilter.ALL)
    private val selectedItemId = MutableStateFlow<String?>(null)
    private val isTogglingMastery = MutableStateFlow(false)

    val uiState: StateFlow<VocabUnitDetailUiState> = combine(
        vocabRepository.observeUnit(unitId),
        vocabRepository.observeItemsByUnit(unitId),
        selectedFilter,
        studyPreferencesStore.showFurigana,
        selectedItemId,
    ) { unit, items, filter, showFurigana, activeItemId ->
        VocabUnitDetailUiState(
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
        initialValue = VocabUnitDetailUiState(),
    )

    fun onFilterSelected(filter: VocabListFilter) {
        selectedFilter.value = filter
    }

    fun onItemClick(item: VocabItemWithProgress) {
        selectedItemId.value = item.item.id
    }

    fun onDismissDetail() {
        selectedItemId.value = null
    }

    fun onPreviousItem() {
        val currentId = selectedItemId.value ?: return
        val items = uiState.value.allItems
        val currentIndex = items.indexOfFirst { it.item.id == currentId }
        if (currentIndex <= 0) return
        items.getOrNull(currentIndex - 1)?.let { prev ->
            selectedItemId.value = prev.item.id
        }
    }

    fun onNextItem() {
        val currentId = selectedItemId.value ?: return
        val items = uiState.value.allItems
        val currentIndex = items.indexOfFirst { it.item.id == currentId }
        if (currentIndex !in 0 until items.lastIndex) return
        items.getOrNull(currentIndex + 1)?.let { next ->
            selectedItemId.value = next.item.id
        }
    }

    fun onToggleFurigana() {
        viewModelScope.launch {
            studyPreferencesStore.toggleFurigana()
        }
    }

    fun onToggleMastery(itemWithProgress: VocabItemWithProgress) {
        if (!isTogglingMastery.compareAndSet(expect = false, update = true)) return
        val nextMastered = itemWithProgress.status != ProgressStatus.MASTERED
        viewModelScope.launch {
            try {
                progressRepository.setManualMastery(
                    itemType = StudyItemType.VOCAB,
                    itemId = itemWithProgress.item.id,
                    mastered = nextMastered,
                )
            } finally {
                isTogglingMastery.value = false
            }
        }
    }
}
