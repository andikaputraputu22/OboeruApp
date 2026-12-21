package com.acs.oboeruapp.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.domain.time.japaneseGreetingForHour
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.repository.DeckRepository
import com.acs.oboeruapp.features.home.ui.HomeUiState
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    authRepository: AuthRepository,
    private val deckRepository: DeckRepository,
    jlptCurriculumRepository: JlptCurriculumRepository,
    private val studyReminderController: StudyReminderController,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val deckSnapshotFlow = combine(
        deckRepository.observeActiveBlocks(),
        deckRepository.observeDailyStreak(),
        deckRepository.observeDailyActivity().onStart { emit(emptyList()) },
        ::Triple,
    )

    val uiState: StateFlow<HomeUiState> = combine(
        authRepository.authState,
        deckSnapshotFlow,
        jlptCurriculumRepository.observeActiveModuleUnits(JlptLevel.N5).onStart { emit(emptyMap()) },
        studyReminderController.state,
    ) { authState, deckSnapshot, activeN5Units, reminderState ->
        val (blocks, streakDays, dailyActivity) = deckSnapshot
        val authenticatedUser = (authState as? AuthState.Authenticated)?.user
        val resolvedName = authenticatedUser?.displayName
            ?: authenticatedUser?.email?.substringBefore("@")

        val enrichedBlocks = blocks.map { block ->
            val moduleType = when (block.topic) {
                DeckTopic.N5_VOCAB -> JlptModuleType.VOCABULARY
                DeckTopic.N5_KANJI -> JlptModuleType.KANJI
                DeckTopic.N5_GRAMMAR -> JlptModuleType.GRAMMAR
                DeckTopic.N5_READING -> JlptModuleType.READING
                else -> null
            }
            val activeUnit = moduleType?.let { activeN5Units[it] }
            if (activeUnit != null) {
                block.copy(
                    activeUnitHint = activeUnit.displayLabel,
                    activeUnitShortTag = activeUnit.shortTag,
                    activeUnitNumber = activeUnit.unit.unitNumber,
                    activeUnitTitle = activeUnit.unit.title,
                    allUnitsCompleted = activeUnit.allUnitsCompleted,
                )
            } else {
                block
            }
        }

        val dailySummary = DailySummaryCalculator.calculate(
            blocks = enrichedBlocks,
            streakDays = streakDays,
            dailyActivity = dailyActivity,
            todayIsoDate = timeProvider.todayIsoDate(),
        )

        HomeUiState(
            isLoading = false,
            isAuthenticated = authenticatedUser != null,
            photoUrl = authenticatedUser?.photoUrl,
            displayName = resolvedName,
            greeting = if (authenticatedUser != null) {
                japaneseGreetingForHour(timeProvider.currentLocalHour())
            } else {
                "Welcome to"
            },
            deckBlocks = enrichedBlocks,
            dailySummary = dailySummary,
            reminder = reminderState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun updateBlock(
        blockId: String,
        dailyTarget: Int,
        customTitle: String?,
        customIcon: String?,
    ) {
        viewModelScope.launch {
            deckRepository.updateBlock(
                blockId = blockId,
                dailyTarget = dailyTarget,
                customTitle = customTitle,
                customIcon = customIcon,
            )
        }
    }

    fun reorderBlocks(orderedBlockIds: List<String>) {
        viewModelScope.launch {
            deckRepository.reorderBlocks(orderedBlockIds = orderedBlockIds)
        }
    }

    fun removeBlock(blockId: String) {
        viewModelScope.launch {
            deckRepository.removeBlock(blockId = blockId)
        }
    }

    fun refreshReminderPermission() {
        viewModelScope.launch {
            studyReminderController.refreshPermission()
        }
    }

    fun onToggleReminder(enabled: Boolean) {
        viewModelScope.launch {
            studyReminderController.setEnabled(enabled)
        }
    }

    fun onSelectReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            studyReminderController.selectTime(hour, minute)
        }
    }

    fun onDismissReminderPrompt() {
        viewModelScope.launch {
            studyReminderController.dismissHomePrompt()
        }
    }

    fun onOpenNotificationSettings() {
        studyReminderController.openNotificationSettings()
    }
}
