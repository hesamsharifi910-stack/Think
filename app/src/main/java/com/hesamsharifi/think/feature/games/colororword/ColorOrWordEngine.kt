package com.hesamsharifi.think.feature.games.colororword

import com.hesamsharifi.think.core.common.RandomSource

enum class StroopColor(val labelFa: String, val colorHex: Long) {
    RED("قرمز", 0xFFE53935),
    BLUE("آبی", 0xFF1E88E5),
    GREEN("سبز", 0xFF2E9E5B),
    YELLOW("زرد", 0xFFD99500)
}

data class ColorOrWordQuestion(
    val wordColor: StroopColor,
    val inkColor: StroopColor,
    val options: List<StroopColor>
) {
    val isMatch: Boolean get() = wordColor == inkColor
}

object ColorOrWordEngine {
    const val DURATION_MS = 45_000L

    fun nextQuestion(
        random: RandomSource = RandomSource.Default
    ): ColorOrWordQuestion {
        val all = StroopColor.entries
        val ink = all[random.nextInt(all.size)]
        val word = all[random.nextInt(all.size)]
        val shuffledOptions = all.toMutableList()
        for (i in shuffledOptions.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = shuffledOptions[i]
            shuffledOptions[i] = shuffledOptions[j]
            shuffledOptions[j] = tmp
        }
        return ColorOrWordQuestion(
            wordColor = word,
            inkColor = ink,
            options = shuffledOptions
        )
    }

    fun scoreDelta(question: ColorOrWordQuestion, selected: StroopColor): Int =
        if (selected == question.inkColor) 1 else -1
}
