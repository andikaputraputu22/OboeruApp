package com.acs.oboeruapp.core.i18n

import com.acs.oboeruapp.core.data.sync.SyncErrorKind
import com.acs.oboeruapp.core.data.sync.SyncTimestampFormatter
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.notification.StudyReminderConfig
import com.acs.oboeruapp.core.notification.StudyReminderCopy
import com.acs.oboeruapp.core.notification.StudyReminderError
import com.acs.oboeruapp.features.deck.domain.model.BlockOptionSpec
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckCatalog
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.myjapanese.StudyStatisticsCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AppLanguageTest {

    @Test
    fun defaultsToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.DEFAULT)
        assertEquals("en", AppLanguage.ENGLISH.code)
        assertEquals("EN", AppLanguage.ENGLISH.shortLabel)
        assertEquals("id", AppLanguage.INDONESIAN.code)
        assertEquals("ID", AppLanguage.INDONESIAN.shortLabel)
    }

    @Test
    fun parsesLanguageCodesAndLegacyIndonesianAlias() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("ENGLISH"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("id"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("ID"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("in"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("  id  "))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("INDONESIAN"))
    }

    @Test
    fun fallsBackToEnglishForUnknownOrNullCodes() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("   "))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("ja"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("fr"))
    }

    @Test
    fun trSelectsMatchingLanguageString() {
        assertEquals("Hello", AppLanguage.ENGLISH.tr("Hello", "Halo"))
        assertEquals("Halo", AppLanguage.INDONESIAN.tr("Hello", "Halo"))
    }

    @Test
    fun localizesThemeModes() {
        assertEquals("System", ThemeMode.SYSTEM.localizedLabel(AppLanguage.ENGLISH))
        assertEquals("Sistem", ThemeMode.SYSTEM.localizedLabel(AppLanguage.INDONESIAN))
        assertEquals("Dark", ThemeMode.DARK.localizedLabel(AppLanguage.ENGLISH))
        assertEquals("Gelap", ThemeMode.DARK.localizedLabel(AppLanguage.INDONESIAN))
        assertEquals("Light", ThemeMode.LIGHT.localizedLabel(AppLanguage.ENGLISH))
        assertEquals("Terang", ThemeMode.LIGHT.localizedLabel(AppLanguage.INDONESIAN))
    }

    @Test
    fun localizesDeckBlocksAndRespectsCustomTitle() {
        val defaultBlock = UserDeckBlock(
            id = "b1",
            topic = DeckTopic.N5_VOCAB,
            activityType = DeckActivityType.FLASHCARD,
            dailyTarget = 15,
            sortOrder = 0,
        )
        assertEquals("N5 Vocabulary · Flashcards", defaultBlock.localizedDisplayTitle(AppLanguage.ENGLISH))
        assertEquals("Kosakata N5 · Kartu Belajar", defaultBlock.localizedDisplayTitle(AppLanguage.INDONESIAN))

        val reviewBlock = UserDeckBlock(
            id = "b2",
            topic = DeckTopic.ALL_REVIEW,
            activityType = DeckActivityType.REVIEW,
            dailyTarget = 0,
            sortOrder = 1,
        )
        assertEquals("Today's Review", reviewBlock.localizedDisplayTitle(AppLanguage.ENGLISH))
        assertEquals("Ulasan Hari Ini", reviewBlock.localizedDisplayTitle(AppLanguage.INDONESIAN))

        val customBlock = defaultBlock.copy(customTitle = "My Custom Deck")
        assertEquals("My Custom Deck", customBlock.localizedDisplayTitle(AppLanguage.ENGLISH))
        assertEquals("My Custom Deck", customBlock.localizedDisplayTitle(AppLanguage.INDONESIAN))
    }

    @Test
    fun localizesStarterPacksAndIncludedBlockSpecs() {
        DeckCatalog.starterPacks.forEach { pack ->
            val enTitle = pack.localizedTitle(AppLanguage.ENGLISH)
            val idTitle = pack.localizedTitle(AppLanguage.INDONESIAN)
            val enSub = pack.localizedSubtitle(AppLanguage.ENGLISH)
            val idSub = pack.localizedSubtitle(AppLanguage.INDONESIAN)
            val enDesc = pack.localizedDescription(AppLanguage.ENGLISH)
            val idDesc = pack.localizedDescription(AppLanguage.INDONESIAN)

            assertTrue(enTitle.isNotBlank() && idTitle.isNotBlank())
            assertTrue(enSub.isNotBlank() && idSub.isNotBlank())
            assertTrue(enDesc.isNotBlank() && idDesc.isNotBlank())
            assertNotEquals(enDesc, idDesc)
        }

        val vocabFlashcard = BlockOptionSpec(DeckTopic.N5_VOCAB, DeckActivityType.FLASHCARD)
        assertEquals("N5 Vocabulary · Flashcards", vocabFlashcard.localizedDisplayTitle(AppLanguage.ENGLISH))
        assertEquals("Kosakata N5 · Kartu Belajar", vocabFlashcard.localizedDisplayTitle(AppLanguage.INDONESIAN))

        val reviewSpec = BlockOptionSpec(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW)
        assertEquals("Today's Review", reviewSpec.localizedDisplayTitle(AppLanguage.ENGLISH))
        assertEquals("Ulasan Hari Ini", reviewSpec.localizedDisplayTitle(AppLanguage.INDONESIAN))
    }

    @Test
    fun localizesJlptModulesAndDayHelpers() {
        assertEquals("Vocabulary", JlptModuleType.VOCABULARY.localizedLabel(AppLanguage.ENGLISH))
        assertEquals("Kosakata", JlptModuleType.VOCABULARY.localizedLabel(AppLanguage.INDONESIAN))
        assertEquals("Grammar", JlptModuleType.GRAMMAR.localizedLabel(AppLanguage.ENGLISH))
        assertEquals("Tata Bahasa", JlptModuleType.GRAMMAR.localizedLabel(AppLanguage.INDONESIAN))

        assertEquals("Mon", localizeDayShortLabel("Mon", AppLanguage.ENGLISH))
        assertEquals("Sn", localizeDayShortLabel("Mon", AppLanguage.INDONESIAN))
        assertEquals("Sun", localizeDayShortLabel("Sun", AppLanguage.ENGLISH))
        assertEquals("Mg", localizeDayShortLabel("Sun", AppLanguage.INDONESIAN))

        assertEquals("Wednesday", localizeDayName("Wednesday", AppLanguage.ENGLISH))
        assertEquals("Rabu", localizeDayName("Wednesday", AppLanguage.INDONESIAN))
        assertEquals("Hari ini", localizeDayName("today", AppLanguage.INDONESIAN))
    }

    @Test
    fun formatsStudyStatisticsDatesForBothLanguages() {
        // 2026-12-21 is Monday
        assertEquals(
            "Mon 21 Dec",
            StudyStatisticsCalculator.formatIsoShortHeaderDate("2026-12-21", AppLanguage.ENGLISH),
        )
        assertEquals(
            "Sen 21 Des",
            StudyStatisticsCalculator.formatIsoShortHeaderDate("2026-12-21", AppLanguage.INDONESIAN),
        )
        // 2026-08-17 is Monday
        assertEquals(
            "Mon 17 Aug",
            StudyStatisticsCalculator.formatIsoShortHeaderDate("2026-08-17", AppLanguage.ENGLISH),
        )
        assertEquals(
            "Sen 17 Agu",
            StudyStatisticsCalculator.formatIsoShortHeaderDate("2026-08-17", AppLanguage.INDONESIAN),
        )
        assertEquals(
            "",
            StudyStatisticsCalculator.formatIsoShortHeaderDate("not-a-date", AppLanguage.INDONESIAN),
        )
    }

    @Test
    fun formatsSyncTimestampsAndErrorsForBothLanguages() {
        val now = 1_700_000_000_000L
        assertEquals(
            "Not synced yet",
            SyncTimestampFormatter.formatRelative(null, now, null, AppLanguage.ENGLISH),
        )
        assertEquals(
            "Belum disinkronkan",
            SyncTimestampFormatter.formatRelative(null, now, null, AppLanguage.INDONESIAN),
        )
        assertEquals(
            "Just now",
            SyncTimestampFormatter.formatRelative(now - 20_000L, now, "2026-12-21", AppLanguage.ENGLISH),
        )
        assertEquals(
            "Baru saja",
            SyncTimestampFormatter.formatRelative(now - 20_000L, now, "2026-12-21", AppLanguage.INDONESIAN),
        )
        assertEquals(
            "15m ago",
            SyncTimestampFormatter.formatRelative(now - 15 * 60_000L, now, "2026-12-21", AppLanguage.ENGLISH),
        )
        assertEquals(
            "15 mnt lalu",
            SyncTimestampFormatter.formatRelative(now - 15 * 60_000L, now, "2026-12-21", AppLanguage.INDONESIAN),
        )
        assertEquals(
            "21 Des",
            SyncTimestampFormatter.formatRelative(now - 48 * 3_600_000L, now, "2026-12-21", AppLanguage.INDONESIAN),
        )

        SyncErrorKind.entries.forEach { kind ->
            val en = kind.localizedMessage(AppLanguage.ENGLISH)
            val id = kind.localizedMessage(AppLanguage.INDONESIAN)
            assertTrue(en.isNotBlank())
            assertTrue(id.isNotBlank())
            assertNotEquals(en, id)
        }
    }

    @Test
    fun localizesReminderCopyConfigAndErrors() {
        val disabled = StudyReminderConfig(enabled = false, hour = 20, minute = 0)
        assertEquals("Off", disabled.summaryLabel(AppLanguage.ENGLISH))
        assertEquals("Nonaktif", disabled.summaryLabel(AppLanguage.INDONESIAN))

        val enabled = StudyReminderConfig(enabled = true, hour = 8, minute = 30)
        assertEquals("8:30 AM", enabled.summaryLabel(AppLanguage.ENGLISH))
        assertEquals("8:30 AM", enabled.summaryLabel(AppLanguage.INDONESIAN))

        assertNotEquals(
            StudyReminderCopy.title(AppLanguage.ENGLISH),
            StudyReminderCopy.title(AppLanguage.INDONESIAN),
        )
        assertNotEquals(
            StudyReminderCopy.body(AppLanguage.ENGLISH),
            StudyReminderCopy.body(AppLanguage.INDONESIAN),
        )

        StudyReminderError.entries.forEach { error ->
            val en = error.localizedMessage(AppLanguage.ENGLISH)
            val id = error.localizedMessage(AppLanguage.INDONESIAN)
            assertTrue(en.isNotBlank())
            assertTrue(id.isNotBlank())
            assertNotEquals(en, id)
        }
    }

    @Test
    fun localizesReadingPassageMetadataLabels() {
        val passage = ReadingPassage(
            id = "r1",
            level = JlptLevel.N5,
            unitId = "u1",
            title = "テスト",
            titleReading = "てすと",
            titleEn = "Test",
            category = "Daily Life",
            readingTimeSec = 110,
            paragraphs = emptyList(),
            keyVocabulary = emptyList(),
            questions = listOf(
                ReadingQuestion(
                    id = "q1",
                    promptJp = "?",
                    promptReading = "?",
                    promptEn = "?",
                    options = emptyList(),
                    correctIndex = 0,
                    explanation = "",
                ),
                ReadingQuestion(
                    id = "q2",
                    promptJp = "?",
                    promptReading = "?",
                    promptEn = "?",
                    options = emptyList(),
                    correctIndex = 0,
                    explanation = "",
                ),
            ),
            sortOrder = 1,
        )
        assertEquals("~2 min", passage.localizedReadingTimeLabel(AppLanguage.ENGLISH))
        assertEquals("~2 mnt", passage.localizedReadingTimeLabel(AppLanguage.INDONESIAN))
        assertEquals("2 questions", passage.localizedQuestionCountLabel(AppLanguage.ENGLISH))
        assertEquals("2 soal", passage.localizedQuestionCountLabel(AppLanguage.INDONESIAN))
    }
}
