package com.hesamsharifi.think.feature.games.whereobjects

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

enum class MemoryObject(val id: String, val labelFa: String) {
    KEY("key", "کلید"),
    STAR("star", "ستاره"),
    HEART("heart", "قلب"),
    MUSIC("music", "نت موسیقی"),
    CAMERA("camera", "دوربین"),
    FLOWER("flower", "گل"),
    PLANE("plane", "هواپیما"),
    BOOK("book", "کتاب"),
    WATCH("watch", "ساعت"),
    CAKE("cake", "کیک"),
    LOCK("lock", "قفل"),
    SUN("sun", "خورشید")
}

data class WhereObjectsRound(
    val placements: Map<Int, MemoryObject>,
    val queryOrder: List<MemoryObject>,
    val queryIndex: Int = 0,
    val correctCount: Int = 0
) {
    val totalQueries: Int get() = queryOrder.size
    val currentQuery: MemoryObject? get() = queryOrder.getOrNull(queryIndex)
    val isFinished: Boolean get() = queryIndex >= queryOrder.size

    fun cellOf(obj: MemoryObject): Int = placements.entries.first { it.value == obj }.key
}

object WhereObjectsEngine {
    const val GRID_SIZE = 4
    const val TOTAL_CELLS = GRID_SIZE * GRID_SIZE

    fun objectCountFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 4
        Difficulty.MEDIUM -> 6
        Difficulty.HARD -> 8
    }

    fun viewDurationMs(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> 5_000L
        Difficulty.MEDIUM -> 4_000L
        Difficulty.HARD -> 3_000L
    }

    fun generateRound(
        difficulty: Difficulty,
        random: RandomSource = RandomSource.Default
    ): WhereObjectsRound {
        val count = objectCountFor(difficulty)
        val chosenObjects = random.shuffled(MemoryObject.entries).take(count)
        val chosenCells = random.shuffled((0 until TOTAL_CELLS).toList()).take(count)
        val placements = chosenCells.zip(chosenObjects).toMap()
        val queryOrder = random.shuffled(chosenObjects)
        return WhereObjectsRound(placements = placements, queryOrder = queryOrder)
    }

    fun answer(round: WhereObjectsRound, tappedCell: Int): Pair<Boolean, WhereObjectsRound> {
        val target = round.currentQuery ?: return false to round
        val isRight = round.cellOf(target) == tappedCell
        val next = round.copy(
            queryIndex = round.queryIndex + 1,
            correctCount = if (isRight) round.correctCount + 1 else round.correctCount
        )
        return isRight to next
    }
}
