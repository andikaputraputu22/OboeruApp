package com.acs.oboeruapp.core.i18n

import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.serialization.json.Json

class LocalizedContentOverlayTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesAllOverlaySchemasCleanly() {
        val kana = json.decodeFromString<KanaLocaleOverlay>(
            """{"items":{"hiragana_a":"Hujan"}}""",
        )
        assertEquals("Hujan", kana.items["hiragana_a"])

        val vocab = json.decodeFromString<VocabLocaleOverlay>(
            """{"units":{"n5_vocab_u01":{"title":"Salam","subtitle":"Sapaan"}},"items":{"n5_vocab_001":{"meaning":"Selamat pagi","exampleEn":"Selamat pagi."}}}""",
        )
        assertEquals("Salam", vocab.units["n5_vocab_u01"]?.title)
        assertEquals("Selamat pagi", vocab.items["n5_vocab_001"]?.meaning)

        val kanji = json.decodeFromString<KanjiLocaleOverlay>(
            """{"units":{"n5_kanji_u01":{"title":"Angka","subtitle":"Dasar"}},"items":{"n5_kanji_001":{"meaning":"Satu","radicalHint":"Garis tunggal","exampleMeanings":["Satu buah"]}}}""",
        )
        assertEquals(listOf("Satu buah"), kanji.items["n5_kanji_001"]?.exampleMeanings)

        val grammar = json.decodeFromString<GrammarLocaleOverlay>(
            """{"units":{"n5_grammar_u01":{"title":"Kalimat Dasar","subtitle":"Pernyataan"}},"items":{"n5_grammar_001":{"title":"A adalah B","shortMeaning":"A adalah B","formation":"KB A + は + KB B + です","explanation":"Penjelasan.","exampleTranslations":["Saya mahasiswa."],"quizTranslations":["Saya mahasiswa."]}}}""",
        )
        assertEquals("Penjelasan.", grammar.items["n5_grammar_001"]?.explanation)

        val reading = json.decodeFromString<ReadingLocaleOverlay>(
            """{"units":{"n5_reading_u01":{"title":"Catatan","subtitle":"Memo"}},"passages":{"n5_reading_001":{"titleEn":"Catatan","paragraphTranslations":["Halo"],"keyWordMeanings":["meja"],"questions":{"q1":{"promptEn":"Di mana?","optionTranslations":["Di rumah"],"explanation":"Tertulis di teks."}}}}}""",
        )
        assertEquals("Di mana?", reading.passages["n5_reading_001"]?.questions?.get("q1")?.promptEn)
    }

    @Test
    fun englishBundleReturnsOriginalInstancesUnchanged() {
        val unit = CurriculumUnit("n5_vocab_u01", JlptLevel.N5, JlptModuleType.VOCABULARY, 1, "Greetings", "Phrases", 20, true, 1)
        val kana = KanaItem("hiragana_a", KanaScript.HIRAGANA, KanaCategory.BASIC, "a", "あ", "a", "あめ", "Rain", 0, 0, 0)
        val vocab = VocabItem("n5_vocab_001", JlptLevel.N5, "n5_vocab_u01", "おはよう", "おはよう", "ohayou", "Good morning", "Expression", "おはようございます。", "おはようございます。", "Ohayou gozaimasu.", "Good morning.", 1)

        assertSame(unit, LocalizedContentApplier.applyToUnit(unit, ContentLocaleBundle.EMPTY_ENGLISH))
        assertSame(kana, LocalizedContentApplier.applyToKana(kana, ContentLocaleBundle.EMPTY_ENGLISH))
        assertSame(vocab, LocalizedContentApplier.applyToVocab(vocab, ContentLocaleBundle.EMPTY_ENGLISH))
    }

    @Test
    fun appliesIndonesianOverlaysAndFallsBackGracefullyOnMissingOrBlankEntries() {
        val bundle = ContentLocaleBundle(
            language = AppLanguage.INDONESIAN,
            kana = KanaLocaleOverlay(
                items = mapOf(
                    "hiragana_a" to "Hujan",
                    "hiragana_i" to "   ",
                ),
            ),
            vocab = VocabLocaleOverlay(
                units = mapOf(
                    "n5_vocab_u01" to UnitLocaleEntry("Salam & Ungkapan Dasar", "Sapaan sehari-hari"),
                ),
                items = mapOf(
                    "n5_vocab_001" to VocabItemLocaleEntry(
                        meaning = "Selamat pagi (kasual)",
                        exampleEn = "Selamat pagi.",
                    ),
                ),
            ),
            kanji = KanjiLocaleOverlay(
                items = mapOf(
                    "n5_kanji_001" to KanjiItemLocaleEntry(
                        meaning = "Satu",
                        radicalHint = "Satu garis mendatar",
                        exampleMeanings = listOf("Satu buah"),
                    ),
                ),
            ),
            grammar = GrammarLocaleOverlay(
                items = mapOf(
                    "n5_grammar_001" to GrammarItemLocaleEntry(
                        title = "Menyatakan 'A adalah B'",
                        shortMeaning = "A adalah B",
                        formation = "Kata Benda A + は + Kata Benda B + です",
                        explanation = "Partikel は menandai topik.",
                        exampleTranslations = listOf("Saya adalah mahasiswa."),
                        quizTranslations = listOf("Saya adalah mahasiswa."),
                    ),
                ),
            ),
            reading = ReadingLocaleOverlay(
                passages = mapOf(
                    "n5_reading_001" to ReadingPassageLocaleEntry(
                        titleEn = "Catatan di Atas Meja",
                        paragraphTranslations = listOf("Untuk Kenji,"),
                        keyWordMeanings = listOf("meja"),
                        questions = mapOf(
                            "q1" to ReadingQuestionLocaleEntry(
                                promptEn = "Di mana kuenya?",
                                optionTranslations = listOf("Di kulkas"),
                                explanation = "Ibu menulis di catatan.",
                            ),
                        ),
                    ),
                ),
            ),
        )

        // Unit
        val unit = CurriculumUnit("n5_vocab_u01", JlptLevel.N5, JlptModuleType.VOCABULARY, 1, "Greetings", "Phrases", 20, true, 1)
        val localizedUnit = LocalizedContentApplier.applyToUnit(unit, bundle)
        assertEquals("Salam & Ungkapan Dasar", localizedUnit.title)
        assertEquals("Sapaan sehari-hari", localizedUnit.subtitle)

        // Kana (present vs blank fallback)
        val kanaA = KanaItem("hiragana_a", KanaScript.HIRAGANA, KanaCategory.BASIC, "a", "あ", "a", "あめ", "Rain", 0, 0, 0)
        val kanaI = kanaA.copy(id = "hiragana_i", exampleMeaning = "Dog")
        assertEquals("Hujan", LocalizedContentApplier.applyToKana(kanaA, bundle).exampleMeaning)
        assertEquals("Dog", LocalizedContentApplier.applyToKana(kanaI, bundle).exampleMeaning)

        // Vocab (localized meaning, example, and partOfSpeech)
        val vocab = VocabItem("n5_vocab_001", JlptLevel.N5, "n5_vocab_u01", "おはよう", "おはよう", "ohayou", "Good morning", "Expression", "おはようございます。", "おはようございます。", "Ohayou gozaimasu.", "Good morning.", 1)
        val localizedVocab = LocalizedContentApplier.applyToVocab(vocab, bundle)
        assertEquals("Selamat pagi (kasual)", localizedVocab.meaning)
        assertEquals("Ungkapan", localizedVocab.partOfSpeech)
        assertEquals("Selamat pagi.", localizedVocab.exampleEn)

        // Kanji (short exampleMeanings array keeps English fallback on index 1)
        val kanji = KanjiItem(
            id = "n5_kanji_001",
            level = JlptLevel.N5,
            unitId = "n5_kanji_u01",
            character = "一",
            meaning = "One",
            onyomi = listOf("イチ"),
            kunyomi = listOf("ひと.つ"),
            strokeCount = 1,
            radicalHint = "Single horizontal stroke",
            examples = listOf(
                KanjiExample("一つ", "ひとつ", "hitotsu", "One (thing)"),
                KanjiExample("一人", "ひとり", "hitori", "One person"),
            ),
            sortOrder = 1,
        )
        val localizedKanji = LocalizedContentApplier.applyToKanji(kanji, bundle)
        assertEquals("Satu", localizedKanji.meaning)
        assertEquals("Satu garis mendatar", localizedKanji.radicalHint)
        assertEquals("Satu buah", localizedKanji.examples[0].meaning)
        assertEquals("One person", localizedKanji.examples[1].meaning)

        // Grammar
        val grammar = GrammarItem(
            id = "n5_grammar_001",
            level = JlptLevel.N5,
            unitId = "n5_grammar_u01",
            pattern = "〜は〜です",
            title = "Saying 'A is B'",
            shortMeaning = "A is B",
            formation = "Noun A + は + Noun B + です",
            explanation = "English explanation.",
            examples = listOf(GrammarExample("私は学生です。", "わたしはがくせいです。", "Watashi wa gakusei desu.", "I am a student.")),
            quizPrompts = listOf(GrammarQuizPrompt("私___学生です。", "わたし___がくせいです。", "Watashi ___ gakusei desu.", "I am a student.", "は", listOf("を"))),
            sortOrder = 1,
        )
        val localizedGrammar = LocalizedContentApplier.applyToGrammar(grammar, bundle)
        assertEquals("Menyatakan 'A adalah B'", localizedGrammar.title)
        assertEquals("Partikel は menandai topik.", localizedGrammar.explanation)
        assertEquals("Saya adalah mahasiswa.", localizedGrammar.examples[0].en)
        assertEquals("Saya adalah mahasiswa.", localizedGrammar.quizPrompts[0].sentenceEn)

        // Reading (category + partial option array fallback)
        val passage = ReadingPassage(
            id = "n5_reading_001",
            level = JlptLevel.N5,
            unitId = "n5_reading_u01",
            title = "机の上のメモ",
            titleReading = "つくえのうえのメモ",
            titleEn = "A Note on the Desk",
            category = "Notice",
            readingTimeSec = 60,
            paragraphs = listOf(ReadingParagraph("けんじさんへ", "けんじさんへ", "Kenji-san e", "To Kenji,")),
            keyVocabulary = listOf(ReadingKeyWord("机", "つくえ", "tsukue", "desk")),
            questions = listOf(
                ReadingQuestion(
                    id = "q1",
                    promptJp = "ケーキはどこですか。",
                    promptReading = "ケーキはどこですか。",
                    promptEn = "Where is the cake?",
                    options = listOf(
                        ReadingQuestionOption("冷蔵庫", "れいぞうこ", "In the fridge"),
                        ReadingQuestionOption("机", "つくえ", "On the desk"),
                    ),
                    correctIndex = 0,
                    explanation = "English explanation.",
                ),
            ),
            sortOrder = 1,
        )
        val localizedReading = LocalizedContentApplier.applyToReading(passage, bundle)
        assertEquals("Catatan di Atas Meja", localizedReading.titleEn)
        assertEquals("Pengumuman", localizedReading.category)
        assertEquals("Untuk Kenji,", localizedReading.paragraphs[0].en)
        assertEquals("meja", localizedReading.keyVocabulary[0].meaning)
        assertEquals("Di mana kuenya?", localizedReading.questions[0].promptEn)
        assertEquals("Di kulkas", localizedReading.questions[0].options[0].en)
        assertEquals("On the desk", localizedReading.questions[0].options[1].en)
        assertEquals("Ibu menulis di catatan.", localizedReading.questions[0].explanation)
    }

    @Test
    fun localizesPartOfSpeechAndReadingCategoriesWithSafeFallback() {
        assertEquals("Kata Benda", LocalizedContentApplier.localizePartOfSpeech("Noun", AppLanguage.INDONESIAN))
        assertEquals("Kata Sifat-i", LocalizedContentApplier.localizePartOfSpeech("i-Adjective", AppLanguage.INDONESIAN))
        assertEquals("Kata Bantu Bilangan", LocalizedContentApplier.localizePartOfSpeech("Counter", AppLanguage.INDONESIAN))
        assertEquals("CustomPOS", LocalizedContentApplier.localizePartOfSpeech("CustomPOS", AppLanguage.INDONESIAN))
        assertEquals("Noun", LocalizedContentApplier.localizePartOfSpeech("Noun", AppLanguage.ENGLISH))

        assertEquals("Buku Harian", LocalizedContentApplier.localizeReadingCategory("Diary", AppLanguage.INDONESIAN))
        assertEquals("Undangan", LocalizedContentApplier.localizeReadingCategory("Invite", AppLanguage.INDONESIAN))
        assertEquals("Jadwal", LocalizedContentApplier.localizeReadingCategory("Schedule", AppLanguage.INDONESIAN))
        assertEquals("Novel", LocalizedContentApplier.localizeReadingCategory("Novel", AppLanguage.INDONESIAN))
    }
}
