package com.mycall.app

import kotlin.math.PI
import kotlin.math.sin

enum class VoicePreset(val factor: Float) {
    DEEP(0.72f),
    WARM(0.88f),
    YOUNG(1.14f),
    ROBOT(0.82f)
}

class VoiceProcessor(private var preset: VoicePreset) {
    fun setPreset(value: VoicePreset) {
        preset = value
    }

    fun process(input: ShortArray, readCount: Int, phase: FloatArray): ShortArray {
        val factor = preset.factor
        val outputSize = if (factor >= 1f) readCount else ((readCount / factor) + 2).toInt()
        val output = ShortArray(outputSize)
        var readPosition = 0f

        for (i in output.indices) {
            val base = readPosition.toInt()
            val fraction = readPosition - base
            val first = if (base in 0 until readCount) input[base].toFloat() else 0f
            val second = if (base + 1 in 0 until readCount) input[base + 1].toFloat() else first
            var sample = first + (second - first) * fraction

            if (preset == VoicePreset.ROBOT) {
                val modulator = sin(2f * PI.toFloat() * 48f * phase[0])
                sample = sample * (0.72f + 0.28f * modulator)
                phase[0] += 1f / 16000f
            }

            output[i] = sample.coerceIn(-32768f, 32767f).toInt().toShort()
            readPosition += factor
        }
        return output
    }
}
