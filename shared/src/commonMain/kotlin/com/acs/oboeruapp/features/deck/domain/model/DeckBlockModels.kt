package com.acs.oboeruapp.features.deck.domain.model

enum class DeckTopic(
    val title: String,
    val badgeLabel: String,
) {
    HIRAGANA(title = "Hiragana", badgeLabel = "Kana"),
    KATAKANA(title = "Katakana", badgeLabel = "Kana"),
    N5_VOCAB(title = "N5 Vocabulary", badgeLabel = "JLPT N5"),
    N5_KANJI(title = "N5 Kanji", badgeLabel = "JLPT N5"),
    N5_GRAMMAR(title = "N5 Grammar", badgeLabel = "JLPT N5"),
    N5_READING(title = "N5 Reading", badgeLabel = "JLPT N5"),
    ALL_REVIEW(title = "Today's Review", badgeLabel = "SRS");

    val isKana: Boolean
        get() = this == HIRAGANA || this == KATAKANA

    val isJlptN5: Boolean
        get() = this == N5_VOCAB || this == N5_KANJI || this == N5_GRAMMAR || this == N5_READING

    companion object {
        fun fromString(value: String): DeckTopic =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HIRAGANA
    }
}

enum class DeckActivityType(
    val label: String,
    val defaultDailyTarget: Int,
) {
    CHART(label = "Character Table", defaultDailyTarget = 0),
    UNITS(label = "Units", defaultDailyTarget = 0),
    FLASHCARD(label = "Flashcards", defaultDailyTarget = 15),
    QUIZ(label = "Quiz", defaultDailyTarget = 10),
    REVIEW(label = "Review", defaultDailyTarget = 0);

    val supportsDailyGoal: Boolean
        get() = this == FLASHCARD || this == QUIZ

    companion object {
        fun fromString(value: String): DeckActivityType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CHART
    }
}

data class UserDeckBlock(
    val id: String,
    val topic: DeckTopic,
    val activityType: DeckActivityType,
    val dailyTarget: Int,
    val sortOrder: Int,
    val completedToday: Int = 0,
    val dueCount: Int = 0,
    val activeUnitHint: String? = null,
    val activeUnitShortTag: String? = null,
    val activeUnitNumber: Int? = null,
    val activeUnitTitle: String? = null,
    val allUnitsCompleted: Boolean = false,
    val customTitle: String? = null,
    val customIcon: String? = null,
) {
    val isGoalBased: Boolean
        get() = dailyTarget > 0

    val isCompletedToday: Boolean
        get() = isGoalBased && completedToday >= dailyTarget

    val progressFraction: Float?
        get() = if (!isGoalBased) {
            null
        } else {
            (completedToday.toFloat() / dailyTarget.toFloat()).coerceIn(0f, 1f)
        }

    val defaultDisplayTitle: String
        get() = if (activityType == DeckActivityType.REVIEW) {
            topic.title
        } else {
            "${topic.title} · ${activityType.label}"
        }

    val displayTitle: String
        get() = normalizeCustomBlockTitle(customTitle) ?: defaultDisplayTitle

    val hasCustomAppearance: Boolean
        get() = normalizeCustomBlockTitle(customTitle) != null || BlockIconCatalog.parse(customIcon) != null
}

data class RecentActivityDay(
    val isoDate: String,
    val shortLabel: String,
    val dayName: String,
    val completedCount: Int,
    val isToday: Boolean,
) {
    val isActive: Boolean
        get() = completedCount > 0
}

data class DailySummary(
    val completedGoals: Int = 0,
    val totalGoals: Int = 0,
    val completedItemsToday: Int = 0,
    val cappedItemsToday: Int = 0,
    val targetItemsToday: Int = 0,
    val streakDays: Int = 0,
    val recentDays: List<RecentActivityDay> = emptyList(),
) {
    val allGoalsDone: Boolean
        get() = totalGoals > 0 && completedGoals >= totalGoals

    val progressFraction: Float
        get() = when {
            allGoalsDone -> 1f
            targetItemsToday > 0 -> (cappedItemsToday.toFloat() / targetItemsToday.toFloat()).coerceIn(0f, 1f)
            totalGoals > 0 -> (completedGoals.toFloat() / totalGoals.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val activeDaysLast7: Int
        get() = recentDays.count { it.isActive }
}

data class DailyActivityRecord(
    val isoDate: String,
    val completedCount: Int,
)

data class BlockOptionSpec(
    val topic: DeckTopic,
    val activityType: DeckActivityType,
    val defaultTarget: Int = activityType.defaultDailyTarget,
)

data class StarterPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val blocks: List<BlockOptionSpec>,
)

enum class AddBlockScope {
    ALL,
    KANA,
    N5;

    val isScoped: Boolean
        get() = this != ALL
}

object DeckCatalog {

    val selectableTopics: List<DeckTopic> = listOf(
        DeckTopic.HIRAGANA,
        DeckTopic.KATAKANA,
        DeckTopic.N5_VOCAB,
        DeckTopic.N5_KANJI,
        DeckTopic.N5_GRAMMAR,
        DeckTopic.N5_READING,
        DeckTopic.ALL_REVIEW,
    )

    fun topicsForScope(scope: AddBlockScope): List<DeckTopic> =
        when (scope) {
            AddBlockScope.ALL -> selectableTopics
            AddBlockScope.KANA -> selectableTopics.filter { it.isKana }
            AddBlockScope.N5 -> selectableTopics.filter { it.isJlptN5 }
        }

    fun starterPacksForScope(scope: AddBlockScope): List<StarterPack> =
        when (scope) {
            AddBlockScope.ALL -> starterPacks
            AddBlockScope.KANA -> starterPacks.filter { pack ->
                pack.blocks.any { it.topic.isKana }
            }
            AddBlockScope.N5 -> starterPacks.filter { pack ->
                pack.blocks.any { it.topic.isJlptN5 }
            }
        }

    fun activitiesForTopic(topic: DeckTopic): List<DeckActivityType> =
        when (topic) {
            DeckTopic.HIRAGANA,
            DeckTopic.KATAKANA -> listOf(
                DeckActivityType.CHART,
                DeckActivityType.FLASHCARD,
                DeckActivityType.QUIZ,
            )

            DeckTopic.N5_VOCAB,
            DeckTopic.N5_KANJI,
            DeckTopic.N5_GRAMMAR -> listOf(
                DeckActivityType.UNITS,
                DeckActivityType.FLASHCARD,
                DeckActivityType.QUIZ,
            )

            DeckTopic.N5_READING -> listOf(DeckActivityType.UNITS)

            DeckTopic.ALL_REVIEW -> listOf(DeckActivityType.REVIEW)
        }

    val dailyTargetPresets: List<Int> = listOf(5, 10, 15, 20, 30)

    val starterPacks: List<StarterPack> = listOf(
        StarterPack(
            id = "pack_hiragana",
            title = "Hiragana Starter",
            subtitle = "Table, Flashcards & Quiz",
            blocks = listOf(
                BlockOptionSpec(DeckTopic.HIRAGANA, DeckActivityType.CHART),
                BlockOptionSpec(DeckTopic.HIRAGANA, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.HIRAGANA, DeckActivityType.QUIZ),
            ),
        ),
        StarterPack(
            id = "pack_katakana",
            title = "Katakana Starter",
            subtitle = "Table, Flashcards & Quiz",
            blocks = listOf(
                BlockOptionSpec(DeckTopic.KATAKANA, DeckActivityType.CHART),
                BlockOptionSpec(DeckTopic.KATAKANA, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.KATAKANA, DeckActivityType.QUIZ),
            ),
        ),
        StarterPack(
            id = "pack_kana_review",
            title = "Daily Kana Review",
            subtitle = "Hiragana + Katakana Flashcards & SRS",
            blocks = listOf(
                BlockOptionSpec(DeckTopic.HIRAGANA, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.KATAKANA, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW),
            ),
        ),
        StarterPack(
            id = "pack_n5_starter",
            title = "JLPT N5 Starter",
            subtitle = "Vocab & Kanji Flashcards, Grammar Quiz & SRS",
            blocks = listOf(
                BlockOptionSpec(DeckTopic.N5_VOCAB, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.N5_KANJI, DeckActivityType.FLASHCARD),
                BlockOptionSpec(DeckTopic.N5_GRAMMAR, DeckActivityType.QUIZ),
                BlockOptionSpec(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW),
            ),
        ),
        StarterPack(
            id = "pack_n5_units",
            title = "JLPT N5 Curriculum",
            subtitle = "Quick-access Units for Vocab, Kanji & Grammar",
            blocks = listOf(
                BlockOptionSpec(DeckTopic.N5_VOCAB, DeckActivityType.UNITS),
                BlockOptionSpec(DeckTopic.N5_KANJI, DeckActivityType.UNITS),
                BlockOptionSpec(DeckTopic.N5_GRAMMAR, DeckActivityType.UNITS),
                BlockOptionSpec(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW),
            ),
        ),
    )
}
