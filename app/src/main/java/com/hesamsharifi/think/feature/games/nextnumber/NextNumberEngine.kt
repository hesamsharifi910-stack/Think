package com.hesamsharifi.think.feature.games.nextnumber

import com.hesamsharifi.think.core.common.RandomSource

enum class NumberPatternRule(val labelFa: String) {
    ARITHMETIC("اختلاف ثابت (دنباله حسابی)"),
    GEOMETRIC("ضرب ثابت (دنباله هندسی)"),
    SQUARES("اعداد مربعی"),
    TRIANGULAR("اعداد مثلثی"),
    FIBONACCI_STYLE("جمع دو عدد قبلی"),
    ALTERNATING_DIFF("اختلاف متناوب دوگانه")
}

data class NextNumberQuestion(
    val rule: NumberPatternRule,
    val sequence: List<Int>,
    val answer: Int,
    val options: List<Int>
)

object NextNumberEngine {
    const val TOTAL_QUESTIONS = 10

    fun generateSession(random: RandomSource = RandomSource.Default): List<NextNumberQuestion> {
        val rules = NumberPatternRule.entries
        return List(TOTAL_QUESTIONS) { idx ->
            val rule = if (idx < rules.size) rules[idx] else rules[random.nextInt(rules.size)]
            generateForRule(rule, random)
        }.let { random.shuffled(it) }
    }

    fun generateForRule(
        rule: NumberPatternRule,
        random: RandomSource = RandomSource.Default
    ): NextNumberQuestion {
        val (terms, answer) = when (rule) {
            NumberPatternRule.ARITHMETIC -> {
                val start = random.nextInt(1, 25)
                val step = random.nextInt(2, 12)
                val seq = List(4) { i -> start + i * step }
                seq to (start + 4 * step)
            }
            NumberPatternRule.GEOMETRIC -> {
                val start = random.nextInt(1, 6)
                val ratio = random.nextInt(2, 4)
                val seq = ArrayList<Int>(4)
                var cur = start
                repeat(4) {
                    seq.add(cur)
                    cur *= ratio
                }
                seq to cur
            }
            NumberPatternRule.SQUARES -> {
                val startN = random.nextInt(1, 9)
                val seq = List(4) { i -> (startN + i) * (startN + i) }
                val next = (startN + 4) * (startN + 4)
                seq to next
            }
            NumberPatternRule.TRIANGULAR -> {
                val startN = random.nextInt(1, 8)
                fun tri(k: Int) = (k * (k + 1)) / 2
                val seq = List(4) { i -> tri(startN + i) }
                seq to tri(startN + 4)
            }
            NumberPatternRule.FIBONACCI_STYLE -> {
                val a = random.nextInt(1, 7)
                val b = random.nextInt(a, a + 6)
                val seq = mutableListOf(a, b)
                repeat(3) {
                    seq.add(seq[seq.lastIndex] + seq[seq.lastIndex - 1])
                }
                val ans = seq.removeAt(seq.lastIndex)
                seq to ans
            }
            NumberPatternRule.ALTERNATING_DIFF -> {
                val start = random.nextInt(2, 20)
                val d1 = random.nextInt(2, 8)
                var d2 = random.nextInt(2, 10)
                if (d2 == d1) d2 += 2
                val seq = mutableListOf(start)
                for (i in 0 until 4) {
                    val step = if (i % 2 == 0) d1 else d2
                    seq.add(seq.last() + step)
                }
                val ans = seq.removeAt(seq.lastIndex)
                seq to ans
            }
        }

        val distractors = LinkedHashSet<Int>()
        val spread = maxOf(4, answer / 6)
        var guard = 0
        while (distractors.size < 3 && guard < 80) {
            guard++
            val delta = random.nextInt(1, spread + 1) * (if (random.nextBoolean()) 1 else -1)
            val cand = answer + delta
            if (cand != answer && cand > 0) distractors.add(cand)
        }
        var fb = answer + 1
        while (distractors.size < 3) {
            if (fb != answer && fb > 0) distractors.add(fb)
            fb++
        }
        val options = random.shuffled(listOf(answer) + distractors.toList())
        return NextNumberQuestion(rule = rule, sequence = terms, answer = answer, options = options)
    }
}
