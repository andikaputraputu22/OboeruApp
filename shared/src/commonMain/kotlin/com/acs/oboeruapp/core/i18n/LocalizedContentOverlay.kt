package com.acs.oboeruapp.core.i18n

import kotlinx.serialization.Serializable

@Serializable
data class UnitLocaleEntry(
    val title: String,
    val subtitle: String,
)

@Serializable
data class KanaLocaleOverlay(
    val items: Map<String, String> = emptyMap(),
)

@Serializable
data class VocabItemLocaleEntry(
    val meaning: String,
    val exampleEn: String? = null,
)

@Serializable
data class VocabLocaleOverlay(
    val units: Map<String, UnitLocaleEntry> = emptyMap(),
    val items: Map<String, VocabItemLocaleEntry> = emptyMap(),
)

@Serializable
data class KanjiItemLocaleEntry(
    val meaning: String,
    val radicalHint: String? = null,
    val exampleMeanings: List<String> = emptyList(),
)

@Serializable
data class KanjiLocaleOverlay(
    val units: Map<String, UnitLocaleEntry> = emptyMap(),
    val items: Map<String, KanjiItemLocaleEntry> = emptyMap(),
)

@Serializable
data class GrammarItemLocaleEntry(
    val title: String,
    val shortMeaning: String,
    val formation: String,
    val explanation: String,
    val exampleTranslations: List<String> = emptyList(),
    val quizTranslations: List<String> = emptyList(),
)

@Serializable
data class GrammarLocaleOverlay(
    val units: Map<String, UnitLocaleEntry> = emptyMap(),
    val items: Map<String, GrammarItemLocaleEntry> = emptyMap(),
)

@Serializable
data class ReadingQuestionLocaleEntry(
    val promptEn: String,
    val optionTranslations: List<String> = emptyList(),
    val explanation: String,
)

@Serializable
data class ReadingPassageLocaleEntry(
    val titleEn: String,
    val paragraphTranslations: List<String> = emptyList(),
    val keyWordMeanings: List<String> = emptyList(),
    val questions: Map<String, ReadingQuestionLocaleEntry> = emptyMap(),
)

@Serializable
data class ReadingLocaleOverlay(
    val units: Map<String, UnitLocaleEntry> = emptyMap(),
    val passages: Map<String, ReadingPassageLocaleEntry> = emptyMap(),
)

data class ContentLocaleBundle(
    val language: AppLanguage,
    val kana: KanaLocaleOverlay = KanaLocaleOverlay(),
    val vocab: VocabLocaleOverlay = VocabLocaleOverlay(),
    val kanji: KanjiLocaleOverlay = KanjiLocaleOverlay(),
    val grammar: GrammarLocaleOverlay = GrammarLocaleOverlay(),
    val reading: ReadingLocaleOverlay = ReadingLocaleOverlay(),
) {
    val allUnits: Map<String, UnitLocaleEntry> by lazy {
        buildMap {
            putAll(vocab.units)
            putAll(kanji.units)
            putAll(grammar.units)
            putAll(reading.units)
        }
    }

    val hasAnyContent: Boolean
        get() = kana.items.isNotEmpty() ||
            vocab.items.isNotEmpty() ||
            kanji.items.isNotEmpty() ||
            grammar.items.isNotEmpty() ||
            reading.passages.isNotEmpty()

    companion object {
        val EMPTY_ENGLISH = ContentLocaleBundle(language = AppLanguage.ENGLISH)
    }
}
