/*
 * BeatBox (Neuro)
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.lyrics

/**
 * Pure-Kotlin offline script transliterator for lyrics romanization.
 *
 * Supports Korean (Hangul Revised Romanization), Japanese (Hiragana & Katakana Hepburn),
 * Cyrillic (Russian/Ukrainian/Bulgarian/Serbian), and Greek.
 * Purely Latin text (including Turkish, English, Spanish, etc.) returns `null` so
 * Latin lyrics are never duplicated.
 */
object LyricsRomanizer {

    // --- Korean Hangul Jamo tables (Revised Romanization) ---
    private val HANGUL_INITIAL = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp",
        "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h",
    )
    private val HANGUL_MEDIAL = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa",
        "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i",
    )
    private val HANGUL_FINAL = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l",
        "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t",
    )

    // --- Japanese Kana Hepburn tables ---
    private val KANA_DIGRAPHS = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
        "てぃ" to "ti", "でぃ" to "di", "とぅ" to "tu", "どぅ" to "du",
        "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
    )

    private val KANA_SINGLES = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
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
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'ゐ' to "wi", 'ゑ' to "we", 'を' to "wo", 'ん' to "n",
        'ゔ' to "vu",
    )

    // --- Cyrillic transliteration ---
    private val CYRILLIC_MAP = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d",
        'е' to "e", 'ё' to "yo", 'ж' to "zh", 'з' to "z", 'и' to "i",
        'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n",
        'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t",
        'у' to "u", 'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch",
        'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "'",
        'э' to "e", 'ю' to "yu", 'я' to "ya",
        // Ukrainian / Belarusian / Serbian extras
        'є' to "ye", 'і' to "i", 'ї' to "yi", 'ґ' to "g", 'ў' to "w",
        'ђ' to "dj", 'ј' to "j", 'љ' to "lj", 'њ' to "nj", 'ћ' to "c", 'џ' to "dz",
    )

    // --- Greek transliteration ---
    private val GREEK_MAP = mapOf(
        'α' to "a", 'ά' to "a", 'β' to "v", 'γ' to "g", 'δ' to "d",
        'ε' to "e", 'έ' to "e", 'ζ' to "z", 'η' to "i", 'ή' to "i",
        'θ' to "th", 'ι' to "i", 'ί' to "i", 'ϊ' to "i", 'ΐ' to "i",
        'κ' to "k", 'λ' to "l", 'μ' to "m", 'ν' to "n", 'ξ' to "x",
        'ο' to "o", 'ό' to "o", 'π' to "p", 'ρ' to "r", 'σ' to "s",
        'ς' to "s", 'τ' to "t", 'υ' to "y", 'ύ' to "y", 'ϋ' to "y", 'ΰ' to "y",
        'φ' to "f", 'χ' to "ch", 'ψ' to "ps", 'ω' to "o", 'ώ' to "o",
    )

    private fun toHiragana(ch: Char): Char =
        if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch

    /** Returns `true` when [text] contains Hangul, Kana, Cyrillic, or Greek letters. */
    fun hasRomanizableScript(text: String): Boolean = text.any { ch ->
        val h = toHiragana(ch)
        ch in '\uAC00'..'\uD7A3' ||
            h in KANA_SINGLES ||
            ch == 'っ' || ch == 'ッ' ||
            ch.lowercaseChar() in CYRILLIC_MAP ||
            ch.lowercaseChar() in GREEK_MAP
    }

    /**
     * Romanizes non-Latin scripts in [text].
     * Returns `null` when [text] contains no supported non-Latin script or
     * when the result equals the trimmed original text.
     */
    fun romanize(text: String): String? {
        if (text.isBlank() || !hasRomanizableScript(text)) return null
        val out = StringBuilder(text.length * 2)
        var i = 0
        var doubleNextConsonant = false

        while (i < text.length) {
            val ch = text[i]

            // Japanese long vowel mark ー
            if (ch == 'ー') {
                val lastVowel = out.lastOrNull()?.takeIf { it in "aeiouAEIOU" }
                if (lastVowel != null) out.append(lastVowel)
                i++
                continue
            }

            // Japanese small tsu っ / ッ doubles next consonant
            if (ch == 'っ' || ch == 'ッ') {
                doubleNextConsonant = true
                i++
                continue
            }

            // Korean Hangul syllable block decomposition
            if (ch in '\uAC00'..'\uD7A3') {
                val code = ch.code - 0xAC00
                val initial = code / 588
                val medial = (code % 588) / 28
                val finalIndex = code % 28
                out.append(HANGUL_INITIAL[initial])
                out.append(HANGUL_MEDIAL[medial])
                out.append(HANGUL_FINAL[finalIndex])
                doubleNextConsonant = false
                i++
                continue
            }

            // Japanese Kana digraphs (2 chars)
            val h1 = toHiragana(ch)
            if (i + 1 < text.length) {
                val h2 = toHiragana(text[i + 1])
                val pair = "$h1$h2"
                val digraph = KANA_DIGRAPHS[pair]
                if (digraph != null) {
                    if (doubleNextConsonant && digraph.isNotEmpty() && digraph[0] !in "aeiou") {
                        out.append(digraph[0])
                    }
                    doubleNextConsonant = false
                    out.append(digraph)
                    i += 2
                    continue
                }
            }

            // Japanese single Kana
            val singleKana = KANA_SINGLES[h1]
            if (singleKana != null) {
                if (doubleNextConsonant && singleKana.isNotEmpty() && singleKana[0] !in "aeiou") {
                    out.append(if (singleKana.startsWith("ch")) 't' else singleKana[0])
                }
                doubleNextConsonant = false
                out.append(singleKana)
                i++
                continue
            }

            // Cyrillic
            val lower = ch.lowercaseChar()
            val cyr = CYRILLIC_MAP[lower]
            if (cyr != null) {
                doubleNextConsonant = false
                if (ch.isUpperCase() && cyr.isNotEmpty()) {
                    out.append(cyr[0].uppercaseChar()).append(cyr.substring(1))
                } else {
                    out.append(cyr)
                }
                i++
                continue
            }

            // Greek
            val grk = GREEK_MAP[lower]
            if (grk != null) {
                doubleNextConsonant = false
                if (ch.isUpperCase() && grk.isNotEmpty()) {
                    out.append(grk[0].uppercaseChar()).append(grk.substring(1))
                } else {
                    out.append(grk)
                }
                i++
                continue
            }

            doubleNextConsonant = false
            out.append(ch)
            i++
        }

        val result = out.toString().replace(Regex("""[ \t]+"""), " ").trim()
        return result.takeIf { it.isNotEmpty() && !it.equals(text.trim(), ignoreCase = true) }
    }

    /** Populates [SyncedLyricsLine.romanization] for lines missing provider romanization. */
    fun enrichWithRomanization(lyrics: SyncedLyrics): SyncedLyrics {
        var changed = false
        val updated = lyrics.lines.map { line ->
            if (!line.romanization.isNullOrBlank()) {
                line
            } else {
                val rom = romanize(line.text)
                if (rom != null) {
                    changed = true
                    line.copy(romanization = rom)
                } else {
                    line
                }
            }
        }
        return if (changed) lyrics.copy(lines = updated) else lyrics
    }
}
