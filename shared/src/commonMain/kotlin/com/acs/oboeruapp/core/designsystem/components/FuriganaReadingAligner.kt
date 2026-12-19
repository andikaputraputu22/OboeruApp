package com.acs.oboeruapp.core.designsystem.components

data class RubySegment(
    val base: String,
    val ruby: String? = null,
    val isHighlighted: Boolean = false,
)

/**
 * Pure-KMP aligner that pairs Kanji runs in Japanese text with their exact furigana
 * readings so Compose can render true inline interlinear ruby (`FlowRow` with bottom alignment).
 *
 * Future JLPT N4–N1 roadmap note:
 * For N4–N1 content packs (longer sentences and multi-Kanji compounds), store pre-annotated
 * per-word ruby markup (e.g., `毎日[まいにち]六時[ろくじ]半[はん]`) or token arrays in the content
 * JSON and add a parser here emitting the same `List<RubySegment>` — no UI changes needed.
 */
object FuriganaReadingAligner {

    private const val MAX_DP_CELLS = 50_000
    private const val IDEAL_KANA_PER_KANJI = 2
    private val TRAILING_ATTACH_CHARS = setOf(
        '。', '、', '？', '！', '」', '』', '）', '】', '・', '…', 'ー', ',', '.', '?', '!', ')',
        'っ', 'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ',
        'ッ', 'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ',
    )

    fun alignRuby(
        original: String,
        reading: String,
    ): List<RubySegment> {
        if (original.isEmpty()) return emptyList()
        if (reading.isBlank() || reading.trim() == original.trim()) {
            return listOf(RubySegment(base = original, ruby = null))
        }

        val tokens = tokenize(original)
        if (tokens.none { it.isKanji }) {
            return listOf(RubySegment(base = original, ruby = null))
        }
        if (tokens.size == 1 && tokens[0].isKanji) {
            return listOf(RubySegment(base = original, ruby = reading))
        }

        val normalizedReading = normalizeForMatch(reading)
        if (tokens.size.toLong() * (normalizedReading.length.toLong() + 1L) > MAX_DP_CELLS) {
            return listOf(RubySegment(base = original, ruby = reading))
        }

        val aligned = solveDp(
            tokens = tokens,
            reading = reading,
            normalizedReading = normalizedReading,
            requireMinPerKanji = true,
        ) ?: solveDp(
            tokens = tokens,
            reading = reading,
            normalizedReading = normalizedReading,
            requireMinPerKanji = false,
        )

        return aligned ?: listOf(RubySegment(base = original, ruby = reading))
    }

    /**
     * Aligns a cloze sentence containing [blankMarker] (default `"___"`) by aligning the
     * prefix and suffix independently and marking [replacementDisplay] as highlighted.
     */
    fun alignClozeRuby(
        templateJp: String,
        templateReading: String,
        replacementDisplay: String,
        replacementReading: String = replacementDisplay,
        blankMarker: String = "___",
    ): List<RubySegment> {
        val jpIdx = templateJp.indexOf(blankMarker)
        val readingIdx = templateReading.indexOf(blankMarker)
        if (jpIdx < 0 || readingIdx < 0) {
            return alignRuby(templateJp, templateReading)
        }

        val beforeJp = templateJp.substring(0, jpIdx)
        val afterJp = templateJp.substring(jpIdx + blankMarker.length)
        val beforeReading = templateReading.substring(0, readingIdx)
        val afterReading = templateReading.substring(readingIdx + blankMarker.length)

        val result = ArrayList<RubySegment>()
        if (beforeJp.isNotEmpty()) {
            result.addAll(alignRuby(beforeJp, beforeReading))
        }
        if (replacementDisplay.isNotEmpty()) {
            val blankSegments = alignRuby(replacementDisplay, replacementReading)
                .map { it.copy(isHighlighted = true) }
            result.addAll(blankSegments)
        }
        if (afterJp.isNotEmpty()) {
            result.addAll(alignRuby(afterJp, afterReading))
        }
        return result
    }

    /**
     * Splits literal (non-ruby) segments into wrappable units for [FlowRow] so sentences
     * wrap naturally at any line width while keeping Kanji+ruby pairs, ASCII/digit tokens,
     * and highlighted blanks intact and preventing trailing punctuation from orphaning.
     */
    fun toWrappableUnits(segments: List<RubySegment>): List<RubySegment> {
        val units = ArrayList<RubySegment>(segments.size * 2)
        for (segment in segments) {
            if (segment.base.isEmpty()) continue
            if (segment.ruby != null || segment.isHighlighted) {
                units.add(segment)
                continue
            }

            val text = segment.base
            var i = 0
            while (i < text.length) {
                val ch = text[i]
                if (isAsciiTokenChar(ch)) {
                    var j = i + 1
                    while (j < text.length && isAsciiTokenChar(text[j])) {
                        j++
                    }
                    units.add(RubySegment(base = text.substring(i, j), ruby = null))
                    i = j
                } else if (ch in TRAILING_ATTACH_CHARS && units.isNotEmpty()) {
                    val prev = units.last()
                    if (prev.ruby == null && !prev.isHighlighted) {
                        units[units.lastIndex] = prev.copy(base = prev.base + ch)
                    } else {
                        units.add(RubySegment(base = ch.toString(), ruby = null))
                    }
                    i++
                } else {
                    units.add(RubySegment(base = ch.toString(), ruby = null))
                    i++
                }
            }
        }
        return units
    }

    private data class Token(
        val isKanji: Boolean,
        val text: String,
        val normalized: String,
    )

    private data class DpEntry(
        val cost: Long,
        val segments: List<RubySegment>,
    )

    private fun solveDp(
        tokens: List<Token>,
        reading: String,
        normalizedReading: String,
        requireMinPerKanji: Boolean,
    ): List<RubySegment>? {
        val tokenCount = tokens.size
        val readingLength = normalizedReading.length
        val stride = readingLength + 1
        val visited = BooleanArray((tokenCount + 1) * stride)
        val cache = arrayOfNulls<DpEntry>((tokenCount + 1) * stride)

        fun solve(tIdx: Int, rIdx: Int): DpEntry? {
            val stateKey = tIdx * stride + rIdx
            if (visited[stateKey]) return cache[stateKey]
            visited[stateKey] = true

            if (tIdx == tokenCount) {
                val done = if (rIdx == readingLength) DpEntry(0L, emptyList()) else null
                cache[stateKey] = done
                return done
            }

            val token = tokens[tIdx]
            val result: DpEntry? = if (!token.isKanji) {
                val lit = token.normalized
                if (normalizedReading.startsWith(lit, startIndex = rIdx)) {
                    val tail = solve(tIdx + 1, rIdx + lit.length)
                    if (tail != null) {
                        val segment = RubySegment(base = token.text, ruby = null)
                        DpEntry(
                            cost = tail.cost,
                            segments = buildList(tail.segments.size + 1) {
                                add(segment)
                                addAll(tail.segments)
                            },
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
            } else {
                val minLen = if (requireMinPerKanji) token.text.length else 1
                val idealLen = token.text.length * IDEAL_KANA_PER_KANJI

                if (tIdx == tokenCount - 1) {
                    val spanLen = readingLength - rIdx
                    if (spanLen >= minLen) {
                        val diff = (spanLen - idealLen).toLong()
                        DpEntry(
                            cost = diff * diff,
                            segments = listOf(
                                RubySegment(
                                    base = token.text,
                                    ruby = reading.substring(rIdx),
                                )
                            ),
                        )
                    } else {
                        null
                    }
                } else {
                    val nextLit = tokens[tIdx + 1].normalized
                    var best: DpEntry? = null
                    var searchFrom = rIdx + minLen
                    while (searchFrom <= readingLength - nextLit.length) {
                        val pos = normalizedReading.indexOf(nextLit, startIndex = searchFrom)
                        if (pos < 0) break
                        val tail = solve(tIdx + 1, pos)
                        if (tail != null) {
                            val spanLen = pos - rIdx
                            val diff = (spanLen - idealLen).toLong()
                            val totalCost = diff * diff + tail.cost
                            if (best == null || totalCost < best.cost) {
                                val segment = RubySegment(
                                    base = token.text,
                                    ruby = reading.substring(rIdx, pos),
                                )
                                best = DpEntry(
                                    cost = totalCost,
                                    segments = buildList(tail.segments.size + 1) {
                                        add(segment)
                                        addAll(tail.segments)
                                    },
                                )
                            }
                        }
                        searchFrom = pos + 1
                    }
                    best
                }
            }

            cache[stateKey] = result
            return result
        }

        return solve(0, 0)?.segments
    }

    private fun tokenize(original: String): List<Token> {
        val result = ArrayList<Token>()
        var i = 0
        while (i < original.length) {
            val kanji = isKanjiChar(original[i])
            var j = i + 1
            while (j < original.length && isKanjiChar(original[j]) == kanji) {
                j++
            }
            val slice = original.substring(i, j)
            result.add(
                Token(
                    isKanji = kanji,
                    text = slice,
                    normalized = if (kanji) slice else normalizeForMatch(slice),
                )
            )
            i = j
        }
        return result
    }

    private fun isKanjiChar(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x4E00..0x9FFF) ||
            (code in 0x3400..0x4DBF) ||
            ch == '々' || ch == 'ヶ' || ch == 'ヵ' || ch == '〆'
    }

    private fun isAsciiTokenChar(ch: Char): Boolean =
        ch in '0'..'9' || ch in 'A'..'Z' || ch in 'a'..'z' || ch == '_' || ch == ':' || ch == '-'

    private fun normalizeForMatch(text: String): String = buildString(text.length) {
        for (ch in text) {
            val code = ch.code
            val normalized = when {
                code in 0x30A1..0x30F6 -> (code - 0x60).toChar()
                code in 0xFF10..0xFF19 -> (code - 0xFF10 + '0'.code).toChar()
                else -> ch
            }
            append(normalized)
        }
    }
}
