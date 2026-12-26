package com.hesamsharifi.think.core.common

import java.text.Normalizer
import kotlin.math.roundToInt

/**
 * Utilities for Persian numeral formatting, text normalization, and anagram signatures.
 */
object PersianUtils {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                in '٠'..'٩' -> sb.append(persianDigits[ch - '٠'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun toPersianDigits(value: Long): String = toPersianDigits(value.toString())

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatSeconds(millis: Long, showDecimal: Boolean = true): String {
        val safeMillis = millis.coerceAtLeast(0L)
        return if (showDecimal) {
            val tenths = (safeMillis / 100L)
            val secs = tenths / 10L
            val dec = tenths % 10L
            toPersianDigits("$secs.$dec ثانیه")
        } else {
            val secs = (safeMillis / 1000.0).roundToInt()
            toPersianDigits("$secs ثانیه")
        }
    }

    fun formatClock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        val secStr = if (secs < 10) "0$secs" else "$secs"
        return if (mins > 0) toPersianDigits("$mins:$secStr") else toPersianDigits("$secs")
    }

    fun formatPercent(value: Double): String {
        val pct = (value * 100.0).roundToInt().coerceIn(0, 100)
        return toPersianDigits("$pct٪")
    }

    /**
     * Normalizes Persian text by unifying Arabic Yeh/Kaf, removing diacritics/tatweel,
     * stripping ZWNJ and whitespace when requested, and unifying Alef variants.
     */
    fun normalizePersianWord(raw: String, stripZeroWidthAndSpaces: Boolean = true): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFC)
        val sb = StringBuilder(nfd.length)
        for (ch in nfd) {
            val mapped = when (ch) {
                '\u064A', '\u0649', '\u06D0', '\u06D2', '\u0626' -> 'ی' // Arabic Yeh variants -> Persian ی
                '\u0643', '\u06A9' -> 'ک' // Arabic Kaf -> Persian ک
                '\u0622', '\u0623', '\u0625', '\u0671' -> 'ا' // Alef variants -> ا (keep آ? No, unify carefully below)
                '\u0629' -> 'ه' // Ta Marbuta -> ه
                '\u0624' -> 'و' // Waw with Hamza -> و
                '\u0640' -> continue // Tatweel
                '\u200C', '\u200D', '\u200E', '\u200F', '\uFEFF' -> {
                    if (stripZeroWidthAndSpaces) continue else '\u200C'
                }
                else -> {
                    // Skip Arabic combining diacritics (Fatha, Kasra, Damma, Shadda, Sukun, etc.)
                    if (ch in '\u064B'..'\u065F' || ch == '\u0670' || ch in '\u0610'..'\u061A') {
                        continue
                    }
                    if (stripZeroWidthAndSpaces && ch.isWhitespace()) {
                        continue
                    }
                    ch
                }
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    /**
     * Normalized letter-frequency multiset map for reliable Persian anagram matching.
     */
    fun letterFrequencySignature(word: String): Map<Char, Int> {
        val normalized = normalizePersianWord(word, stripZeroWidthAndSpaces = true)
        val counts = HashMap<Char, Int>()
        for (ch in normalized) {
            counts[ch] = (counts[ch] ?: 0) + 1
        }
        return counts
    }

    /**
     * Deterministic canonical string key built from sorted (char, count) pairs.
     */
    fun anagramKey(word: String): String {
        val freq = letterFrequencySignature(word)
        return freq.entries
            .sortedBy { it.key.code }
            .joinToString(separator = "|") { "${it.key}:${it.value}" }
    }

    fun isSameLetterMultiset(first: String, second: String): Boolean {
        return letterFrequencySignature(first) == letterFrequencySignature(second)
    }

    /**
     * Strictly parses Persian or ASCII integer digits only (no negative sign).
     */
    fun parseUnsignedDigits(input: String): String {
        val ascii = toAsciiDigits(input)
        return ascii.filter { it in '0'..'9' }
    }

    /**
     * Convenience to match Arabic digits check in tests.
     */
    fun containsOnlyPersianOrAsciiDigits(input: String): Boolean =
        input.all { it in '0'..'9' || it in persianDigits || it in arabicIndicDigits }
}
