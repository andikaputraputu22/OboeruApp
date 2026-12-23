package com.acs.oboeruapp.features.profile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.config.AppLinks
import com.acs.oboeruapp.core.designsystem.components.LanguageBottomSheet
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedLabel
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.profile.ProfileViewModel
import com.acs.oboeruapp.features.profile.ui.components.AboutOboeruBottomSheet
import com.acs.oboeruapp.features.profile.ui.components.AccountInfoBottomSheet
import com.acs.oboeruapp.features.profile.ui.components.AppearanceBottomSheet
import com.acs.oboeruapp.features.profile.ui.components.DailyReminderBottomSheet
import com.acs.oboeruapp.features.profile.ui.components.DataSyncBottomSheet
import com.acs.oboeruapp.features.profile.ui.components.ProfileItemDivider
import com.acs.oboeruapp.features.profile.ui.components.ProfileItemRow
import com.acs.oboeruapp.features.profile.ui.components.ProfileSection
import com.acs.oboeruapp.features.profile.ui.components.ProfileTopBar
import com.acs.oboeruapp.features.profile.ui.components.UserHeroSection
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_database
import oboeruapp.shared.generated.resources.ic_external_link
import oboeruapp.shared.generated.resources.ic_feedback
import oboeruapp.shared.generated.resources.ic_info
import oboeruapp.shared.generated.resources.ic_language
import oboeruapp.shared.generated.resources.ic_logout
import oboeruapp.shared.generated.resources.ic_notification
import oboeruapp.shared.generated.resources.ic_palette
import oboeruapp.shared.generated.resources.ic_person
import oboeruapp.shared.generated.resources.ic_star
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
    title: String? = null,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onAppearanceClick: () -> Unit = {},
    onLanguageClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onAccountInfoClick: () -> Unit = {},
    onDataSyncClick: () -> Unit = {},
    onRateClick: () -> Unit = {},
    onSendFeedbackClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current
    val uriHandler = LocalUriHandler.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAccountInfoSheet by remember { mutableStateOf(false) }
    var showDataSyncSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showFeedbackFallbackDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isAuthenticated) {
        if (!uiState.isAuthenticated) {
            showLogoutDialog = false
            showAccountInfoSheet = false
            showDataSyncSheet = false
            showAppearanceSheet = false
            showLanguageSheet = false
            showNotificationsSheet = false
            showAboutSheet = false
            showFeedbackFallbackDialog = false
        }
    }

    ProfileScreenContent(
        modifier = modifier,
        userName = uiState.userName,
        userEmail = uiState.userEmail,
        photoUrl = uiState.photoUrl,
        isSigningOut = uiState.isSigningOut,
        isDeletingAccount = uiState.isDeletingAccount,
        errorMessage = uiState.errorMessage,
        themeModeLabel = uiState.themeMode.localizedLabel(language),
        languageLabel = uiState.appLanguage.nativeName,
        reminderRowTrailingText = uiState.reminderConfig.summaryLabel(language),
        syncRowTrailingText = uiState.syncRowTrailingText,
        title = title ?: tr("Profile", "Profil"),
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onAppearanceClick = {
            showAppearanceSheet = true
            onAppearanceClick()
        },
        onLanguageClick = {
            showLanguageSheet = true
            onLanguageClick()
        },
        onNotificationsClick = {
            viewModel.refreshReminderPermission()
            showNotificationsSheet = true
            onNotificationsClick()
        },
        onAccountInfoClick = {
            viewModel.clearDeleteAccountError()
            showAccountInfoSheet = true
            onAccountInfoClick()
        },
        onDataSyncClick = {
            viewModel.refreshSyncDisplay()
            showDataSyncSheet = true
            onDataSyncClick()
        },
        onRateClick = {
            openUriSafely(uriHandler, AppLinks.storeUrlForPlatform())
            onRateClick()
        },
        onSendFeedbackClick = {
            val opened = openUriSafely(uriHandler, AppLinks.buildFeedbackMailtoUri())
            if (!opened) {
                showFeedbackFallbackDialog = true
            }
            onSendFeedbackClick()
        },
        onAboutClick = {
            showAboutSheet = true
            onAboutClick()
        },
        onLogoutClick = { showLogoutDialog = true },
    )

    if (showAppearanceSheet && uiState.isAuthenticated) {
        AppearanceBottomSheet(
            selectedMode = uiState.themeMode,
            onSelectMode = viewModel::onThemeModeSelected,
            onDismiss = { showAppearanceSheet = false },
        )
    }

    if (showLanguageSheet && uiState.isAuthenticated) {
        LanguageBottomSheet(
            selectedLanguage = uiState.appLanguage,
            onSelectLanguage = viewModel::onLanguageSelected,
            onDismiss = { showLanguageSheet = false },
        )
    }

    if (showNotificationsSheet && uiState.isAuthenticated) {
        DailyReminderBottomSheet(
            config = uiState.reminderConfig,
            permissionState = uiState.reminderPermissionState,
            isUpdating = uiState.isUpdatingReminder,
            error = uiState.reminderError,
            deniedAttentionTick = uiState.reminderDeniedAttentionTick,
            onToggleEnabled = viewModel::onToggleReminder,
            onSelectTime = viewModel::onSelectReminderTime,
            onOpenSettings = viewModel::onOpenNotificationSettings,
            onRefreshPermission = viewModel::refreshReminderPermission,
            onDismiss = { showNotificationsSheet = false },
        )
    }

    if (showAccountInfoSheet && uiState.isAuthenticated) {
        AccountInfoBottomSheet(
            userName = uiState.userName,
            userEmail = uiState.userEmail,
            authProvider = uiState.authProvider,
            isAuthenticated = uiState.isAuthenticated,
            isDeletingAccount = uiState.isDeletingAccount,
            deleteAccountError = uiState.deleteAccountError,
            onDeleteAccountConfirm = viewModel::deleteAccount,
            onDismiss = {
                viewModel.clearDeleteAccountError()
                showAccountInfoSheet = false
            },
        )
    }

    if (showDataSyncSheet && uiState.isAuthenticated) {
        DataSyncBottomSheet(
            userEmail = uiState.userEmail,
            isAuthenticated = uiState.isAuthenticated,
            syncStatus = uiState.syncStatus,
            lastSyncedLabel = uiState.lastSyncedLabel,
            pendingSyncCount = uiState.pendingSyncCount,
            syncErrorKind = uiState.syncErrorKind,
            syncErrorMessage = uiState.syncErrorMessage,
            onSyncNow = viewModel::syncNow,
            onDismiss = { showDataSyncSheet = false },
        )
    }

    if (showAboutSheet && uiState.isAuthenticated) {
        AboutOboeruBottomSheet(
            onOpenPrivacyPolicy = {
                openUriSafely(uriHandler, AppLinks.PRIVACY_POLICY_URL)
            },
            onOpenTermsOfUse = {
                openUriSafely(uriHandler, AppLinks.TERMS_OF_USE_URL)
            },
            onDismiss = { showAboutSheet = false },
        )
    }

    if (showFeedbackFallbackDialog && uiState.isAuthenticated) {
        AlertDialog(
            onDismissRequest = { showFeedbackFallbackDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = tr("Send feedback", "Kirim masukan"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = tr(
                        "No email app was found on this device. You can reach us directly at ${AppLinks.SUPPORT_EMAIL}.",
                        "Tidak ada aplikasi email di perangkat ini. Kamu dapat menghubungi kami langsung di ${AppLinks.SUPPORT_EMAIL}.",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showFeedbackFallbackDialog = false }) {
                    Text(
                        text = tr("OK", "Oke"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }

    if (showLogoutDialog && uiState.isAuthenticated) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = tr("Log out?", "Keluar dari akun?"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = tr(
                        "You'll need to sign in again to access your account.",
                        "Kamu perlu masuk kembali untuk mengakses akunmu.",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.signOut()
                    }
                ) {
                    Text(
                        text = tr("Log out", "Keluar"),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = tr("Cancel", "Batal"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun ProfileScreenContent(
    modifier: Modifier = Modifier,
    userName: String = "Coding Gameplay",
    userEmail: String = "codewithputu@gmail.com",
    photoUrl: String? = null,
    isSigningOut: Boolean = false,
    isDeletingAccount: Boolean = false,
    errorMessage: String? = null,
    themeModeLabel: String = ThemeMode.SYSTEM.label,
    languageLabel: String = AppLanguage.DEFAULT.nativeName,
    reminderRowTrailingText: String = "Off",
    syncRowTrailingText: String = "Sync",
    title: String = "Profile",
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onAppearanceClick: () -> Unit = {},
    onLanguageClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onAccountInfoClick: () -> Unit = {},
    onDataSyncClick: () -> Unit = {},
    onRateClick: () -> Unit = {},
    onSendFeedbackClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
) {
    val effectiveTopPadding = if (topBarPadding > 0.dp) {
        topBarPadding
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    }

    val effectiveBottomPadding = if (bottomBarPadding > 0.dp) {
        bottomBarPadding
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = effectiveTopPadding + 8.dp,
            end = 16.dp,
            bottom = effectiveBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Top Navigation Bar
        item(key = "profile_top_bar") {
            ProfileTopBar(
                title = title,
                onBackClick = onBackClick,
            )
        }

        // Hero Avatar & User Info Section
        item(key = "user_hero") {
            UserHeroSection(
                userName = userName,
                userEmail = userEmail,
                photoUrl = photoUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }

        // 1. App Section
        item(key = "section_app") {
            ProfileSection(title = tr("App", "Aplikasi")) {
                ProfileItemRow(
                    title = tr("Appearance", "Tampilan"),
                    icon = Res.drawable.ic_palette,
                    onClick = onAppearanceClick,
                    trailingText = themeModeLabel,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
                ProfileItemDivider()
                ProfileItemRow(
                    title = tr("Language", "Bahasa"),
                    icon = Res.drawable.ic_language,
                    onClick = onLanguageClick,
                    trailingText = languageLabel,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
                ProfileItemDivider()
                ProfileItemRow(
                    title = tr("Daily reminder", "Pengingat harian"),
                    icon = Res.drawable.ic_notification,
                    onClick = onNotificationsClick,
                    trailingText = reminderRowTrailingText,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
            }
        }

        // 2. Account Section
        item(key = "section_account") {
            ProfileSection(title = tr("Account", "Akun")) {
                ProfileItemRow(
                    title = tr("Account information", "Informasi akun"),
                    icon = Res.drawable.ic_person,
                    onClick = onAccountInfoClick,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
                ProfileItemDivider()
                ProfileItemRow(
                    title = tr("Data & sync", "Data & sinkronisasi"),
                    icon = Res.drawable.ic_database,
                    onClick = onDataSyncClick,
                    trailingText = syncRowTrailingText,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
            }
        }

        // 3. About Section
        item(key = "section_about") {
            ProfileSection(title = tr("About", "Tentang")) {
                ProfileItemRow(
                    title = tr("Rate Oboeru", "Beri nilai Oboeru"),
                    icon = Res.drawable.ic_star,
                    onClick = onRateClick,
                    trailingIcon = Res.drawable.ic_external_link,
                )
                ProfileItemDivider()
                ProfileItemRow(
                    title = tr("Send feedback", "Kirim masukan"),
                    icon = Res.drawable.ic_feedback,
                    onClick = onSendFeedbackClick,
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
                ProfileItemDivider()
                ProfileItemRow(
                    title = tr("About Oboeru", "Tentang Oboeru"),
                    icon = Res.drawable.ic_info,
                    onClick = onAboutClick,
                    trailingText = "v${AppLinks.APP_VERSION}",
                    trailingIcon = Res.drawable.ic_arrow_right,
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item(key = "logout_error") {
                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 4. Logout Section
        item(key = "section_logout") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, OboeruTheme.colors.cardBorder),
            ) {
                ProfileItemRow(
                    title = if (isSigningOut) tr("Logging out...", "Sedang keluar...") else tr("Log out", "Keluar"),
                    icon = Res.drawable.ic_logout,
                    onClick = onLogoutClick,
                    enabled = !isSigningOut && !isDeletingAccount,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun openUriSafely(uriHandler: UriHandler, uri: String): Boolean =
    runCatching { uriHandler.openUri(uri) }.isSuccess

@Preview
@Composable
private fun ProfileScreenPreview() {
    OboeruTheme {
        ProfileScreenContent()
    }
}
