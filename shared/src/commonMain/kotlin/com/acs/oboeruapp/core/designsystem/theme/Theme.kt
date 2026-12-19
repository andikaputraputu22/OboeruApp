package com.acs.oboeruapp.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OboeruExtendedColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val cardBorderSubtle: Color,
    val cardBorderStrong: Color,
    val divider: Color,
    val subtleFill: Color,
    val progressTrack: Color,
    val switcherActivePill: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    // Semantic accents tuned for contrast in Dark & Light modes
    val emerald: Color,
    val amber: Color,
    val orange: Color,
    val sky: Color,
    val violet: Color,
    val indigo: Color,
    val cyan: Color,
    val teal: Color,
    val softRed: Color,
    val furigana: Color,
    // Banner & elevated card gradients
    val bannerPrimaryStart: Color,
    val bannerSuccessStart: Color,
    val bannerWarningStart: Color,
    val bannerHiraganaStart: Color,
    val bannerKatakanaStart: Color,
    val bannerEnd: Color,
    val elevatedCardTop: Color,
    val elevatedCardBottom: Color,
    // Floating bottom navigation bar
    val navSurfaceTop: Color,
    val navSurfaceBottom: Color,
    val navBorderTop: Color,
    val navBorderBottom: Color,
    val navActivePill: Color,
    val navShadow: Color,
)

val DarkOboeruExtendedColors = OboeruExtendedColors(
    isDark = true,
    cardBorder = Color.White.copy(alpha = 0.07f),
    cardBorderSubtle = Color.White.copy(alpha = 0.05f),
    cardBorderStrong = Color.White.copy(alpha = 0.12f),
    divider = Color.White.copy(alpha = 0.06f),
    subtleFill = Color.White.copy(alpha = 0.06f),
    progressTrack = Color.White.copy(alpha = 0.09f),
    switcherActivePill = Color.White.copy(alpha = 0.14f),
    ctaBackground = Color.White,
    ctaContent = Color(0xFF111318),
    emerald = Color(0xFF4ADE80),
    amber = Color(0xFFF5C842),
    orange = Color(0xFFFB923C),
    sky = Color(0xFF38BDF8),
    violet = Color(0xFFA78BFA),
    indigo = Color(0xFF818CF8),
    cyan = Color(0xFF22D3EE),
    teal = Color(0xFF2DD4BF),
    softRed = Color(0xFFF87171),
    furigana = Color(0xFFFB923C),
    bannerPrimaryStart = Color(0xFF192233),
    bannerSuccessStart = Color(0xFF162922),
    bannerWarningStart = Color(0xFF282317),
    bannerHiraganaStart = Color(0xFF152432),
    bannerKatakanaStart = Color(0xFF211A30),
    bannerEnd = Color(0xFF18191F),
    elevatedCardTop = Color(0xFF22242B),
    elevatedCardBottom = Color(0xFF1A1B21),
    navSurfaceTop = Color(0xFF1E1F24).copy(alpha = 0.94f),
    navSurfaceBottom = Color(0xFF26282E).copy(alpha = 0.90f),
    navBorderTop = Color.White.copy(alpha = 0.16f),
    navBorderBottom = Color.White.copy(alpha = 0.08f),
    navActivePill = Color.White.copy(alpha = 0.12f),
    navShadow = Color.Black.copy(alpha = 0.45f),
)

val LightOboeruExtendedColors = OboeruExtendedColors(
    isDark = false,
    cardBorder = Color(0xFF14161B).copy(alpha = 0.08f),
    cardBorderSubtle = Color(0xFF14161B).copy(alpha = 0.06f),
    cardBorderStrong = Color(0xFF14161B).copy(alpha = 0.14f),
    divider = Color(0xFF14161B).copy(alpha = 0.08f),
    subtleFill = Color(0xFF14161B).copy(alpha = 0.05f),
    progressTrack = Color(0xFF14161B).copy(alpha = 0.08f),
    switcherActivePill = Color.White,
    ctaBackground = Color(0xFF14161B),
    ctaContent = Color.White,
    emerald = Color(0xFF16A34A),
    amber = Color(0xFFD97706),
    orange = Color(0xFFEA580C),
    sky = Color(0xFF0284C7),
    violet = Color(0xFF7C3AED),
    indigo = Color(0xFF4F46E5),
    cyan = Color(0xFF0891B2),
    teal = Color(0xFF0D9488),
    softRed = Color(0xFFDC2626),
    furigana = Color(0xFFEA580C),
    bannerPrimaryStart = Color(0xFFEFF4FF),
    bannerSuccessStart = Color(0xFFECFDF3),
    bannerWarningStart = Color(0xFFFFFBEB),
    bannerHiraganaStart = Color(0xFFEBF7FE),
    bannerKatakanaStart = Color(0xFFF3EEFF),
    bannerEnd = Color(0xFFFFFFFF),
    elevatedCardTop = Color(0xFFFFFFFF),
    elevatedCardBottom = Color(0xFFF8F9FB),
    navSurfaceTop = Color(0xFFFFFFFF).copy(alpha = 0.96f),
    navSurfaceBottom = Color(0xFFF5F6F9).copy(alpha = 0.94f),
    navBorderTop = Color(0xFF14161B).copy(alpha = 0.10f),
    navBorderBottom = Color(0xFF14161B).copy(alpha = 0.06f),
    navActivePill = Color(0xFF14161B).copy(alpha = 0.08f),
    navShadow = Color.Black.copy(alpha = 0.14f),
)

val LocalOboeruColors = staticCompositionLocalOf { DarkOboeruExtendedColors }

val OboeruDarkColorScheme = darkColorScheme(
    primary = OboeruDarkPrimary,
    onPrimary = OboeruDarkOnPrimary,
    primaryContainer = OboeruDarkPrimaryContainer,
    onPrimaryContainer = OboeruDarkOnPrimaryContainer,

    secondary = OboeruDarkSecondary,
    onSecondary = OboeruDarkOnSecondary,
    secondaryContainer = OboeruDarkSecondaryContainer,
    onSecondaryContainer = OboeruDarkOnSecondaryContainer,

    tertiary = OboeruDarkTertiary,
    onTertiary = OboeruDarkOnTertiary,
    tertiaryContainer = OboeruDarkTertiaryContainer,
    onTertiaryContainer = OboeruDarkOnTertiaryContainer,

    background = OboeruDarkBackground,
    onBackground = OboeruDarkNeutral,
    surface = OboeruDarkSurface,
    onSurface = OboeruDarkNeutral,
    surfaceVariant = OboeruDarkSurfaceVariant,
    onSurfaceVariant = OboeruDarkOnSurfaceVariant,

    inverseSurface = OboeruDarkInverseSurface,
    inverseOnSurface = OboeruDarkInverseOnSurface,

    outline = OboeruDarkOutline,
    outlineVariant = OboeruDarkOutlineVariant,
    error = OboeruDarkError,
    onError = OboeruDarkOnError,
)

val OboeruLightColorScheme = lightColorScheme(
    primary = OboeruLightPrimary,
    onPrimary = Color.White,
    primaryContainer = OboeruLightPrimaryContainer,
    onPrimaryContainer = OboeruLightOnPrimaryContainer,

    secondary = OboeruLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = OboeruLightSecondaryContainer,
    onSecondaryContainer = OboeruLightOnSecondaryContainer,

    tertiary = OboeruLightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = OboeruLightTertiaryContainer,
    onTertiaryContainer = OboeruLightOnTertiaryContainer,

    background = OboeruLightBackground,
    onBackground = OboeruLightNeutral,
    surface = OboeruLightSurface,
    onSurface = OboeruLightNeutral,
    surfaceVariant = OboeruLightSurfaceVariant,
    onSurfaceVariant = OboeruLightOnSurfaceVariant,

    inverseSurface = OboeruLightNeutral,
    inverseOnSurface = Color.White,

    outline = OboeruLightOutline,
    outlineVariant = OboeruLightOutlineVariant,
    error = OboeruLightError,
    onError = Color.White,
)

object OboeruTheme {
    val colors: OboeruExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOboeruColors.current
}

@Composable
fun OboeruTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) OboeruDarkColorScheme else OboeruLightColorScheme
    val extendedColors = if (darkTheme) DarkOboeruExtendedColors else LightOboeruExtendedColors

    CompositionLocalProvider(LocalOboeruColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = oboeruTypography(),
            content = content,
        )
    }
}
