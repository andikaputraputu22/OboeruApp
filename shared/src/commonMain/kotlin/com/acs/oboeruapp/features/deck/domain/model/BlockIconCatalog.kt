package com.acs.oboeruapp.features.deck.domain.model

const val BLOCK_CUSTOM_TITLE_MAX_LENGTH: Int = 40

enum class BlockVectorIcon(
    val key: String,
    val contentDescription: String,
) {
    BOOK(key = "book", contentDescription = "Book"),
    VOCABULARY(key = "vocabulary", contentDescription = "Flashcards"),
    KANJI(key = "kanji", contentDescription = "Kanji"),
    GRAMMAR(key = "grammar", contentDescription = "Grammar"),
    TIMER(key = "timer", contentDescription = "Timer"),
    STAR(key = "star", contentDescription = "Star"),
    CHART(key = "chart", contentDescription = "Progress"),
    LANGUAGE(key = "language", contentDescription = "Language"),
    QUESTION(key = "question", contentDescription = "Quiz"),
    VOLUME(key = "volume", contentDescription = "Audio"),
    PALETTE(key = "palette", contentDescription = "Palette"),
    PLAY(key = "play", contentDescription = "Play"),
}

sealed interface BlockIconSpec {
    data class Vector(val icon: BlockVectorIcon) : BlockIconSpec
    data class Emoji(val glyph: String) : BlockIconSpec

    fun encode(): String = when (this) {
        is Vector -> "${BlockIconCatalog.VECTOR_PREFIX}${icon.key}"
        is Emoji -> "${BlockIconCatalog.EMOJI_PREFIX}$glyph"
    }
}

object BlockIconCatalog {
    const val VECTOR_PREFIX: String = "icon:"
    const val EMOJI_PREFIX: String = "emoji:"

    val vectorIcons: List<BlockVectorIcon> = BlockVectorIcon.entries

    val emojis: List<String> = listOf(
        // Study & focus
        "📚", "📖", "✏️", "📝", "📓", "🧠",
        "🎯", "💡", "⭐", "🌟", "🔥", "⚡",
        "⏱️", "🎧", "💬", "🔖", "🏆", "✅",
        // Smileys & expressions
        "😀", "😄", "😊", "😁", "🥰", "😍",
        "🤩", "😎", "🤓", "🥳", "😌", "🙂",
        "🤔", "😮", "😅", "😂", "😭", "😢",
        "😔", "😴", "🤯", "😤", "😠", "😡",
        // Japan & culture
        "🗾", "⛩️", "🌸", "🎴", "🍵", "🍜",
        "🍣", "🍙", "🍡", "🍱", "🧋", "☕",
        "🎏", "🏮", "🗻", "🎌", "🎍", "🐱",
        // Gestures & vibes
        "💪", "👍", "👏", "🙌", "🙏", "✌️",
        "❤️", "💙", "💚", "✨", "🎵", "🚀",
    )

    private val vectorByKey: Map<String, BlockVectorIcon> =
        vectorIcons.associateBy { it.key }

    private val emojiSet: Set<String> = emojis.toSet()

    fun parse(raw: String?): BlockIconSpec? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            value.startsWith(VECTOR_PREFIX) -> {
                val key = value.removePrefix(VECTOR_PREFIX).lowercase()
                vectorByKey[key]?.let { BlockIconSpec.Vector(it) }
            }
            value.startsWith(EMOJI_PREFIX) -> {
                val glyph = value.removePrefix(EMOJI_PREFIX)
                if (glyph in emojiSet) BlockIconSpec.Emoji(glyph) else null
            }
            else -> null
        }
    }

    fun normalize(raw: String?): String? = parse(raw)?.encode()
}

fun normalizeCustomBlockTitle(raw: String?): String? =
    raw?.replace("\r", "")
        ?.replace("\n", " ")
        ?.trim()
        ?.take(BLOCK_CUSTOM_TITLE_MAX_LENGTH)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

fun <T> List<T>.moveItem(fromIndex: Int, toIndex: Int): List<T> {
    if (fromIndex == toIndex || fromIndex !in indices || toIndex !in indices) return this
    return toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
}
