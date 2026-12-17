package com.acs.oboeruapp.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.ThemePreferencesStore
import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.data.sync.SyncTimestampFormatter
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.profile.ui.ProfileUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val syncManager: SyncManager,
    private val themePreferencesStore: ThemePreferencesStore,
    private val studyReminderController: StudyReminderController,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val isSigningOut = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val clockRefreshTick = MutableStateFlow(0L)

    private val localControlsFlow = combine(
        themePreferencesStore.themeMode,
        isSigningOut,
        errorMessage,
        clockRefreshTick,
    ) { themeMode, signingOut, error, tick ->
        LocalControlsState(
            themeMode = themeMode,
            isSigningOut = signingOut,
            errorMessage = error,
            clockTick = tick,
        )
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.authState,
        syncManager.syncState,
        localControlsFlow,
        studyReminderController.state,
    ) { authState, syncState, controls, reminder ->
        val user = (authState as? AuthState.Authenticated)?.user
        val resolvedName = user?.displayName
            ?: user?.email?.substringBefore("@")
            ?: "Oboeru"

        val now = timeProvider.nowEpochMillis()
        val lastSyncedIso = syncState.lastSyncedAtMillis?.let(timeProvider::epochMillisToIsoDate)
        val lastSyncedLabel = SyncTimestampFormatter.formatRelative(
            lastSyncedAtMillis = syncState.lastSyncedAtMillis,
            nowEpochMillis = now,
            lastSyncedIsoDate = lastSyncedIso,
        )

        val rowTrailing = when {
            syncState.status == SyncStatus.SYNCING -> "Syncing..."
            syncState.status == SyncStatus.ERROR -> "Retry"
            syncState.pendingCount > 0 -> "${syncState.pendingCount} pending"
            syncState.lastSyncedAtMillis != null -> lastSyncedLabel
            else -> "Sync"
        }

        ProfileUiState(
            userName = resolvedName,
            userEmail = user?.email.orEmpty(),
            photoUrl = user?.photoUrl,
            isAuthenticated = user != null,
            isSigningOut = controls.isSigningOut,
            errorMessage = controls.errorMessage,
            themeMode = controls.themeMode,
            syncStatus = syncState.status,
            lastSyncedLabel = lastSyncedLabel,
            syncRowTrailingText = rowTrailing,
            pendingSyncCount = syncState.pendingCount,
            syncErrorMessage = syncState.lastErrorMessage,
            reminderConfig = reminder.config,
            reminderPermissionState = reminder.permissionState,
            isUpdatingReminder = reminder.isUpdating,
            reminderErrorMessage = reminder.errorMessage,
            reminderDeniedAttentionTick = reminder.deniedAttentionTick,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(),
    )

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferencesStore.setThemeMode(mode)
        }
    }

    fun refreshSyncDisplay() {
        clockRefreshTick.value = timeProvider.nowEpochMillis()
    }

    fun syncNow() {
        if (syncManager.syncState.value.status == SyncStatus.SYNCING) return
        viewModelScope.launch {
            syncManager.syncNow()
            clockRefreshTick.value = timeProvider.nowEpochMillis()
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

    fun onOpenNotificationSettings() {
        studyReminderController.openNotificationSettings()
    }

    fun signOut() {
        if (isSigningOut.value) return

        viewModelScope.launch {
            isSigningOut.value = true
            errorMessage.value = null

            try {
                authRepository.signOut()
                    .onFailure { throwable ->
                        errorMessage.value = throwable.message ?: "Failed to log out."
                    }
            } finally {
                isSigningOut.value = false
            }
        }
    }

    private data class LocalControlsState(
        val themeMode: ThemeMode,
        val isSigningOut: Boolean,
        val errorMessage: String?,
        val clockTick: Long,
    )
}
