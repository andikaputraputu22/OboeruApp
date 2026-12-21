package com.acs.oboeruapp.core.i18n

enum class AppLanguage(
    val code: String,
    val shortLabel: String,
    val nativeName: String,
    val englishName: String,
) {
    ENGLISH(
        code = "en",
        shortLabel = "EN",
        nativeName = "English",
        englishName = "English",
    ),
    INDONESIAN(
        code = "id",
        shortLabel = "ID",
        nativeName = "Bahasa Indonesia",
        englishName = "Indonesian",
    );

    fun tr(en: String, id: String): String = when (this) {
        ENGLISH -> en
        INDONESIAN -> id
    }

    companion object {
        val DEFAULT: AppLanguage = ENGLISH

        fun fromCode(raw: String?): AppLanguage {
            val normalized = raw?.trim()?.lowercase() ?: return DEFAULT
            return when (normalized) {
                "id", "in", "indonesian", "bahasa indonesia" -> INDONESIAN
                "en", "english" -> ENGLISH
                else -> entries.firstOrNull {
                    it.code.equals(normalized, ignoreCase = true) ||
                        it.name.equals(normalized, ignoreCase = true)
                } ?: DEFAULT
            }
        }
    }
}
