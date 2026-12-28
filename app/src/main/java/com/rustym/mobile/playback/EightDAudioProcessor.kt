package com.rustym.mobile.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * "8D" spatial rotation effect.
 *
 * This is a lightweight binaural-style auto-panner, not a plain left/right volume swap:
 * - constant-power panning moves the sound around the head
 * - the far ear gets a small interaural time delay (ITD) and gentle high-frequency shadow
 * - dry/wet smoothing avoids clicks when toggled
 *
 * Implemented as an ExoPlayer PCM processor so it works for streamed and local audio.
 */
class EightDAudioProcessor : BaseAudioProcessor() {
    private var phase = 0.0
    private var wet = 0f

    // One-pole low-pass state for head-shadow simulation.
    private var lpLeft = 0f
    private var lpRight = 0f

    // Small delay lines used for interaural time delay.
    private var delayLeft = FloatArray(1)
    private var delayRight = FloatArray(1)
    private var delayIndex = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) return AudioProcessor.AudioFormat.NOT_SET
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun onFlush() {
        // Clear buffered audio state to avoid artifacts after seeks/track changes,
        // but keep phase/wet so the effect fades back smoothly instead of clicking.
        lpLeft = 0f
        lpRight = 0f
        delayLeft.fill(0f)
        delayRight.fill(0f)
        delayIndex = 0
    }

    override fun onReset() {
        resetState()
    }

    private fun resetState() {
        phase = 0.0
        wet = 0f
        lpLeft = 0f
        lpRight = 0f
        delayLeft.fill(0f)
        delayRight.fill(0f)
        delayIndex = 0
    }

    private fun ensureDelayBuffers(sampleRate: Int) {
        // Max ITD ~0.7 ms is enough for a convincing head-width effect.
        val needed = max(2, (sampleRate * 0.0008f).roundToInt() + 2)
        if (delayLeft.size != needed) {
            delayLeft = FloatArray(needed)
            delayRight = FloatArray(needed)
            delayIndex = 0
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val format = inputAudioFormat
        val supported = format.channelCount == 2 &&
            (format.encoding == C.ENCODING_PCM_16BIT || format.encoding == C.ENCODING_PCM_FLOAT)
        if (!supported) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        // Byte-identical passthrough when fully off (no fade in progress).
        if (!AudioFx.eightDActive && wet == 0f) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val sampleRate = format.sampleRate.coerceAtLeast(8000)
        ensureDelayBuffers(sampleRate)
        val out = replaceOutputBuffer(remaining)

        val style = AudioFx.eightDActiveStyle
        val maxDelay = (sampleRate * (if (style == EightDStyle.WIDE) 0.00085f else 0.00065f)).coerceAtLeast(1f)
        val periodSeconds = when (style) {
            EightDStyle.ORBIT -> 6.5   // one smooth circle around the head
            EightDStyle.FAST -> 3.2    // quick spin
            EightDStyle.SLOW -> 12.0   // slow drift
            EightDStyle.FIGURE8 -> 7.0 // left-right twice per loop
            EightDStyle.WIDE -> 7.0    // wider, deeper room feel
        }
        val figureEight = style == EightDStyle.FIGURE8
        val depth = if (style == EightDStyle.SLOW) 0.85f else 1f
        val centerBlend = if (style == EightDStyle.WIDE) 0.06f else 0.12f
        val ildAmount = if (style == EightDStyle.WIDE) 0.28f else 0.18f
        val shadowBoost = if (style == EightDStyle.WIDE) 1.25f else 1f
        val step = 1.0 / (sampleRate * periodSeconds)
        val wetStep = 1f / (sampleRate * 0.35f) // ~350ms fade to avoid clicks

        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val inL = inputBuffer.short.toInt() / 32768f
                    val inR = inputBuffer.short.toInt() / 32768f
                    processFrame(inL, inR, maxDelay, step, wetStep, figureEight, depth, centerBlend, ildAmount, shadowBoost) { l, r ->
                        out.putShort(floatToPcm16(l))
                        out.putShort(floatToPcm16(r))
                    }
                }
                // Preserve any trailing bytes.
                while (inputBuffer.hasRemaining()) out.put(inputBuffer.get())
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    val inL = inputBuffer.float
                    val inR = inputBuffer.float
                    processFrame(inL, inR, maxDelay, step, wetStep, figureEight, depth, centerBlend, ildAmount, shadowBoost) { l, r ->
                        out.putFloat(l.coerceIn(-1f, 1f))
                        out.putFloat(r.coerceIn(-1f, 1f))
                    }
                }
                while (inputBuffer.hasRemaining()) out.put(inputBuffer.get())
            }
            else -> out.put(inputBuffer)
        }

        out.flip()
    }

    private inline fun processFrame(
        inL: Float,
        inR: Float,
        maxDelay: Float,
        step: Double,
        wetStep: Float,
        figureEight: Boolean,
        depth: Float,
        centerBlend: Float,
        ildAmount: Float,
        shadowBoost: Float,
        emit: (Float, Float) -> Unit,
    ) {
        val targetWet = if (AudioFx.eightDActive) 1f else 0f
        wet = when {
            wet < targetWet -> min(targetWet, wet + wetStep)
            wet > targetWet -> max(targetWet, wet - wetStep)
            else -> wet
        }

        val angle = (2.0 * Math.PI * phase).toFloat()
        // Pan position: -1 = left, 0 = center, 1 = right.
        val pan = (if (figureEight) sin(angle * 2f) else sin(angle)) * depth
        val absPan = abs(pan)

        // Constant-power gains keep perceived loudness steadier than linear panning.
        val panNorm = (pan + 1f) * 0.5f
        val rightGain = sqrt(panNorm)
        val leftGain = sqrt(1f - panNorm)

        // Head shadow: the far ear loses a bit of highs. More shadow as sound moves away.
        val shadow = (0.18f + 0.55f * absPan) * shadowBoost
        val leftCut = if (pan > 0f) shadow else 0.08f
        val rightCut = if (pan < 0f) shadow else 0.08f
        lpLeft += leftCut * (inL - lpLeft)
        lpRight += rightCut * (inR - lpRight)
        val shadedL = inL + (lpLeft - inL) * min(1f, absPan)
        val shadedR = inR + (lpRight - inR) * min(1f, absPan)

        // Write dry samples into delay lines.
        delayLeft[delayIndex] = shadedL
        delayRight[delayIndex] = shadedR

        // ITD: delay the far ear slightly. Near ear gets no delay.
        val delaySamples = maxDelay * absPan
        val delayedL = if (pan > 0f) readDelay(delayLeft, delaySamples) else shadedL
        val delayedR = if (pan < 0f) readDelay(delayRight, delaySamples) else shadedR
        delayIndex++
        if (delayIndex >= delayLeft.size) delayIndex = 0

        // Subtle level difference + spatialized signal.
        val ild = ildAmount * absPan
        val wetL = delayedL * leftGain * (1f - if (pan > 0f) ild else 0f)
        val wetR = delayedR * rightGain * (1f - if (pan < 0f) ild else 0f)

        // Keep a little center body so it doesn't vanish in one ear.
        val mixedL = wetL * (1f - centerBlend) + (inL * 0.92f + inR * 0.08f) * centerBlend
        val mixedR = wetR * (1f - centerBlend) + (inR * 0.92f + inL * 0.08f) * centerBlend

        val outL = inL + (mixedL - inL) * wet
        val outR = inR + (mixedR - inR) * wet
        emit(outL, outR)

        phase += step
        if (phase >= 1.0) phase -= 1.0
    }

    private fun readDelay(buffer: FloatArray, delaySamples: Float): Float {
        val size = buffer.size
        val d = delaySamples.coerceIn(0f, (size - 2).toFloat())
        val i0 = (delayIndex - d.toInt() + size * 2) % size
        val i1 = (i0 - 1 + size) % size
        val frac = d - d.toInt()
        val s0 = buffer[i0]
        val s1 = buffer[i1]
        return s0 + (s1 - s0) * frac
    }

    private fun floatToPcm16(v: Float): Short {
        val clamped = v.coerceIn(-1f, 1f)
        val scaled = (clamped * 32767f).roundToInt()
        return scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}
