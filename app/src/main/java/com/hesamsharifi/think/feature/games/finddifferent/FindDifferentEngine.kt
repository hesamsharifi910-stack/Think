package com.hesamsharifi.think.feature.games.finddifferent

import com.hesamsharifi.think.core.common.RandomSource

enum class DiffMode { COLOR_HUE, ROTATION }

data class FindDifferentQuestion(
    val level: Int,
    val mode: DiffMode,
    val targetIndex: Int,
    val baseHue: Float,
    val targetHueDelta: Float,
    val baseRotationDeg: Float,
    val targetRotationDeltaDeg: Float
) {
    val gridSize: Int get() = FindDifferentEngine.GRID_SIZE
    val totalCells: Int get() = FindDifferentEngine.TOTAL_CELLS
}

object FindDifferentEngine {
    const val GRID_SIZE = 4
    const val TOTAL_CELLS = GRID_SIZE * GRID_SIZE
    const val DURATION_MS = 60_000L

    /**
     * Generates a 4x4 visual discrimination puzzle where strictly one cell differs.
     * Difficulty scales smoothly with [level] while preserving clear perceptibility.
     */
    fun generateQuestion(
        level: Int,
        random: RandomSource = RandomSource.Default
    ): FindDifferentQuestion {
        val safeLevel = level.coerceAtLeast(1)
        val mode = if (safeLevel % 2 == 1) DiffMode.COLOR_HUE else DiffMode.ROTATION
        val targetIndex = random.nextInt(TOTAL_CELLS)
        val baseHue = random.nextInt(0, 360).toFloat()
        val hueMagnitude = (48f - (safeLevel * 2.5f)).coerceAtLeast(14f)
        val hueSign = if (random.nextBoolean()) 1f else -1f
        val baseRot = random.nextInt(0, 4) * 90f
        val rotMagnitude = (42f - (safeLevel * 2f)).coerceAtLeast(12f)
        val rotSign = if (random.nextBoolean()) 1f else -1f
        return FindDifferentQuestion(
            level = safeLevel,
            mode = mode,
            targetIndex = targetIndex,
            baseHue = baseHue,
            targetHueDelta = hueMagnitude * hueSign,
            baseRotationDeg = baseRot,
            targetRotationDeltaDeg = rotMagnitude * rotSign
        )
    }
}
