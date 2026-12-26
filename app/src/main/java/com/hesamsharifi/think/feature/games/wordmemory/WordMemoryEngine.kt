package com.hesamsharifi.think.feature.games.wordmemory

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

data class WordMemoryRound(
    val difficulty: Difficulty,
    val memorizedWords: List<String>,
    val options: List<String>
) {
    val targetCount: Int get() = memorizedWords.size

    fun scoreSelection(selected: Set<String>): Int =
        selected.count { it in memorizedWords }
}

object WordMemoryEngine {
    fun wordCountFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 6
        Difficulty.MEDIUM -> 9
        Difficulty.HARD -> 12
    }

    fun viewDurationMs(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> 4_000L
        Difficulty.MEDIUM -> 5_000L
        Difficulty.HARD -> 6_000L
    }

    fun generateRound(
        difficulty: Difficulty,
        wordBank: List<String>,
        random: RandomSource = RandomSource.Default
    ): WordMemoryRound {
        val unique = wordBank.distinct()
        val count = wordCountFor(difficulty).coerceAtMost(unique.size / 2)
        val picked = random.shuffled(unique).take(count * 2)
        val memorized = picked.take(count)
        val distractors = picked.drop(count)
        val options = random.shuffled(memorized + distractors)
        return WordMemoryRound(difficulty = difficulty, memorizedWords = memorized, options = options)
    }
}
