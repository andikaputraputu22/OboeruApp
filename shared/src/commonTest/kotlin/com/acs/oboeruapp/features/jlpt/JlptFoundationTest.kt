package com.acs.oboeruapp.features.jlpt

import com.acs.oboeruapp.core.designsystem.components.shouldDisplayFurigana
import com.acs.oboeruapp.core.domain.entitlement.EntitlementProvider
import com.acs.oboeruapp.core.domain.entitlement.OpenBetaEntitlementProvider
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JlptFoundationTest {

    @Test
    fun parsesAllStudyItemTypesWithSafeFallback() {
        assertEquals(StudyItemType.KANA, StudyItemType.fromString("kana"))
        assertEquals(StudyItemType.VOCAB, StudyItemType.fromString("VOCAB"))
        assertEquals(StudyItemType.KANJI, StudyItemType.fromString("Kanji"))
        assertEquals(StudyItemType.GRAMMAR, StudyItemType.fromString("grammar"))
        assertEquals(StudyItemType.READING, StudyItemType.fromString("reading"))
        assertEquals(StudyItemType.KANA, StudyItemType.fromString("UNKNOWN_FUTURE_TYPE"))
    }

    @Test
    fun parsesJlptLevelsAndModulesSafely() {
        assertEquals(JlptLevel.N5, JlptLevel.fromString("n5"))
        assertEquals(JlptLevel.N1, JlptLevel.fromString("N1"))
        assertEquals(JlptLevel.N5, JlptLevel.fromString(null))
        assertEquals(JlptLevel.N5, JlptLevel.fromString("INVALID"))

        assertEquals(JlptModuleType.VOCABULARY, JlptModuleType.fromString("vocabulary"))
        assertEquals(JlptModuleType.KANJI, JlptModuleType.fromString("KANJI"))
        assertEquals(JlptModuleType.GRAMMAR, JlptModuleType.fromString("Grammar"))
        assertEquals(JlptModuleType.VOCABULARY, JlptModuleType.fromString(null))

        assertEquals(
            listOf(JlptModuleType.VOCABULARY, JlptModuleType.KANJI, JlptModuleType.GRAMMAR),
            JlptModuleType.coreModules,
        )
        assertEquals(
            listOf(
                JlptModuleType.VOCABULARY,
                JlptModuleType.KANJI,
                JlptModuleType.GRAMMAR,
                JlptModuleType.READING,
            ),
            JlptModuleType.activeModules,
        )
        assertEquals(
            listOf(JlptModuleType.LISTENING),
            JlptModuleType.upcomingModules,
        )
    }

    @Test
    fun computesUnitProgressAndCompletionAccurately() {
        val unit = CurriculumUnit(
            id = "n5_vocab_u1",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.VOCABULARY,
            unitNumber = 1,
            title = "Greetings & Essentials",
            subtitle = "Everyday greetings",
            itemCount = 20,
            isFree = true,
            sortOrder = 0,
        )

        val empty = CurriculumUnitWithProgress(unit = unit, masteredCount = 0, actualItemCount = 20)
        assertEquals(0f, empty.progressFraction)
        assertEquals(0, empty.masteryPercent)
        assertFalse(empty.isCompleted)

        val half = CurriculumUnitWithProgress(unit = unit, masteredCount = 10, actualItemCount = 20)
        assertEquals(0.5f, half.progressFraction)
        assertEquals(50, half.masteryPercent)
        assertFalse(half.isCompleted)

        val done = CurriculumUnitWithProgress(unit = unit, masteredCount = 20, actualItemCount = 20)
        assertEquals(1f, done.progressFraction)
        assertEquals(100, done.masteryPercent)
        assertTrue(done.isCompleted)

        val zeroTotal = CurriculumUnitWithProgress(
            unit = unit.copy(itemCount = 0),
            masteredCount = 0,
            actualItemCount = 0,
        )
        assertEquals(0f, zeroTotal.progressFraction)
        assertFalse(zeroTotal.isCompleted)
    }

    @Test
    fun computesModuleSummaryProgressSafely() {
        val emptySummary = JlptModuleSummary(JlptLevel.N5, JlptModuleType.VOCABULARY)
        assertEquals(0f, emptySummary.progressFraction)
        assertEquals(0, emptySummary.masteryPercent)

        val partialSummary = JlptModuleSummary(
            level = JlptLevel.N5,
            moduleType = JlptModuleType.KANJI,
            masteredCount = 20,
            learningCount = 5,
            totalCount = 80,
            unitCount = 8,
        )
        assertEquals(0.25f, partialSummary.progressFraction)
        assertEquals(25, partialSummary.masteryPercent)
    }

    @Test
    fun enforcesEntitlementAccessRules() {
        val openBeta = OpenBetaEntitlementProvider()
        assertTrue(openBeta.canAccessUnit(isFree = true))
        assertTrue(openBeta.canAccessUnit(isFree = false))

        val freeOnlyUser = object : EntitlementProvider {
            override val isPro: StateFlow<Boolean> = MutableStateFlow(false)
        }
        assertTrue(freeOnlyUser.canAccessUnit(isFree = true))
        assertFalse(freeOnlyUser.canAccessUnit(isFree = false))
    }

    @Test
    fun hidesRedundantFuriganaForPureKanaWords() {
        assertTrue(shouldDisplayFurigana(word = "日本", reading = "にほん", showFurigana = true))
        assertFalse(shouldDisplayFurigana(word = "日本", reading = "にほん", showFurigana = false))
        assertFalse(shouldDisplayFurigana(word = "ありがとう", reading = "ありがとう", showFurigana = true))
        assertFalse(shouldDisplayFurigana(word = "日本", reading = "   ", showFurigana = true))
    }
}
