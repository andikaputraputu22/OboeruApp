package com.acs.oboeruapp.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

@Composable
actual fun PlatformSystemBarEffect(
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
) {
    DisposableEffect(themeMode) {
        val targetStyle = when (themeMode) {
            ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }

        val scenes = UIApplication.sharedApplication.connectedScenes
        scenes.forEach { scene ->
            val windowScene = scene as? UIWindowScene ?: return@forEach
            windowScene.windows.forEach { windowObj ->
                val window = windowObj as? UIWindow ?: return@forEach
                window.overrideUserInterfaceStyle = targetStyle
            }
        }
        onDispose {}
    }
}
