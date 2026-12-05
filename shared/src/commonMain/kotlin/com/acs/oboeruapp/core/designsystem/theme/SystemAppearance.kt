package com.acs.oboeruapp.core.designsystem.theme

import androidx.compose.runtime.Composable

/**
 * Synchronizes platform system UI (Android status/navigation bar icon polarity
 * and iOS UIWindow userInterfaceStyle) with the active [themeMode] and [isDarkTheme].
 */
@Composable
expect fun PlatformSystemBarEffect(
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
)
