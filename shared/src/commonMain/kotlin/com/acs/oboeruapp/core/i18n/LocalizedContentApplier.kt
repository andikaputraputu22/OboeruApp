package com.acs.oboeruapp.core.i18n

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress

/**
 * Pure, deterministic overlay applier that maps English base domain models into the target
 * [AppLanguage] using a [ContentLocaleBundle], falling back cleanly to English whenever a
 * translation key or index is missing or blank.
 */
object LocalizedContentApplier {

    fun applyToUnit(unit: CurriculumUnit, bundle: ContentLocaleBundle): CurriculumUnit {
        if (bundle.language == AppLanguage.ENGLISH) return unit
        val entry = bundle.allUnits[unit.id] ?: return unit
        return unit.copy(
            title = entry.title.ifBlank { unit.title },
            subtitle = entry.subtitle.ifBlank { unit.subtitle },
        )
    }

    fun applyToKana(item: KanaItem, bundle: ContentLocaleBundle): KanaItem {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val translatedMeaning = bundle.kana.items[item.id]?.takeIf { it.isNotBlank() } ?: return item
        return item.copy(exampleMeaning = translatedMeaning)
    }

    fun applyToKanaWithProgress(
        item: KanaItemWithProgress,
        bundle: ContentLocaleBundle,
    ): KanaItemWithProgress {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val localized = applyToKana(item.item, bundle)
        return if (localized === item.item) item else item.copy(item = localized)
    }

    fun applyToVocab(item: VocabItem, bundle: ContentLocaleBundle): VocabItem {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val entry = bundle.vocab.items[item.id]
        val localizedPos = localizePartOfSpeech(item.partOfSpeech, bundle.language)
        if (entry == null && localizedPos == item.partOfSpeech) return item
        return item.copy(
            meaning = entry?.meaning?.takeIf { it.isNotBlank() } ?: item.meaning,
            partOfSpeech = localizedPos,
            exampleEn = entry?.exampleEn?.takeIf { it.isNotBlank() } ?: item.exampleEn,
        )
    }

    fun applyToVocabWithProgress(
        item: VocabItemWithProgress,
        bundle: ContentLocaleBundle,
    ): VocabItemWithProgress {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val localized = applyToVocab(item.item, bundle)
        return if (localized === item.item) item else item.copy(item = localized)
    }

    fun applyToKanji(item: KanjiItem, bundle: ContentLocaleBundle): KanjiItem {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val entry = bundle.kanji.items[item.id] ?: return item
        val localizedExamples = item.examples.mapIndexed { index, example ->
            val translated = entry.exampleMeanings.getOrNull(index)?.takeIf { it.isNotBlank() }
            if (translated != null) example.copy(meaning = translated) else example
        }
        return item.copy(
            meaning = entry.meaning.ifBlank { item.meaning },
            radicalHint = entry.radicalHint?.takeIf { it.isNotBlank() } ?: item.radicalHint,
            examples = localizedExamples,
        )
    }

    fun applyToKanjiWithProgress(
        item: KanjiItemWithProgress,
        bundle: ContentLocaleBundle,
    ): KanjiItemWithProgress {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val localized = applyToKanji(item.item, bundle)
        return if (localized === item.item) item else item.copy(item = localized)
    }

    fun applyToGrammar(item: GrammarItem, bundle: ContentLocaleBundle): GrammarItem {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val entry = bundle.grammar.items[item.id] ?: return item
        val localizedExamples = item.examples.mapIndexed { index, example ->
            val translated = entry.exampleTranslations.getOrNull(index)?.takeIf { it.isNotBlank() }
            if (translated != null) example.copy(en = translated) else example
        }
        val localizedQuizzes = item.quizPrompts.mapIndexed { index, quiz ->
            val translated = entry.quizTranslations.getOrNull(index)?.takeIf { it.isNotBlank() }
            if (translated != null) quiz.copy(sentenceEn = translated) else quiz
        }
        return item.copy(
            title = entry.title.ifBlank { item.title },
            shortMeaning = entry.shortMeaning.ifBlank { item.shortMeaning },
            formation = entry.formation.ifBlank { item.formation },
            explanation = entry.explanation.ifBlank { item.explanation },
            examples = localizedExamples,
            quizPrompts = localizedQuizzes,
        )
    }

    fun applyToGrammarWithProgress(
        item: GrammarItemWithProgress,
        bundle: ContentLocaleBundle,
    ): GrammarItemWithProgress {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val localized = applyToGrammar(item.item, bundle)
        return if (localized === item.item) item else item.copy(item = localized)
    }

    fun applyToReading(passage: ReadingPassage, bundle: ContentLocaleBundle): ReadingPassage {
        if (bundle.language == AppLanguage.ENGLISH) return passage
        val entry = bundle.reading.passages[passage.id]
        val localizedCategory = localizeReadingCategory(passage.category, bundle.language)
        if (entry == null && localizedCategory == passage.category) return passage

        val localizedParagraphs = if (entry != null) {
            passage.paragraphs.mapIndexed { index, paragraph ->
                val translated = entry.paragraphTranslations.getOrNull(index)?.takeIf { it.isNotBlank() }
                if (translated != null) paragraph.copy(en = translated) else paragraph
            }
        } else {
            passage.paragraphs
        }

        val localizedKeyWords = if (entry != null) {
            passage.keyVocabulary.mapIndexed { index, keyword ->
                val translated = entry.keyWordMeanings.getOrNull(index)?.takeIf { it.isNotBlank() }
                if (translated != null) keyword.copy(meaning = translated) else keyword
            }
        } else {
            passage.keyVocabulary
        }

        val localizedQuestions = if (entry != null) {
            passage.questions.map { question ->
                val qEntry = entry.questions[question.id] ?: return@map question
                val localizedOptions = question.options.mapIndexed { index, option ->
                    val translated = qEntry.optionTranslations.getOrNull(index)?.takeIf { it.isNotBlank() }
                    if (translated != null) option.copy(en = translated) else option
                }
                question.copy(
                    promptEn = qEntry.promptEn.ifBlank { question.promptEn },
                    options = localizedOptions,
                    explanation = qEntry.explanation.ifBlank { question.explanation },
                )
            }
        } else {
            passage.questions
        }

        return passage.copy(
            titleEn = entry?.titleEn?.takeIf { it.isNotBlank() } ?: passage.titleEn,
            category = localizedCategory,
            paragraphs = localizedParagraphs,
            keyVocabulary = localizedKeyWords,
            questions = localizedQuestions,
        )
    }

    fun applyToReadingWithProgress(
        item: ReadingPassageWithProgress,
        bundle: ContentLocaleBundle,
    ): ReadingPassageWithProgress {
        if (bundle.language == AppLanguage.ENGLISH) return item
        val localized = applyToReading(item.passage, bundle)
        return if (localized === item.passage) item else item.copy(passage = localized)
    }

    fun localizePartOfSpeech(englishPos: String, language: AppLanguage): String {
        if (language == AppLanguage.ENGLISH) return englishPos
        return when (englishPos.trim().lowercase()) {
            "noun" -> "Kata Benda"
            "verb" -> "Kata Kerja"
            "i-adjective" -> "Kata Sifat-i"
            "na-adjective" -> "Kata Sifat-na"
            "adjective" -> "Kata Sifat"
            "adverb" -> "Kata Keterangan"
            "expression" -> "Ungkapan"
            "pronoun" -> "Kata Ganti"
            "interrogative" -> "Kata Tanya"
            "number" -> "Angka"
            "counter" -> "Kata Bantu Bilangan"
            "particle" -> "Partikel"
            "conjunction" -> "Kata Hubung"
            else -> englishPos
        }
    }

    fun localizeReadingCategory(englishCategory: String, language: AppLanguage): String {
        if (language == AppLanguage.ENGLISH) return englishCategory
        return when (englishCategory.trim().lowercase()) {
            "diary" -> "Buku Harian"
            "email" -> "Email"
            "invite" -> "Undangan"
            "memo" -> "Memo"
            "menu" -> "Menu"
            "message" -> "Pesan"
            "notice" -> "Pengumuman"
            "postcard" -> "Kartu Pos"
            "poster" -> "Poster"
            "review" -> "Ulasan"
            "schedule" -> "Jadwal"
            "story" -> "Cerita"
            else -> englishCategory
        }
    }
}
