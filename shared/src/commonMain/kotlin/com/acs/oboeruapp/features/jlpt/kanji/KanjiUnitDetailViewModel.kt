package com.acs.oboeruapp.features.jlpt.kanji

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.StudyPreferencesStore
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.repository.KanjiRepository
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiListFilter
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiUnitDetailUiState
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import com.acs.oboeruapp.features.kana.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KanjiUnitDetailViewModel(
    private val unitId: String,
    private val kanjiRepository: KanjiRepository,
    private val progressRepository: ProgressRepository,
    private val studyPreferencesStore: StudyPreferencesStore,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(KanjiListFilter.ALL)
    private val selectedItemId = MutableStateFlow<String?>(null)
    private val isTogglingMastery = MutableStateFlow(false)

    val uiState: StateFlow<KanjiUnitDetailUiState> = combine(
        kanjiRepository.observeUnit(unitId),
        kanjiRepository.observeItemsByUnit(unitId),
        selectedFilter,
        studyPreferencesStore.showFurigana,
        selectedItemId,
    ) { unit, items, filter, showFurigana, activeItemId ->
        KanjiUnitDetailUiState(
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
        initialValue = KanjiUnitDetailUiState(),
    )

    fun onFilterSelected(filter: KanjiListFilter) {
        selectedFilter.value = filter
    }

    fun onItemClick(item: KanjiItemWithProgress) {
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

    fun onToggleMastery(itemWithProgress: KanjiItemWithProgress) {
        if (!isTogglingMastery.compareAndSet(expect = false, update = true)) return
        val nextMastered = itemWithProgress.status != ProgressStatus.MASTERED
        viewModelScope.launch {
            try {
                progressRepository.setManualMastery(
                    itemType = StudyItemType.KANJI,
                    itemId = itemWithProgress.item.id,
                    mastered = nextMastered,
                )
            } finally {
                isTogglingMastery.value = false
            }
        }
    }
}
