package com.acs.oboeruapp.features.review.domain.model

import com.acs.oboeruapp.core.domain.srs.SrsState
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.domain.model.StudyItemType

/**
 * Polymorphic SRS card rendered in the unified Today's Review session across
 * Kana, JLPT Vocabulary, Kanji, and Grammar.
 */
sealed interface ReviewCard {
    val itemType: StudyItemType
    val itemId: String
    val srsState: SrsState
    val nextReviewAt: Long?
    val moduleLabel: String
    val supportsFurigana: Boolean

    fun localizedModuleLabel(language: AppLanguage): String = moduleLabel

    fun withUpdatedSrs(next: SrsState): ReviewCard

    data class Kana(
        val data: KanaItemWithProgress,
    ) : ReviewCard {
        override val itemType: StudyItemType = StudyItemType.KANA
        override val itemId: String = data.item.id
        override val srsState: SrsState
            get() = SrsState(
                status = data.status,
                srsStage = data.srsStage,
                nextReviewAt = data.nextReviewAt,
                correctCount = data.correctCount,
                wrongCount = data.wrongCount,
            )
        override val nextReviewAt: Long? = data.nextReviewAt
        override val moduleLabel: String
            get() = when (data.item.script) {
                KanaScript.HIRAGANA -> "HIRAGANA"
                KanaScript.KATAKANA -> "KATAKANA"
            }
        override val supportsFurigana: Boolean = false

        override fun withUpdatedSrs(next: SrsState): ReviewCard = copy(
            data = data.copy(
                status = next.status,
                srsStage = next.srsStage,
                nextReviewAt = next.nextReviewAt,
                correctCount = next.correctCount,
                wrongCount = next.wrongCount,
            )
        )
    }

    data class Vocab(
        val data: VocabItemWithProgress,
    ) : ReviewCard {
        override val itemType: StudyItemType = StudyItemType.VOCAB
        override val itemId: String = data.item.id
        override val srsState: SrsState
            get() = SrsState(
                status = data.status,
                srsStage = data.srsStage,
                nextReviewAt = data.nextReviewAt,
                correctCount = data.correctCount,
                wrongCount = data.wrongCount,
            )
        override val nextReviewAt: Long? = data.nextReviewAt
        override val moduleLabel: String
            get() = localizedModuleLabel(AppLanguage.DEFAULT)
        override val supportsFurigana: Boolean = true

        override fun localizedModuleLabel(language: AppLanguage): String =
            language.tr("${data.item.level.displayLabel} VOCAB", "KOSAKATA ${data.item.level.displayLabel}")

        override fun withUpdatedSrs(next: SrsState): ReviewCard = copy(
            data = data.copy(
                status = next.status,
                srsStage = next.srsStage,
                nextReviewAt = next.nextReviewAt,
                correctCount = next.correctCount,
                wrongCount = next.wrongCount,
            )
        )
    }

    data class Kanji(
        val data: KanjiItemWithProgress,
    ) : ReviewCard {
        override val itemType: StudyItemType = StudyItemType.KANJI
        override val itemId: String = data.item.id
        override val srsState: SrsState
            get() = SrsState(
                status = data.status,
                srsStage = data.srsStage,
                nextReviewAt = data.nextReviewAt,
                correctCount = data.correctCount,
                wrongCount = data.wrongCount,
            )
        override val nextReviewAt: Long? = data.nextReviewAt
        override val moduleLabel: String
            get() = localizedModuleLabel(AppLanguage.DEFAULT)
        override val supportsFurigana: Boolean = true

        override fun localizedModuleLabel(language: AppLanguage): String =
            language.tr("${data.item.level.displayLabel} KANJI", "KANJI ${data.item.level.displayLabel}")

        override fun withUpdatedSrs(next: SrsState): ReviewCard = copy(
            data = data.copy(
                status = next.status,
                srsStage = next.srsStage,
                nextReviewAt = next.nextReviewAt,
                correctCount = next.correctCount,
                wrongCount = next.wrongCount,
            )
        )
    }

    data class Grammar(
        val data: GrammarItemWithProgress,
    ) : ReviewCard {
        override val itemType: StudyItemType = StudyItemType.GRAMMAR
        override val itemId: String = data.item.id
        override val srsState: SrsState
            get() = SrsState(
                status = data.status,
                srsStage = data.srsStage,
                nextReviewAt = data.nextReviewAt,
                correctCount = data.correctCount,
                wrongCount = data.wrongCount,
            )
        override val nextReviewAt: Long? = data.nextReviewAt
        override val moduleLabel: String
            get() = localizedModuleLabel(AppLanguage.DEFAULT)
        override val supportsFurigana: Boolean = true

        override fun localizedModuleLabel(language: AppLanguage): String =
            language.tr("${data.item.level.displayLabel} GRAMMAR", "TATA BAHASA ${data.item.level.displayLabel}")

        override fun withUpdatedSrs(next: SrsState): ReviewCard = copy(
            data = data.copy(
                status = next.status,
                srsStage = next.srsStage,
                nextReviewAt = next.nextReviewAt,
                correctCount = next.correctCount,
                wrongCount = next.wrongCount,
            )
        )
    }
}
