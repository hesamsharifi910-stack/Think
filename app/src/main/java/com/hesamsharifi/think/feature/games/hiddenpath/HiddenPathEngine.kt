package com.hesamsharifi.think.feature.games.hiddenpath

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

data class HiddenPathState(
    val gridSize: Int,
    val path: List<Int>,
    val inputIndex: Int = 0,
    val longestCompleted: Int = 0
) {
    val maxPossibleLength: Int get() = gridSize * gridSize
}

sealed interface PathTapOutcome {
    data object Ignored : PathTapOutcome
    data class StepCorrect(val updated: HiddenPathState) : PathTapOutcome
    data class RoundComplete(val updated: HiddenPathState, val reachedMaxGrid: Boolean) : PathTapOutcome
    data class Wrong(val updated: HiddenPathState) : PathTapOutcome
}

object HiddenPathEngine {
    const val STEP_HIGHLIGHT_MS = 450L

    fun gridSizeFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 5
        Difficulty.HARD -> 6
    }

    fun initialLengthFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 5
        Difficulty.HARD -> 6
    }

    /**
     * Generates a strictly orthogonal (up/down/left/right), self-avoiding path of [length]
     * using bounded backtracking with a guaranteed snake fallback so generation never loops forever.
     */
    fun generatePath(
        gridSize: Int,
        length: Int,
        random: RandomSource = RandomSource.Default
    ): List<Int> {
        val targetLen = length.coerceIn(1, gridSize * gridSize)
        val total = gridSize * gridSize

        // Up to 40 randomized greedy attempts
        repeat(40) {
            val start = random.nextInt(total)
            val path = mutableListOf(start)
            val visited = BooleanArray(total).apply { this[start] = true }
            while (path.size < targetLen) {
                val cur = path.last()
                val neighbors = orthogonalNeighbors(cur, gridSize).filter { !visited[it] }
                if (neighbors.isEmpty()) break
                val next = neighbors[random.nextInt(neighbors.size)]
                visited[next] = true
                path.add(next)
            }
            if (path.size == targetLen) return path
        }

        // Guaranteed Hamiltonian snake fallback (always orthogonal, unique, full grid coverage)
        val snake = ArrayList<Int>(total)
        for (r in 0 until gridSize) {
            if (r % 2 == 0) {
                for (c in 0 until gridSize) snake.add(r * gridSize + c)
            } else {
                for (c in gridSize - 1 downTo 0) snake.add(r * gridSize + c)
            }
        }
        val maxStart = (snake.size - targetLen).coerceAtLeast(0)
        val offset = if (maxStart > 0) random.nextInt(maxStart + 1) else 0
        val sub = snake.subList(offset, offset + targetLen)
        return if (random.nextBoolean()) sub.toList() else sub.reversed()
    }

    fun orthogonalNeighbors(index: Int, gridSize: Int): List<Int> {
        val r = index / gridSize
        val c = index % gridSize
        val result = ArrayList<Int>(4)
        if (r > 0) result.add((r - 1) * gridSize + c)
        if (r < gridSize - 1) result.add((r + 1) * gridSize + c)
        if (c > 0) result.add(r * gridSize + (c - 1))
        if (c < gridSize - 1) result.add(r * gridSize + (c + 1))
        return result
    }

    fun isOrthogonallyAdjacent(a: Int, b: Int, gridSize: Int): Boolean {
        val dr = kotlin.math.abs((a / gridSize) - (b / gridSize))
        val dc = kotlin.math.abs((a % gridSize) - (b % gridSize))
        return dr + dc == 1
    }

    fun onTap(state: HiddenPathState, cellIndex: Int): PathTapOutcome {
        if (state.inputIndex >= state.path.size) return PathTapOutcome.Ignored
        val expected = state.path[state.inputIndex]
        if (cellIndex != expected) return PathTapOutcome.Wrong(state)
        val nextIdx = state.inputIndex + 1
        return if (nextIdx == state.path.size) {
            val completedLen = state.path.size
            val updated = state.copy(
                inputIndex = nextIdx,
                longestCompleted = maxOf(state.longestCompleted, completedLen)
            )
            PathTapOutcome.RoundComplete(
                updated = updated,
                reachedMaxGrid = completedLen >= state.maxPossibleLength
            )
        } else {
            PathTapOutcome.StepCorrect(state.copy(inputIndex = nextIdx))
        }
    }
}
