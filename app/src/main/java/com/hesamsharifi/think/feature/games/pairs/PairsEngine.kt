package com.hesamsharifi.think.feature.games.pairs

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty

data class PairCard(
    val id: Int,
    val symbolId: Int,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

data class PairsConfig(val cols: Int, val rows: Int) {
    val totalCards: Int get() = cols * rows
    val totalPairs: Int get() = totalCards / 2
}

data class PairsGameState(
    val difficulty: Difficulty,
    val config: PairsConfig,
    val cards: List<PairCard>,
    val firstSelectedId: Int? = null,
    val secondSelectedId: Int? = null,
    val moves: Int = 0,
    val matchedPairs: Int = 0
) {
    val isAllMatched: Boolean get() = matchedPairs == config.totalPairs
    val isLockedForMismatch: Boolean get() = firstSelectedId != null && secondSelectedId != null
}

sealed interface PairsTapOutcome {
    data object Ignored : PairsTapOutcome
    data class FirstRevealed(val updated: PairsGameState) : PairsTapOutcome
    data class Matched(val updated: PairsGameState, val gameComplete: Boolean) : PairsTapOutcome
    data class Mismatched(val updated: PairsGameState) : PairsTapOutcome
}

object PairsEngine {
    const val MISMATCH_HOLD_MS = 700L

    fun configFor(difficulty: Difficulty): PairsConfig = when (difficulty) {
        Difficulty.EASY -> PairsConfig(cols = 4, rows = 3)
        Difficulty.MEDIUM -> PairsConfig(cols = 4, rows = 4)
        Difficulty.HARD -> PairsConfig(cols = 5, rows = 6)
    }

    fun generateBoard(
        difficulty: Difficulty,
        random: RandomSource = RandomSource.Default
    ): PairsGameState {
        val config = configFor(difficulty)
        val symbols = (0 until config.totalPairs).flatMap { listOf(it, it) }
        val shuffled = random.shuffled(symbols)
        val cards = shuffled.mapIndexed { idx, sym -> PairCard(id = idx, symbolId = sym) }
        return PairsGameState(difficulty = difficulty, config = config, cards = cards)
    }

    fun onCardTap(state: PairsGameState, cardId: Int): PairsTapOutcome {
        if (state.isLockedForMismatch || state.isAllMatched) return PairsTapOutcome.Ignored
        val card = state.cards.firstOrNull { it.id == cardId } ?: return PairsTapOutcome.Ignored
        if (card.isMatched || card.isFaceUp || state.firstSelectedId == cardId) {
            return PairsTapOutcome.Ignored
        }
        val flippedCards = state.cards.map { if (it.id == cardId) it.copy(isFaceUp = true) else it }
        val firstId = state.firstSelectedId
        if (firstId == null) {
            return PairsTapOutcome.FirstRevealed(
                state.copy(cards = flippedCards, firstSelectedId = cardId)
            )
        }
        val firstCard = state.cards.first { it.id == firstId }
        val nextMoves = state.moves + 1
        return if (firstCard.symbolId == card.symbolId) {
            val matchedCards = flippedCards.map {
                if (it.id == firstId || it.id == cardId) it.copy(isMatched = true, isFaceUp = true) else it
            }
            val nextPairs = state.matchedPairs + 1
            val updated = state.copy(
                cards = matchedCards,
                firstSelectedId = null,
                secondSelectedId = null,
                moves = nextMoves,
                matchedPairs = nextPairs
            )
            PairsTapOutcome.Matched(updated = updated, gameComplete = updated.isAllMatched)
        } else {
            PairsTapOutcome.Mismatched(
                state.copy(cards = flippedCards, secondSelectedId = cardId, moves = nextMoves)
            )
        }
    }

    fun clearMismatch(state: PairsGameState): PairsGameState {
        if (!state.isLockedForMismatch) return state
        val f = state.firstSelectedId
        val s = state.secondSelectedId
        return state.copy(
            cards = state.cards.map {
                if (it.id == f || it.id == s) it.copy(isFaceUp = false) else it
            },
            firstSelectedId = null,
            secondSelectedId = null
        )
    }
}
