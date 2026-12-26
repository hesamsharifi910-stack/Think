package com.hesamsharifi.think.feature.games.whatchanged

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

enum class ShapeKind { CIRCLE, SQUARE, TRIANGLE, DIAMOND }

enum class ShapeColor(val hex: Long) {
    RED(0xFFE53935),
    BLUE(0xFF1E88E5),
    GREEN(0xFF2E9E5B),
    ORANGE(0xFFF4511E),
    PURPLE(0xFF8E24AA)
}

enum class ShapeOrientation(val degrees: Float) {
    UP(0f), RIGHT(90f), DOWN(180f), LEFT(270f)
}

data class BoardGlyph(
    val shape: ShapeKind,
    val color: ShapeColor,
    val orientation: ShapeOrientation
)

data class WhatsChangedQuestion(
    val original: Map<Int, BoardGlyph>,
    val altered: Map<Int, BoardGlyph>,
    val changedCell: Int
)

object WhatsChangedEngine {
    const val GRID_SIZE = 4
    const val TOTAL_CELLS = GRID_SIZE * GRID_SIZE
    const val TOTAL_QUESTIONS = 10
    const val BLANK_MS = 500L

    fun itemCountFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 7
        Difficulty.HARD -> 10
    }

    fun viewDurationMs(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> 4_000L
        Difficulty.MEDIUM -> 3_000L
        Difficulty.HARD -> 2_000L
    }

    /**
     * Generates a 4x4 layout where strictly one item changes strictly one property
     * (shape, color, or orientation — choosing orientation only when visually asymmetric).
     */
    fun generateQuestion(
        difficulty: Difficulty,
        random: RandomSource = RandomSource.Default
    ): WhatsChangedQuestion {
        val count = itemCountFor(difficulty)
        val cells = random.shuffled((0 until TOTAL_CELLS).toList()).take(count)
        val original = LinkedHashMap<Int, BoardGlyph>(count)
        val shapes = ShapeKind.entries
        val colors = ShapeColor.entries
        val orientations = ShapeOrientation.entries
        for (cell in cells) {
            original[cell] = BoardGlyph(
                shape = shapes[random.nextInt(shapes.size)],
                color = colors[random.nextInt(colors.size)],
                orientation = orientations[random.nextInt(orientations.size)]
            )
        }
        val targetCell = cells[random.nextInt(cells.size)]
        val oldItem = original.getValue(targetCell)
        val propertyChoices = if (oldItem.shape == ShapeKind.TRIANGLE) listOf(0, 1, 2) else listOf(0, 1)
        val property = propertyChoices[random.nextInt(propertyChoices.size)]
        val newItem = when (property) {
            0 -> {
                val others = shapes.filter { it != oldItem.shape }
                oldItem.copy(shape = others[random.nextInt(others.size)])
            }
            1 -> {
                val others = colors.filter { it != oldItem.color }
                oldItem.copy(color = others[random.nextInt(others.size)])
            }
            else -> {
                val others = orientations.filter { it != oldItem.orientation }
                oldItem.copy(orientation = others[random.nextInt(others.size)])
            }
        }
        val altered = LinkedHashMap(original)
        altered[targetCell] = newItem
        return WhatsChangedQuestion(original = original, altered = altered, changedCell = targetCell)
    }
}
