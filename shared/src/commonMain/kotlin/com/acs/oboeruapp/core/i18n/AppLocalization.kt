package com.acs.oboeruapp.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.features.deck.domain.model.BlockOptionSpec
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.StarterPack
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.normalizeCustomBlockTitle
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.DEFAULT }

@Composable
@ReadOnlyComposable
fun tr(en: String, id: String): String = LocalAppLanguage.current.tr(en, id)

fun ThemeMode.localizedLabel(language: AppLanguage): String = when (this) {
    ThemeMode.SYSTEM -> language.tr("System", "Sistem")
    ThemeMode.DARK -> language.tr("Dark", "Gelap")
    ThemeMode.LIGHT -> language.tr("Light", "Terang")
}

fun ThemeMode.localizedDescription(language: AppLanguage): String = when (this) {
    ThemeMode.SYSTEM -> language.tr("Match your device appearance", "Ikuti tampilan perangkat")
    ThemeMode.DARK -> language.tr("Deep charcoal surfaces", "Tampilan gelap yang nyaman di mata")
    ThemeMode.LIGHT -> language.tr("Bright, clean surfaces", "Tampilan terang dan bersih")
}

fun DeckTopic.localizedTitle(language: AppLanguage): String = when (this) {
    DeckTopic.HIRAGANA -> "Hiragana"
    DeckTopic.KATAKANA -> "Katakana"
    DeckTopic.N5_VOCAB -> language.tr("N5 Vocabulary", "Kosakata N5")
    DeckTopic.N5_KANJI -> language.tr("N5 Kanji", "Kanji N5")
    DeckTopic.N5_GRAMMAR -> language.tr("N5 Grammar", "Tata Bahasa N5")
    DeckTopic.N5_READING -> language.tr("N5 Reading", "Membaca N5")
    DeckTopic.ALL_REVIEW -> language.tr("Today's Review", "Ulasan Hari Ini")
}

fun DeckActivityType.localizedLabel(language: AppLanguage): String = when (this) {
    DeckActivityType.CHART -> language.tr("Character Table", "Tabel Karakter")
    DeckActivityType.UNITS -> language.tr("Units", "Unit")
    DeckActivityType.FLASHCARD -> language.tr("Flashcards", "Kartu Belajar")
    DeckActivityType.QUIZ -> language.tr("Quiz", "Kuis")
    DeckActivityType.REVIEW -> language.tr("Review", "Ulasan")
}

fun UserDeckBlock.localizedDefaultTitle(language: AppLanguage): String =
    if (activityType == DeckActivityType.REVIEW) {
        topic.localizedTitle(language)
    } else {
        "${topic.localizedTitle(language)} · ${activityType.localizedLabel(language)}"
    }

fun UserDeckBlock.localizedDisplayTitle(language: AppLanguage): String =
    normalizeCustomBlockTitle(customTitle) ?: localizedDefaultTitle(language)

fun BlockOptionSpec.localizedDisplayTitle(language: AppLanguage): String =
    if (activityType == DeckActivityType.REVIEW) {
        topic.localizedTitle(language)
    } else {
        "${topic.localizedTitle(language)} · ${activityType.localizedLabel(language)}"
    }

fun StarterPack.localizedTitle(language: AppLanguage): String = when (id) {
    "pack_hiragana" -> language.tr("Hiragana Starter", "Paket Awal Hiragana")
    "pack_katakana" -> language.tr("Katakana Starter", "Paket Awal Katakana")
    "pack_kana_review" -> language.tr("Daily Kana Review", "Ulasan Harian Kana")
    "pack_n5_starter" -> language.tr("JLPT N5 Starter", "Paket Awal JLPT N5")
    "pack_n5_units" -> language.tr("JLPT N5 Curriculum", "Kurikulum JLPT N5")
    else -> title
}

fun StarterPack.localizedSubtitle(language: AppLanguage): String = when (id) {
    "pack_hiragana" -> language.tr("Table, Flashcards & Quiz", "Tabel, Kartu Belajar & Kuis")
    "pack_katakana" -> language.tr("Table, Flashcards & Quiz", "Tabel, Kartu Belajar & Kuis")
    "pack_kana_review" -> language.tr(
        "Hiragana + Katakana Flashcards & SRS",
        "Kartu Belajar Hiragana + Katakana & SRS",
    )
    "pack_n5_starter" -> language.tr(
        "Vocab & Kanji Flashcards, Grammar Quiz & SRS",
        "Kartu Kosakata & Kanji, Kuis Tata Bahasa & SRS",
    )
    "pack_n5_units" -> language.tr(
        "Quick-access Units for Vocab, Kanji & Grammar",
        "Akses cepat Unit Kosakata, Kanji & Tata Bahasa",
    )
    else -> subtitle
}

fun StarterPack.localizedDescription(language: AppLanguage): String = when (id) {
    "pack_hiragana" -> language.tr(
        "Learn Hiragana from scratch with chart, flashcards, and quick quizzes.",
        "Belajar Hiragana dari nol lewat tabel, kartu belajar, dan kuis cepat.",
    )
    "pack_katakana" -> language.tr(
        "Master loanword script with Katakana chart, flashcards, and quizzes.",
        "Kuasai huruf serapan lewat tabel Katakana, kartu belajar, dan kuis.",
    )
    "pack_kana_review" -> language.tr(
        "Keep Hiragana and Katakana sharp with daily flashcards and SRS review.",
        "Jaga ingatan Hiragana & Katakana lewat kartu harian dan ulasan SRS.",
    )
    "pack_n5_starter" -> language.tr(
        "Balanced daily N5 routine for vocab, kanji, grammar, and SRS review.",
        "Rutinitas harian N5 seimbang: kosakata, kanji, tata bahasa & ulasan SRS.",
    )
    "pack_n5_units" -> language.tr(
        "Unit-by-unit N5 lessons for vocab, kanji, and grammar plus daily review.",
        "Pelajaran N5 per unit untuk kosakata, kanji, dan tata bahasa plus SRS.",
    )
    else -> localizedSubtitle(language)
}

fun localizeDayShortLabel(englishShort: String, language: AppLanguage): String =
    when (language) {
        AppLanguage.ENGLISH -> englishShort
        AppLanguage.INDONESIAN -> when (englishShort.lowercase()) {
            "m", "mon" -> "Sn"
            "t", "tue" -> "Sl"
            "w", "wed" -> "Rb"
            "th", "thu" -> "Km"
            "f", "fri" -> "Jm"
            "sa", "sat" -> "Sb"
            "su", "sun" -> "Mg"
            else -> englishShort
        }
    }

fun JlptModuleType.localizedLabel(language: AppLanguage): String = when (this) {
    JlptModuleType.VOCABULARY -> language.tr("Vocabulary", "Kosakata")
    JlptModuleType.KANJI -> "Kanji"
    JlptModuleType.GRAMMAR -> language.tr("Grammar", "Tata Bahasa")
    JlptModuleType.READING -> language.tr("Reading · Dokkai", "Membaca · Dokkai")
    JlptModuleType.LISTENING -> language.tr("Listening · Choukai", "Menyimak · Choukai")
}

fun JlptModuleType.localizedShortLabel(language: AppLanguage): String = when (this) {
    JlptModuleType.VOCABULARY -> language.tr("Vocab", "Kosakata")
    JlptModuleType.KANJI -> "Kanji"
    JlptModuleType.GRAMMAR -> language.tr("Grammar", "Tata Bahasa")
    JlptModuleType.READING -> "Dokkai"
    JlptModuleType.LISTENING -> "Choukai"
}

fun JlptModuleType.localizedSubtitle(language: AppLanguage): String = when (this) {
    JlptModuleType.VOCABULARY -> language.tr(
        "Essential words in bite-sized units",
        "Kosakata penting dalam unit ringkas",
    )
    JlptModuleType.KANJI -> language.tr(
        "Core characters, readings & examples",
        "Karakter inti, cara baca & contoh kata",
    )
    JlptModuleType.GRAMMAR -> language.tr(
        "Sentence patterns & practice exercises",
        "Pola kalimat & latihan soal",
    )
    JlptModuleType.READING -> language.tr(
        "Short passages & comprehension",
        "Bacaan pendek & pemahaman teks",
    )
    JlptModuleType.LISTENING -> language.tr(
        "JLPT-style listening comprehension",
        "Latihan pemahaman menyimak ala JLPT",
    )
}

fun localizeDayName(englishDayName: String, language: AppLanguage): String =
    when (language) {
        AppLanguage.ENGLISH -> englishDayName
        AppLanguage.INDONESIAN -> when (englishDayName.lowercase()) {
            "mon", "monday" -> "Senin"
            "tue", "tuesday" -> "Selasa"
            "wed", "wednesday" -> "Rabu"
            "thu", "thursday" -> "Kamis"
            "fri", "friday" -> "Jumat"
            "sat", "saturday" -> "Sabtu"
            "sun", "sunday" -> "Minggu"
            "today" -> "Hari ini"
            else -> englishDayName
        }
    }
