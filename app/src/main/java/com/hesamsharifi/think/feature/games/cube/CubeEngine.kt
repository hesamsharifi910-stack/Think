package com.hesamsharifi.think.feature.games.cube

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty
import kotlin.math.roundToInt

/**
 * Pure Kotlin engine for Cube (7x7 visual change memory).
 */
data class CubeRound(
    val gridSize: Int = GRID_SIZE,
    val difficulty: Difficulty,
    val highlightedCells: Set<Int>,
    val targetCells: Set<Int>,
    val foundTargets: Set<Int> = emptySet(),
    val wrongTappedCell: Int? = null
) {
    val targetCount: Int get() = targetCells.size
    val isWon: Boolean get() = foundTargets.size == targetCells.size
    val remainingTargets: Set<Int> get() = targetCells - foundTargets

    companion object {
        const val GRID_SIZE = 7
        const val TOTAL_CELLS = GRID_SIZE * GRID_SIZE
        const val HIGHLIGHT_RATIO = 0.35
        const val MEMORIZE_DURATION_MS = 5_000L
        const val BLANK_DURATION_MS = 1_000L
        const val ANSWER_DURATION_MS = 15_000L

        fun targetCountFor(difficulty: Difficulty): Int = when (difficulty) {
            Difficulty.EASY -> 2
            Difficulty.MEDIUM -> 3
            Difficulty.HARD -> 4
        }

        fun highlightCount(): Int = (TOTAL_CELLS * HIGHLIGHT_RATIO).roundToInt()
    }
}

sealed interface CubeTapOutcome {
    data object Ignored : CubeTapOutcome
    data class Correct(val updated: CubeRound, val won: Boolean) : CubeTapOutcome
    data class Wrong(val updated: CubeRound) : CubeTapOutcome
}

object CubeEngine {
    fun generateRound(
        difficulty: Difficulty,
        random: RandomSource = RandomSource.Default
    ): CubeRound {
        val targetCount = CubeRound.targetCountFor(difficulty)
        val highlightCount = maxOf(CubeRound.highlightCount(), targetCount + 1)
        val allIndices = (0 until CubeRound.TOTAL_CELLS).toList()
        val shuffled = random.shuffled(allIndices)
        val highlighted = shuffled.take(highlightCount).toSet()
        val targets = random.shuffled(highlighted.toList()).take(targetCount).toSet()
        return CubeRound(
            difficulty = difficulty,
            highlightedCells = highlighted,
            targetCells = targets
        )
    }

    fun onCellTap(round: CubeRound, cellIndex: Int): CubeTapOutcome {
        if (cellIndex !in 0 until (round.gridSize * round.gridSize)) return CubeTapOutcome.Ignored
        if (cellIndex in round.foundTargets || round.wrongTappedCell != null || round.isWon) {
            return CubeTapOutcome.Ignored
        }
        return if (cellIndex in round.targetCells) {
            val nextFound = round.foundTargets + cellIndex
            val nextRound = round.copy(foundTargets = nextFound)
            CubeTapOutcome.Correct(updated = nextRound, won = nextRound.isWon)
        } else {
            CubeTapOutcome.Wrong(updated = round.copy(wrongTappedCell = cellIndex))
        }
    }
}
