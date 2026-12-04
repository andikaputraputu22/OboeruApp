package com.acs.oboeruapp.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals

class JapaneseSpeechTextSanitizerTest {

    @Test
    fun stripsParentheticalRomajiFromExampleWords() {
        assertEquals("あめ", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("あめ (ame)"))
        assertEquals("シャツ", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("シャツ (shatsu)"))
        assertEquals("ありがとう", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("ありがとう（arigatou）"))
    }

    @Test
    fun preservesBareKanaAndTrimsWhitespace() {
        assertEquals("きゃ", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("  きゃ  "))
        assertEquals("あ", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("あ"))
        assertEquals("", JapaneseSpeechTextSanitizer.extractJapaneseForSpeech("   "))
    }
}
