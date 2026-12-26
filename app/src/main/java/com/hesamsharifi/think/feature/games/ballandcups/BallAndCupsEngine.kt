package com.hesamsharifi.think.feature.games.ballandcups

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

data class CupSwap(val slotA: Int, val slotB: Int)

data class BallCupsRound(
    val cupCount: Int,
    /** cupAtSlot[slot] = logical cup ID currently sitting at that visual slot */
    val cupAtSlot: List<Int>,
    /** Logical cup ID hiding the ball (always stays attached to this cup through swaps) */
    val ballCupId: Int,
    val swaps: List<CupSwap>
) {
    fun slotOfBallAfterSwaps(): Int {
        val slots = cupAtSlot.toMutableList()
        for (swap in swaps) {
            val tmp = slots[swap.slotA]
            slots[swap.slotA] = slots[swap.slotB]
            slots[swap.slotB] = tmp
        }
        return slots.indexOf(ballCupId)
    }

    fun applySwap(swap: CupSwap): BallCupsRound {
        val next = cupAtSlot.toMutableList()
        val tmp = next[swap.slotA]
        next[swap.slotA] = next[swap.slotB]
        next[swap.slotB] = tmp
        return copy(cupAtSlot = next)
    }

    fun currentBallSlot(): Int = cupAtSlot.indexOf(ballCupId)
}

object BallAndCupsEngine {
    fun cupCountFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 3
        Difficulty.MEDIUM -> 4
        Difficulty.HARD -> 5
    }

    fun initialSwapsFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 5
        Difficulty.MEDIUM -> 8
        Difficulty.HARD -> 12
    }

    fun swapDurationMs(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> 800L
        Difficulty.MEDIUM -> 600L
        Difficulty.HARD -> 450L
    }

    fun nextSwapCount(currentSwaps: Int): Int = currentSwaps + 2

    fun generateRound(
        difficulty: Difficulty,
        swapCount: Int,
        random: RandomSource = RandomSource.Default
    ): BallCupsRound {
        val cupCount = cupCountFor(difficulty)
        val initialCups = List(cupCount) { it }
        val ballCup = random.nextInt(cupCount)
        val swaps = ArrayList<CupSwap>(swapCount)
        var prevPair: Pair<Int, Int>? = null
        repeat(swapCount) {
            var a: Int
            var b: Int
            var attempts = 0
            do {
                a = random.nextInt(cupCount)
                b = random.nextInt(cupCount)
                attempts++
            } while ((a == b || (cupCount >= 3 && prevPair == (minOf(a, b) to maxOf(a, b)))) && attempts < 20)
            val lo = minOf(a, b)
            val hi = maxOf(a, b)
            prevPair = lo to hi
            swaps.add(CupSwap(lo, hi))
        }
        return BallCupsRound(cupCount = cupCount, cupAtSlot = initialCups, ballCupId = ballCup, swaps = swaps)
    }
}
