package com.acs.oboeruapp.core.audio

import kotlinx.coroutines.flow.StateFlow

/**
 * Cross-platform Japanese pronunciation player backed by native offline TTS
 * (`TextToSpeech` on Android, `AVSpeechSynthesizer` on iOS).
 * Designed to work for Kana as well as future JLPT N5–N1 vocabulary, kanji, and grammar.
 */
interface JapaneseSpeechPlayer {
    val isSpeaking: StateFlow<Boolean>
    fun speak(text: String, slow: Boolean = false)
    fun stop()
}

/**
 * Extracts clean Japanese text for TTS playback from strings that may include
 * parenthetical romaji or notes (e.g. `"あめ (ame)"` -> `"あめ"`).
 */
object JapaneseSpeechTextSanitizer {

    fun extractJapaneseForSpeech(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""

        val halfWidthParen = trimmed.indexOf('(')
        val fullWidthParen = trimmed.indexOf('（')
        val cutIndex = listOf(halfWidthParen, fullWidthParen)
            .filter { it >= 0 }
            .minOrNull()

        val cleaned = if (cutIndex != null && cutIndex > 0) {
            trimmed.substring(0, cutIndex).trim()
        } else {
            trimmed
        }

        return cleaned.trim()
    }
}
