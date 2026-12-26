package com.hesamsharifi.think.data.words

import android.content.Context
import com.hesamsharifi.think.core.common.PersianUtils

/**
 * Loads and normalizes the bundled Persian word bank (300+ unique single-token words).
 * Provides safe fallback if called in a pure JVM environment without Android assets.
 */
object PersianWordBank {
    private const val ASSET_FILE = "persian_words.txt"

    @Volatile
    private var cachedWords: List<String>? = null

    fun loadWords(context: Context): List<String> {
        cachedWords?.let { return it }
        synchronized(this) {
            cachedWords?.let { return it }
            val loaded = runCatching {
                context.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).useLines { lines ->
                    parseCleanSingleTokenWords(lines.toList())
                }
            }.getOrDefault(fallbackWords)
            val result = if (loaded.isNotEmpty()) loaded else fallbackWords
            cachedWords = result
            return result
        }
    }

    /**
     * Parses raw word lines into unique, normalized single-token Persian words
     * (rejecting blanks, spaces, and ZWNJ compound words so tile games stay unambiguous).
     */
    fun parseCleanSingleTokenWords(rawLines: List<String>): List<String> {
        val seen = HashSet<String>()
        val result = ArrayList<String>(rawLines.size)
        for (line in rawLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.any { it.isWhitespace() } || '\u200C' in trimmed) continue
            val normalized = PersianUtils.normalizePersianWord(trimmed, stripZeroWidthAndSpaces = true)
            if (normalized.length < 2) continue
            if (seen.add(normalized)) {
                result.add(normalized)
            }
        }
        return result
    }

    /**
     * Builds an anagram index mapping canonical letter-frequency signature -> all valid words.
     */
    fun buildAnagramIndex(words: List<String>): Map<String, Set<String>> {
        val index = HashMap<String, MutableSet<String>>()
        for (word in words) {
            val norm = PersianUtils.normalizePersianWord(word, stripZeroWidthAndSpaces = true)
            if (norm.isEmpty()) continue
            val key = PersianUtils.anagramKey(norm)
            index.getOrPut(key) { LinkedHashSet() }.add(norm)
        }
        return index
    }

    /**
     * Words of ideal length (3..6 letters) for Scrambled Word puzzles.
     */
    fun scrambleCandidates(words: List<String>): List<String> {
        val filtered = words.filter { it.length in 3..6 }
        return if (filtered.isNotEmpty()) filtered else words
    }

    /**
     * Minimal emergency fallback used only if asset loading unexpectedly fails.
     */
    val fallbackWords: List<String> = listOf(
        "کتاب", "درخت", "باران", "آفتاب", "خورشید", "ستاره", "دریا", "کوه", "بهار", "پاییز",
        "دوست", "خانه", "مدرسه", "گل", "سبز", "آبی", "قرمز", "زرد", "مداد", "دفتر",
        "کلید", "لیوان", "سیب", "انار", "پنجره", "ساعت", "کبوتر", "پروانه", "آرام", "امید"
    )
}
