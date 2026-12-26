package com.hesamsharifi.think.core.common

import kotlin.random.Random

/**
 * Injectable random source so all 18 game engines are deterministically unit-testable.
 */
fun interface RandomSource {
    fun nextInt(until: Int): Int

    fun nextInt(from: Int, until: Int): Int {
        require(until > from) { "until ($until) must be > from ($from)" }
        return from + nextInt(until - from)
    }

    fun nextDouble(): Double = nextInt(1_000_000).toDouble() / 1_000_000.0

    fun nextBoolean(): Boolean = nextInt(2) == 0

    fun <T> shuffled(items: List<T>): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    companion object {
        val Default: RandomSource = RandomSource { until -> Random.nextInt(until) }

        fun seeded(seed: Long): RandomSource {
            val random = Random(seed)
            return RandomSource { until -> random.nextInt(until) }
        }
    }
}
