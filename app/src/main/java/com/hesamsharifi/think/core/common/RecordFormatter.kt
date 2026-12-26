package com.hesamsharifi.think.core.common

import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord

/**
 * Formats primary record summaries for home cards and detail chips in Persian.
 */
object RecordFormatter {
    fun homeSummary(
        gameId: GameId,
        recordsForGame: Map<Difficulty?, GameRecord>
    ): String {
        if (recordsForGame.isEmpty()) {
            return if (gameId == GameId.FOLLOW) "بدون زمان · تمرین آزاد" else "هنوز رکوردی ثبت نشده"
        }
        return when (gameId) {
            GameId.FOLLOW -> "بدون زمان · تمرین آزاد"
            GameId.CUBE -> {
                val best = recordsForGame.values.mapNotNull { it.bestTimeMillis }.minOrNull()
                if (best != null) "بهترین زمان: ${PersianUtils.formatSeconds(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.NUMBER_SEE -> {
                val best = recordsForGame[null]?.bestTimeMillis
                if (best != null) "بهترین زمان: ${PersianUtils.formatSeconds(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.COLOR_SEQUENCE -> {
                val best = recordsForGame[null]?.bestLevelOrLength
                if (best != null) "بهترین توالی: ${PersianUtils.toPersianDigits(best)} رنگ" else "هنوز رکوردی ثبت نشده"
            }
            GameId.PAIRS -> {
                val bestTime = recordsForGame.values.mapNotNull { it.bestTimeMillis }.minOrNull()
                val bestMoves = recordsForGame.values.mapNotNull { it.bestMoves }.minOrNull()
                when {
                    bestTime != null && bestMoves != null ->
                        "${PersianUtils.formatSeconds(bestTime, showDecimal = false)} · ${PersianUtils.toPersianDigits(bestMoves)} حرکت"
                    bestTime != null -> "بهترین زمان: ${PersianUtils.formatSeconds(bestTime)}"
                    bestMoves != null -> "کمترین حرکت: ${PersianUtils.toPersianDigits(bestMoves)}"
                    else -> "هنوز رکوردی ثبت نشده"
                }
            }
            GameId.COLOR_OR_WORD, GameId.MIDDLE_ARROW, GameId.QUICK_MATH -> {
                val best = recordsForGame.values.mapNotNull { it.bestScore }.maxOrNull()
                if (best != null) "بهترین امتیاز: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.NUMBER_MEMORY -> {
                val best = recordsForGame.values.mapNotNull { it.bestLevelOrLength }.maxOrNull()
                if (best != null) "بیشترین رقم: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.WHATS_CHANGED -> {
                val best = recordsForGame.values.mapNotNull { it.bestScore }.maxOrNull()
                if (best != null) "بهترین: ${PersianUtils.toPersianDigits(best)} از ۱۰" else "هنوز رکوردی ثبت نشده"
            }
            GameId.WHERE_ARE_OBJECTS -> {
                val best = recordsForGame.values.mapNotNull { it.bestScore }.maxOrNull()
                if (best != null) "بیشترین پاسخ درست: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.HIDDEN_PATH -> {
                val best = recordsForGame.values.mapNotNull { it.bestLevelOrLength }.maxOrNull()
                if (best != null) "بلندترین مسیر: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.BALL_AND_CUPS -> {
                val streak = recordsForGame.values.mapNotNull { it.bestStreak }.maxOrNull()
                val shuffle = recordsForGame.values.mapNotNull { it.bestShuffleStage }.maxOrNull()
                if (streak != null) {
                    val shufflePart = shuffle?.let { " · ${PersianUtils.toPersianDigits(it)} جابه‌جایی" }.orEmpty()
                    "رکورد پیاپی: ${PersianUtils.toPersianDigits(streak)}$shufflePart"
                } else "هنوز رکوردی ثبت نشده"
            }
            GameId.FIND_DIFFERENT -> {
                val best = recordsForGame[null]?.bestScore
                if (best != null) "بیشترین یافته: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.NEXT_NUMBER -> {
                val best = recordsForGame[null]?.bestScore
                if (best != null) "بهترین: ${PersianUtils.toPersianDigits(best)} از ۱۰" else "هنوز رکوردی ثبت نشده"
            }
            GameId.WORD_MEMORY -> {
                val best = recordsForGame.values.mapNotNull { it.bestScore }.maxOrNull()
                if (best != null) "بیشترین یادآوری: ${PersianUtils.toPersianDigits(best)}" else "هنوز رکوردی ثبت نشده"
            }
            GameId.SCRAMBLED_WORD -> {
                val rec = recordsForGame[null]
                val solved = rec?.bestScore
                if (solved != null) {
                    "بهترین: ${PersianUtils.toPersianDigits(solved)} از ۱۰"
                } else "هنوز رکوردی ثبت نشده"
            }
        }
    }

    fun difficultyBadge(gameId: GameId, record: GameRecord?): String {
        if (record == null) return "—"
        return when (gameId) {
            GameId.CUBE -> record.bestTimeMillis?.let { PersianUtils.formatSeconds(it) } ?: "—"
            GameId.FOLLOW -> "آزاد"
            GameId.PAIRS -> {
                val t = record.bestTimeMillis?.let { PersianUtils.formatSeconds(it, false) } ?: "—"
                val m = record.bestMoves?.let { "${PersianUtils.toPersianDigits(it)} حرکت" } ?: "—"
                "$t / $m"
            }
            GameId.NUMBER_MEMORY -> record.bestLevelOrLength?.let { "${PersianUtils.toPersianDigits(it)} رقم" } ?: "—"
            GameId.HIDDEN_PATH -> record.bestLevelOrLength?.let { "${PersianUtils.toPersianDigits(it)} خانه" } ?: "—"
            GameId.BALL_AND_CUPS -> record.bestStreak?.let { "${PersianUtils.toPersianDigits(it)} دور" } ?: "—"
            else -> record.bestScore?.let { PersianUtils.toPersianDigits(it) } ?: "—"
        }
    }
}
