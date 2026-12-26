package com.hesamsharifi.think.feature.games.numbermemory

import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

object NumberMemoryEngine {
    const val INITIAL_DIGITS = 3

    fun displayDurationMs(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> 3_000L
        Difficulty.MEDIUM -> 2_000L
        Difficulty.HARD -> 1_500L
    }

    fun requiresReverse(difficulty: Difficulty): Boolean = difficulty == Difficulty.HARD

    /**
     * Generates a random digit string of [length] with NO leading zero.
     */
    fun generateNumber(length: Int, random: RandomSource = RandomSource.Default): String {
        val safeLen = length.coerceAtLeast(INITIAL_DIGITS)
        val sb = StringBuilder(safeLen)
        sb.append(random.nextInt(1, 10))
        repeat(safeLen - 1) {
            sb.append(random.nextInt(0, 10))
        }
        return sb.toString()
    }

    fun expectedAnswer(displayed: String, difficulty: Difficulty): String =
        if (requiresReverse(difficulty)) displayed.reversed() else displayed

    fun isCorrect(displayed: String, userInput: String, difficulty: Difficulty): Boolean {
        val cleaned = PersianUtils.parseUnsignedDigits(userInput)
        if (cleaned.length != displayed.length) return false
        return cleaned == expectedAnswer(displayed, difficulty)
    }
}
