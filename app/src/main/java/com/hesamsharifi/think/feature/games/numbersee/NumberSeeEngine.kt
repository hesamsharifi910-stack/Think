package com.hesamsharifi.think.feature.games.numbersee

import com.hesamsharifi.think.core.common.RandomSource

/**
 * Pure Kotlin engine for Number See (shuffled 4x5 grid, tap 1..20 ascending within 60 seconds).
 */
data class NumberSeeStateData(
    val numbers: List<Int>,
    val expectedNumber: Int = 1,
    val foundNumbers: Set<Int> = emptySet(),
    val wrongNumberFlash: Int? = null
) {
    val isComplete: Boolean get() = foundNumbers.size == TOTAL_NUMBERS

    companion object {
        const val COLS = 4
        const val ROWS = 5
        const val TOTAL_NUMBERS = COLS * ROWS
        const val DURATION_MS = 60_000L
    }
}

sealed interface NumberSeeTapResult {
    data object Ignored : NumberSeeTapResult
    data class Correct(val updated: NumberSeeStateData, val completed: Boolean) : NumberSeeTapResult
    data class Wrong(val updated: NumberSeeStateData) : NumberSeeTapResult
}

object NumberSeeEngine {
    fun generateBoard(random: RandomSource = RandomSource.Default): NumberSeeStateData {
        val shuffled = random.shuffled((1..NumberSeeStateData.TOTAL_NUMBERS).toList())
        return NumberSeeStateData(numbers = shuffled)
    }

    fun onTap(state: NumberSeeStateData, tappedNumber: Int): NumberSeeTapResult {
        if (state.isComplete || tappedNumber in state.foundNumbers) return NumberSeeTapResult.Ignored
        return if (tappedNumber == state.expectedNumber) {
            val nextFound = state.foundNumbers + tappedNumber
            val updated = state.copy(
                foundNumbers = nextFound,
                expectedNumber = state.expectedNumber + 1,
                wrongNumberFlash = null
            )
            NumberSeeTapResult.Correct(updated = updated, completed = updated.isComplete)
        } else {
            NumberSeeTapResult.Wrong(updated = state.copy(wrongNumberFlash = tappedNumber))
        }
    }
}
