package com.acs.oboeruapp.features.profile.ui

import com.acs.oboeruapp.core.data.sync.SyncStatus

data class ProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val photoUrl: String? = null,
    val isAuthenticated: Boolean = false,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val lastSyncedLabel: String = "Not synced yet",
    val syncRowTrailingText: String = "Sync",
    val pendingSyncCount: Int = 0,
    val syncErrorMessage: String? = null,
) {
    val isSyncing: Boolean
        get() = syncStatus == SyncStatus.SYNCING
}
