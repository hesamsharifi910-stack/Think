package com.hesamsharifi.think.feature.games.scrambledword

import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.data.words.PersianWordBank

data class LetterTile(val id: Int, val char: Char)

data class ScrambledPuzzle(
    val sourceWord: String,
    val tiles: List<LetterTile>,
    val anagramSignature: String
)

object ScrambledWordEngine {
    const val TOTAL_PUZZLES = 10
    const val SESSION_LIMIT_MS = 120_000L

    fun generatePuzzles(
        wordBank: List<String>,
        count: Int = TOTAL_PUZZLES,
        random: RandomSource = RandomSource.Default
    ): List<ScrambledPuzzle> {
        val candidates = PersianWordBank.scrambleCandidates(wordBank).distinct()
        val chosen = random.shuffled(candidates).take(count.coerceAtMost(candidates.size))
        return chosen.map { word -> buildPuzzle(word, random) }
    }

    fun buildPuzzle(word: String, random: RandomSource = RandomSource.Default): ScrambledPuzzle {
        val normalized = PersianUtils.normalizePersianWord(word, stripZeroWidthAndSpaces = true)
        val baseChars = normalized.toList()
        var shuffled = random.shuffled(baseChars)
        var attempts = 0
        // Avoid leaving the exact same order when possible
        while (shuffled == baseChars && baseChars.distinct().size > 1 && attempts < 10) {
            shuffled = random.shuffled(baseChars)
            attempts++
        }
        val tiles = shuffled.mapIndexed { idx, ch -> LetterTile(id = idx, char = ch) }
        return ScrambledPuzzle(
            sourceWord = normalized,
            tiles = tiles,
            anagramSignature = PersianUtils.anagramKey(normalized)
        )
    }

    /**
     * Accepts ANY valid dictionary word built from the exact same normalized letter multiset
     * (true anagram support via letter-frequency signature).
     */
    fun isValidAnswer(
        puzzle: ScrambledPuzzle,
        candidateWord: String,
        anagramIndex: Map<String, Set<String>>
    ): Boolean {
        val norm = PersianUtils.normalizePersianWord(candidateWord, stripZeroWidthAndSpaces = true)
        if (norm.length != puzzle.sourceWord.length) return false
        if (PersianUtils.anagramKey(norm) != puzzle.anagramSignature) return false
        val validSet = anagramIndex[puzzle.anagramSignature] ?: return norm == puzzle.sourceWord
        return norm in validSet
    }
}
