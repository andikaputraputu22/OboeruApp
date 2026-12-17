package com.acs.oboeruapp.features.profile.ui

import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.notification.NotificationPermissionState
import com.acs.oboeruapp.core.notification.StudyReminderConfig

data class ProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val photoUrl: String? = null,
    val isAuthenticated: Boolean = false,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val lastSyncedLabel: String = "Not synced yet",
    val syncRowTrailingText: String = "Sync",
    val pendingSyncCount: Int = 0,
    val syncErrorMessage: String? = null,
    val reminderConfig: StudyReminderConfig = StudyReminderConfig(),
    val reminderPermissionState: NotificationPermissionState = NotificationPermissionState.NOT_DETERMINED,
    val isUpdatingReminder: Boolean = false,
    val reminderErrorMessage: String? = null,
    val reminderDeniedAttentionTick: Int = 0,
) {
    val isSyncing: Boolean
        get() = syncStatus == SyncStatus.SYNCING

    val reminderRowTrailingText: String
        get() = reminderConfig.summaryLabel
}
