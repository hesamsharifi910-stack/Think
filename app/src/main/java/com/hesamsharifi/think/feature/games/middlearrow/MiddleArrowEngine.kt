package com.hesamsharifi.think.feature.games.middlearrow

import com.hesamsharifi.think.core.common.RandomSource

enum class ArrowDirection(val labelFa: String) {
    UP("بالا"),
    DOWN("پایین"),
    LEFT("چپ"),
    RIGHT("راست")
}

data class MiddleArrowQuestion(
    val arrows: List<ArrowDirection>
) {
    val middleDirection: ArrowDirection get() = arrows[arrows.size / 2]
}

object MiddleArrowEngine {
    const val ARROW_COUNT = 5
    const val DURATION_MS = 45_000L

    fun nextQuestion(random: RandomSource = RandomSource.Default): MiddleArrowQuestion {
        val all = ArrowDirection.entries
        val center = all[random.nextInt(all.size)]
        val arrows = List(ARROW_COUNT) { idx ->
            if (idx == ARROW_COUNT / 2) center else all[random.nextInt(all.size)]
        }
        return MiddleArrowQuestion(arrows)
    }

    fun scoreDelta(question: MiddleArrowQuestion, selected: ArrowDirection): Int =
        if (selected == question.middleDirection) 1 else -1
}
