package com.hesamsharifi.think.feature.games.colorsequence

import com.hesamsharifi.think.core.common.RandomSource

/**
 * Pure Kotlin engine for Color Sequence (4 musical/light buttons, growing memory pattern).
 */
data class ColorSequenceState(
    val sequence: List<Int> = emptyList(),
    val inputIndex: Int = 0,
    val completedLength: Int = 0
)

sealed interface SequenceTapResult {
    data object Ignored : SequenceTapResult
    data class StepCorrect(val updated: ColorSequenceState) : SequenceTapResult
    data class RoundComplete(val updated: ColorSequenceState) : SequenceTapResult
    data class Wrong(val updated: ColorSequenceState) : SequenceTapResult
}

object ColorSequenceEngine {
    const val BUTTON_COUNT = 4

    fun startNew(random: RandomSource = RandomSource.Default): ColorSequenceState =
        ColorSequenceState(sequence = listOf(random.nextInt(BUTTON_COUNT)))

    fun extend(state: ColorSequenceState, random: RandomSource = RandomSource.Default): ColorSequenceState =
        state.copy(
            sequence = state.sequence + random.nextInt(BUTTON_COUNT),
            inputIndex = 0
        )

    fun onTap(state: ColorSequenceState, colorIndex: Int): SequenceTapResult {
        if (state.sequence.isEmpty() || state.inputIndex >= state.sequence.size) {
            return SequenceTapResult.Ignored
        }
        val expected = state.sequence[state.inputIndex]
        if (colorIndex != expected) {
            return SequenceTapResult.Wrong(state)
        }
        val nextIndex = state.inputIndex + 1
        return if (nextIndex == state.sequence.size) {
            SequenceTapResult.RoundComplete(
                state.copy(inputIndex = nextIndex, completedLength = state.sequence.size)
            )
        } else {
            SequenceTapResult.StepCorrect(state.copy(inputIndex = nextIndex))
        }
    }
}
