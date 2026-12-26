package com.hesamsharifi.think.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Offline procedural PCM synthesizer that generates gentle musical chimes and tones
 * with zero external audio files or network dependencies.
 */
class ThinkSoundPlayer(
    private val isEnabledProvider: () -> Boolean
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    // Pleasant pentatonic pitches (C5, E5, G5, A5) for Color Sequence
    private val sequenceFrequencies = doubleArrayOf(523.25, 659.25, 783.99, 880.00)

    fun playCorrect() {
        if (!isEnabledProvider()) return
        scope.launch {
            playPcm(synthesizeChime(doubleArrayOf(523.25, 659.25, 783.99), noteMs = 70, gapMs = 20, gain = 0.22))
        }
    }

    fun playWrong() {
        if (!isEnabledProvider()) return
        scope.launch {
            playPcm(synthesizeTone(freqHz = 220.0, durationMs = 170, gain = 0.20, harmonic = 0.15))
        }
    }

    fun playFinish() {
        if (!isEnabledProvider()) return
        scope.launch {
            playPcm(synthesizeChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), noteMs = 85, gapMs = 25, gain = 0.22))
        }
    }

    fun playCountdownTick(finalGo: Boolean = false) {
        if (!isEnabledProvider()) return
        scope.launch {
            val freq = if (finalGo) 783.99 else 440.0
            playPcm(synthesizeTone(freqHz = freq, durationMs = if (finalGo) 110 else 65, gain = 0.14, harmonic = 0.08))
        }
    }

    fun playSequenceTone(colorIndex: Int) {
        if (!isEnabledProvider()) return
        val freq = sequenceFrequencies[colorIndex.coerceIn(0, sequenceFrequencies.lastIndex)]
        scope.launch {
            playPcm(synthesizeTone(freqHz = freq, durationMs = 260, gain = 0.26, harmonic = 0.22))
        }
    }

    fun playTap() {
        if (!isEnabledProvider()) return
        scope.launch {
            playPcm(synthesizeTone(freqHz = 600.0, durationMs = 35, gain = 0.10, harmonic = 0.05))
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun synthesizeTone(
        freqHz: Double,
        durationMs: Int,
        gain: Double,
        harmonic: Double = 0.12
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val attackSamples = (sampleRate * 0.008).coerceAtLeast(1.0)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = when {
                i < attackSamples -> i / attackSamples
                else -> exp(-4.8 * (t / (durationMs / 1000.0)))
            }
            val wave = sin(2.0 * PI * freqHz * t) + harmonic * sin(4.0 * PI * freqHz * t)
            val norm = wave / (1.0 + harmonic)
            out[i] = (norm * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun synthesizeChime(
        freqs: DoubleArray,
        noteMs: Int,
        gapMs: Int,
        gain: Double
    ): ShortArray {
        val parts = ArrayList<ShortArray>(freqs.size * 2)
        val gap = ShortArray((sampleRate * gapMs) / 1000)
        freqs.forEachIndexed { idx, freq ->
            parts.add(synthesizeTone(freq, noteMs, gain, harmonic = 0.18))
            if (idx != freqs.lastIndex) parts.add(gap)
        }
        val total = parts.sumOf { it.size }
        val out = ShortArray(total)
        var offset = 0
        for (p in parts) {
            p.copyInto(out, offset)
            offset += p.size
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        runCatching {
            val byteSize = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufSize = maxOf(byteSize, if (minBuf > 0) minBuf else byteSize)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        }
    }
}
