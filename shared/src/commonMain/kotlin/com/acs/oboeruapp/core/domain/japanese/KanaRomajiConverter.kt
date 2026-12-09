package com.acs.oboeruapp.core.domain.japanese

/**
 * Pure KMP Hepburn romanizer for pure Kana readings (Hiragana & Katakana),
 * such as Kanji On'yomi and Kun'yomi (with optional `.` okurigana markers).
 */
object KanaRomajiConverter {

    private val digraphs: Map<String, String> = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "ぢゃ" to "ja", "ぢゅ" to "ju", "ぢょ" to "jo",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
    )

    private val monographs: Map<Char, String> = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'ゐ' to "i", 'ゑ' to "e", 'を' to "o",
        'ん' to "n",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
    )

    fun toRomaji(kana: String): String {
        val normalized = buildString(kana.length) {
            for (ch in kana) {
                when {
                    ch == '.' || ch == '-' || ch == ' ' -> continue
                    ch in '\u30A1'..'\u30F6' -> append((ch.code - 0x60).toChar()) // Katakana -> Hiragana
                    else -> append(ch)
                }
            }
        }
        if (normalized.isEmpty()) return ""

        val out = StringBuilder(normalized.length * 2)
        var i = 0
        var doubleNextConsonant = false

        while (i < normalized.length) {
            val ch = normalized[i]

            if (ch == 'っ') {
                doubleNextConsonant = true
                i++
                continue
            }

            if (ch == 'ー') {
                val lastVowel = out.lastOrNull()
                if (lastVowel != null && lastVowel in "aiueo") {
                    out.append(lastVowel)
                }
                i++
                continue
            }

            val pair = if (i + 1 < normalized.length) {
                normalized.substring(i, i + 2)
            } else {
                null
            }

            val syllable = if (pair != null && pair in digraphs) {
                i += 2
                digraphs.getValue(pair)
            } else {
                i += 1
                monographs[ch] ?: ch.toString()
            }

            if (doubleNextConsonant && syllable.isNotEmpty()) {
                val first = syllable[0]
                if (first !in "aiueo") {
                    out.append(if (syllable.startsWith("ch")) 't' else first)
                }
                doubleNextConsonant = false
            }

            out.append(syllable)
        }

        return out.toString()
    }
}
