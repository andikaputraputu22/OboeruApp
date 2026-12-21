package com.acs.oboeruapp.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import com.acs.oboeruapp.core.data.local.ThemePreferencesStore
import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.data.sync.SyncTimestampFormatter
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.domain.time.TimeProvider
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.profile.ui.ProfileUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val syncManager: SyncManager,
    private val themePreferencesStore: ThemePreferencesStore,
    private val languagePreferencesStore: LanguagePreferencesStore,
    private val studyReminderController: StudyReminderController,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val isSigningOut = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val clockRefreshTick = MutableStateFlow(0L)
    private var languageUpdateJob: Job? = null

    private val localControlsFlow = combine(
        themePreferencesStore.themeMode,
        languagePreferencesStore.language,
        isSigningOut,
        errorMessage,
        clockRefreshTick,
    ) { themeMode, appLanguage, signingOut, error, tick ->
        LocalControlsState(
            themeMode = themeMode,
            appLanguage = appLanguage,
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
        val language = controls.appLanguage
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
            language = language,
        )

        val rowTrailing = when {
            syncState.status == SyncStatus.SYNCING -> language.tr("Syncing...", "Menyinkronkan...")
            syncState.status == SyncStatus.ERROR -> language.tr("Retry", "Coba lagi")
            syncState.pendingCount > 0 -> language.tr(
                "${syncState.pendingCount} pending",
                "${syncState.pendingCount} tertunda",
            )
            syncState.lastSyncedAtMillis != null -> lastSyncedLabel
            else -> language.tr("Sync", "Sinkron")
        }

        ProfileUiState(
            userName = resolvedName,
            userEmail = user?.email.orEmpty(),
            photoUrl = user?.photoUrl,
            isAuthenticated = user != null,
            isSigningOut = controls.isSigningOut,
            errorMessage = controls.errorMessage,
            themeMode = controls.themeMode,
            appLanguage = language,
            syncStatus = syncState.status,
            lastSyncedLabel = lastSyncedLabel,
            syncRowTrailingText = rowTrailing,
            pendingSyncCount = syncState.pendingCount,
            syncErrorKind = syncState.lastErrorKind,
            syncErrorMessage = syncState.lastErrorMessage,
            reminderConfig = reminder.config,
            reminderPermissionState = reminder.permissionState,
            isUpdatingReminder = reminder.isUpdating,
            reminderError = reminder.error,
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

    fun onLanguageSelected(language: AppLanguage) {
        val previousJob = languageUpdateJob
        languageUpdateJob = viewModelScope.launch {
            previousJob?.cancelAndJoin()
            withContext(NonCancellable) {
                languagePreferencesStore.setLanguage(language)
                studyReminderController.rescheduleForLanguageChange()
            }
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
                        val fallback = languagePreferencesStore.getCurrentLanguage().tr(
                            "Failed to log out.",
                            "Gagal keluar dari akun.",
                        )
                        errorMessage.value = throwable.message ?: fallback
                    }
            } finally {
                isSigningOut.value = false
            }
        }
    }

    private data class LocalControlsState(
        val themeMode: ThemeMode,
        val appLanguage: AppLanguage,
        val isSigningOut: Boolean,
        val errorMessage: String?,
        val clockTick: Long,
    )
}
