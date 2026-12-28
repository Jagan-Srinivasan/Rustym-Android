package com.rustym.mobile.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Single "8D" spatial rotation effect.
 *
 * Follows the classic 8D recipe used by good 8D converters:
 * - the song is treated as one source that circles the head once every 8 seconds
 * - equal-power panning moves it left to right without changing the loudness
 * - the far ear gets a small time delay (up to 0.6 ms) and a soft head-shadow low-pass
 * - a light room reverb (about 20%) moves the sound out of the head
 *
 * Implemented as an ExoPlayer PCM processor so it works for streamed and local audio.
 */
class EightDAudioProcessor : BaseAudioProcessor() {
    private var phase = 0.0
    private var wet = 0f

    // One-pole low-pass state for head-shadow simulation (one per ear).
    private var lpLeft = 0f
    private var lpRight = 0f

    // Delay lines for the interaural time delay (ITD).
    private var delayLeft = FloatArray(1)
    private var delayRight = FloatArray(1)
    private var delayIndex = 0

    // Two short feedback delays for the light stereo room reverb.
    private var rev1 = FloatArray(1)
    private var rev2 = FloatArray(1)
    private var revIndex = 0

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
        clearBuffers()
    }

    override fun onReset() {
        phase = 0.0
        wet = 0f
        clearBuffers()
    }

    private fun clearBuffers() {
        lpLeft = 0f
        lpRight = 0f
        delayLeft.fill(0f)
        delayRight.fill(0f)
        delayIndex = 0
        rev1.fill(0f)
        rev2.fill(0f)
        revIndex = 0
    }

    private fun ensureBuffers(sampleRate: Int) {
        // Max ITD ~0.65 ms is enough for a convincing head-width effect.
        val needed = max(2, (sampleRate * 0.0007f).roundToInt() + 2)
        if (delayLeft.size != needed) {
            delayLeft = FloatArray(needed)
            delayRight = FloatArray(needed)
            delayIndex = 0
        }
        // Room reflections around 30-42 ms, like a small studio room.
        val revSize = max(2, (sampleRate * 0.045f).roundToInt() + 2)
        if (rev1.size != revSize) {
            rev1 = FloatArray(revSize)
            rev2 = FloatArray(revSize)
            revIndex = 0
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
        ensureBuffers(sampleRate)
        val out = replaceOutputBuffer(remaining)

        // Slow, smooth orbit: one full circle every 8 seconds (0.125 Hz).
        val step = 1.0 / (sampleRate * 8.0)
        val wetStep = 1f / (sampleRate * 0.35f) // ~350 ms fade to avoid clicks
        // Reverb taps: ~29.7 ms and 37.1 ms, slightly different per ear.
        val d1 = (sampleRate * 0.0297f).roundToInt().coerceAtLeast(1)
        val d2 = (sampleRate * 0.0371f).roundToInt().coerceAtLeast(1)
        val maxDelay = (sampleRate * 0.00062f).coerceAtLeast(1f)

        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val inL = inputBuffer.short.toInt() / 32768f
                    val inR = inputBuffer.short.toInt() / 32768f
                    processFrame(inL, inR, maxDelay, d1, d2, step, wetStep) { l, r ->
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
                    processFrame(inL, inR, maxDelay, d1, d2, step, wetStep) { l, r ->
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
        d1: Int,
        d2: Int,
        step: Double,
        wetStep: Float,
        emit: (Float, Float) -> Unit,
    ) {
        val targetWet = if (AudioFx.eightDActive) 1f else 0f
        wet = when {
            wet < targetWet -> min(targetWet, wet + wetStep)
            wet > targetWet -> max(targetWet, wet - wetStep)
            else -> wet
        }

        // Treat the song as one source around the head: mono sum keeps the
        // movement clear instead of leaving half the stereo image in place.
        val mono = (inL + inR) * 0.5f

        val angle = 2.0 * PI * phase
        // Pan position: -1 = hard left, 0 = center, 1 = hard right.
        val pan = sin(angle).toFloat()
        val absPan = abs(pan)

        // Constant-power gains keep the loudness steady across the sweep.
        val panNorm = (pan + 1f) * 0.5f
        val rightGain = sqrt(panNorm)
        val leftGain = sqrt(1f - panNorm)

        // Head shadow: the far ear hears slightly less high end.
        val shadowCut = 0.16f + 0.5f * absPan
        lpLeft += (if (pan > 0f) shadowCut else 0.5f) * (mono - lpLeft)
        lpRight += (if (pan < 0f) shadowCut else 0.5f) * (mono - lpRight)
        val shadowL = if (pan > 0f) mono + (lpLeft - mono) * 0.85f else mono
        val shadowR = if (pan < 0f) mono + (lpRight - mono) * 0.85f else mono

        // ITD: delay the far ear by up to ~0.6 ms. The near ear hears it at once.
        delayLeft[delayIndex] = shadowL
        delayRight[delayIndex] = shadowR
        val delaySamples = maxDelay * absPan
        val delayedL = if (pan > 0f) readDelay(delayLeft, delaySamples) else shadowL
        val delayedR = if (pan < 0f) readDelay(delayRight, delaySamples) else shadowR
        delayIndex++
        if (delayIndex >= delayLeft.size) delayIndex = 0

        val moveL = delayedL * leftGain
        val moveR = delayedR * rightGain

        // Light room reverb so the sound sits outside the head.
        val r1 = rev1[revIndex]
        val r2 = rev2[revIndex]
        val feedback = 0.32f
        rev1[revIndex] = mono * 0.5f + r1 * feedback
        rev2[revIndex] = mono * 0.5f + r2 * feedback
        val revRead1 = (revIndex - d1 + rev1.size) % rev1.size
        val revRead2 = (revIndex - d2 + rev2.size) % rev2.size
        val wet1 = rev1[revRead1]
        val wet2 = rev2[revRead2]
        revIndex++
        if (revIndex >= rev1.size) revIndex = 0

        // Cross-mix the two reflections for a wider, smoother tail. Kept low so
        // words stay clear; about 20% wet in total.
        val reverbL = (wet1 * 0.8f + wet2 * 0.2f) * 0.24f
        val reverbR = (wet2 * 0.8f + wet1 * 0.2f) * 0.24f

        val mixedL = moveL + reverbL
        val mixedR = moveR + reverbR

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
