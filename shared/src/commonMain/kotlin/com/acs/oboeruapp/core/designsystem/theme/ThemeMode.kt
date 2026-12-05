package com.acs.oboeruapp.core.designsystem.theme

enum class ThemeMode(
    val label: String,
    val description: String,
) {
    SYSTEM(
        label = "System",
        description = "Match your device appearance",
    ),
    DARK(
        label = "Dark",
        description = "Deep charcoal surfaces",
    ),
    LIGHT(
        label = "Light",
        description = "Bright, clean surfaces",
    );

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}
