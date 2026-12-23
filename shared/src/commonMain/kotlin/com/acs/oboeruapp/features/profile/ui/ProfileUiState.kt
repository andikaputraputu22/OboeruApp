package com.acs.oboeruapp.features.profile.ui

import com.acs.oboeruapp.core.data.sync.SyncErrorKind
import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.notification.NotificationPermissionState
import com.acs.oboeruapp.core.notification.StudyReminderConfig
import com.acs.oboeruapp.core.notification.StudyReminderError

enum class DeleteAccountError {
    NETWORK_UNREACHABLE,
    RPC_NOT_AVAILABLE,
    GENERIC;

    fun localizedMessage(language: AppLanguage): String = when (this) {
        NETWORK_UNREACHABLE -> language.tr(
            "Couldn't reach the server. Check your internet connection and try again.",
            "Tidak dapat terhubung ke server. Periksa koneksi internetmu lalu coba lagi.",
        )
        RPC_NOT_AVAILABLE -> language.tr(
            "Account deletion service isn't ready yet. Please try again later.",
            "Layanan penghapusan akun belum tersedia. Silakan coba lagi nanti.",
        )
        GENERIC -> language.tr(
            "Couldn't delete your account right now. Please try again.",
            "Tidak dapat menghapus akunmu saat ini. Silakan coba lagi.",
        )
    }

    companion object {
        fun classify(rawMessage: String?): DeleteAccountError {
            val lower = rawMessage?.lowercase().orEmpty()
            return when {
                lower.contains("unknownhost") ||
                    lower.contains("unable to resolve host") ||
                    lower.contains("failed to connect") ||
                    lower.contains("connectexception") ||
                    lower.contains("timeout") ||
                    lower.contains("timed out") ||
                    lower.contains("offline") ||
                    lower.contains("network") ||
                    lower.contains("socket") ||
                    lower.contains("nsurlerrordomain") -> NETWORK_UNREACHABLE

                lower.contains("pgrst202") ||
                    lower.contains("delete_own_account") && lower.contains("not find") ||
                    lower.contains("function") && lower.contains("does not exist") -> RPC_NOT_AVAILABLE

                else -> GENERIC
            }
        }
    }
}

data class ProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val photoUrl: String? = null,
    val authProvider: String? = null,
    val isAuthenticated: Boolean = false,
    val isSigningOut: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val errorMessage: String? = null,
    val deleteAccountError: DeleteAccountError? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.DEFAULT,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val lastSyncedLabel: String = "Not synced yet",
    val syncRowTrailingText: String = "Sync",
    val pendingSyncCount: Int = 0,
    val syncErrorKind: SyncErrorKind? = null,
    val syncErrorMessage: String? = null,
    val reminderConfig: StudyReminderConfig = StudyReminderConfig(),
    val reminderPermissionState: NotificationPermissionState = NotificationPermissionState.NOT_DETERMINED,
    val isUpdatingReminder: Boolean = false,
    val reminderError: StudyReminderError? = null,
    val reminderDeniedAttentionTick: Int = 0,
) {
    val isSyncing: Boolean
        get() = syncStatus == SyncStatus.SYNCING

    val reminderRowTrailingText: String
        get() = reminderConfig.summaryLabel(appLanguage)
}

