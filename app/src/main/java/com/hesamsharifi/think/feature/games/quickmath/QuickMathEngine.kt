package com.hesamsharifi.think.feature.games.quickmath

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty
import kotlin.math.abs

enum class MathOp(val symbol: String) { ADD("+"), SUB("−"), MUL("×") }

data class QuickMathQuestion(
    val left: Int,
    val right: Int,
    val op: MathOp,
    val correctAnswer: Int,
    val options: List<Int>
) {
    fun formattedExpression(): String = "$left ${op.symbol} $right = ؟"
}

object QuickMathEngine {
    const val DURATION_MS = 60_000L

    fun maxOperandFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 10
        Difficulty.MEDIUM -> 50
        Difficulty.HARD -> 100
    }

    fun generateQuestion(
        difficulty: Difficulty,
        random: RandomSource = RandomSource.Default
    ): QuickMathQuestion {
        val maxOp = maxOperandFor(difficulty)
        val op = MathOp.entries[random.nextInt(MathOp.entries.size)]
        var a = random.nextInt(1, maxOp + 1)
        var b = random.nextInt(1, maxOp + 1)
        if (op == MathOp.SUB && b > a) {
            val tmp = a
            a = b
            b = tmp
        }
        val correct = when (op) {
            MathOp.ADD -> a + b
            MathOp.SUB -> a - b
            MathOp.MUL -> a * b
        }
        val distractors = LinkedHashSet<Int>()
        val spread = maxOf(5, abs(correct) / 6)
        var attempts = 0
        while (distractors.size < 3 && attempts < 100) {
            attempts++
            val delta = when (attempts % 4) {
                0 -> random.nextInt(1, spread + 1)
                1 -> -random.nextInt(1, spread + 1)
                2 -> 10
                else -> -10
            }
            val candidate = correct + delta
            if (candidate != correct && candidate >= 0) {
                distractors.add(candidate)
            }
        }
        var fallback = correct + 1
        while (distractors.size < 3) {
            if (fallback != correct && fallback >= 0) distractors.add(fallback)
            fallback++
        }
        val options = random.shuffled(listOf(correct) + distractors.toList())
        return QuickMathQuestion(a, b, op, correct, options)
    }

    fun scoreDelta(question: QuickMathQuestion, selected: Int): Int =
        if (selected == question.correctAnswer) 1 else -1
}
