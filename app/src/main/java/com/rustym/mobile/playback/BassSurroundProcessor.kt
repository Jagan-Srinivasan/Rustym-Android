package com.rustym.mobile.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time bass boost and surround sound for stereo PCM audio.
 *
 * - Bass boost: a low-shelf filter around 100 Hz (up to about +12 dB) with a smooth limiter,
 *   so the effect is audible on every phone, not only where the platform BassBoost works.
 * - Surround: mid/side stereo widening plus a short delayed side signal for a spacious feel.
 *   The mono centre (vocals) stays clear.
 *
 * Passthrough byte-for-byte when both sliders are at zero.
 */
class BassSurroundProcessor : BaseAudioProcessor() {
    private var bassCur = 0f
    private var surroundCur = 0f

    // Normalised low-shelf biquad coefficients and per-channel state [x1, x2, y1, y2].
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var lastBass = -1f
    private val stateL = FloatArray(4)
    private val stateR = FloatArray(4)

    // Side-channel delay line for surround spaciousness (up to about 10 ms).
    private var sideDelay = FloatArray(2)
    private var sideIndex = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) return AudioProcessor.AudioFormat.NOT_SET
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun onFlush() {
        stateL.fill(0f)
        stateR.fill(0f)
        sideDelay.fill(0f)
        sideIndex = 0
    }

    override fun onReset() {
        bassCur = 0f
        surroundCur = 0f
        lastBass = -1f
        b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
        onFlush()
    }

    private fun updateShelf(sampleRate: Int, bass: Float) {
        if (abs(bass - lastBass) < 0.002f) return
        lastBass = bass
        if (bass <= 0.001f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            stateL.fill(0f)
            stateR.fill(0f)
            return
        }
        // Low shelf at 100 Hz, slope S = 1 (Audio EQ Cookbook).
        val a = 10.0.pow((bass * 12.0) / 40.0)
        val w0 = 2.0 * PI * 100.0 / sampleRate
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat()
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat()
        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat()
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat()
        a2 = (((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat()
    }

    private fun shelf(x: Float, s: FloatArray): Float {
        val y = b0 * x + b1 * s[0] + b2 * s[1] - a1 * s[2] - a2 * s[3]
        s[1] = s[0]
        s[0] = x
        s[3] = s[2]
        s[2] = y
        return y
    }

    private fun ensureDelay(sampleRate: Int) {
        val needed = (sampleRate * 0.010f).roundToInt() + 2
        if (sideDelay.size != needed) {
            sideDelay = FloatArray(needed)
            sideIndex = 0
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val format = inputAudioFormat
        val supported = format.channelCount == 2 &&
            (format.encoding == C.ENCODING_PCM_16BIT || format.encoding == C.ENCODING_PCM_FLOAT)

        val bassTarget = AudioFx.bassLive.coerceIn(0f, 1f)
        val surroundTarget = AudioFx.surroundLive.coerceIn(0f, 1f)
        val off = bassTarget <= 0.001f && surroundTarget <= 0.001f &&
            bassCur <= 0.001f && surroundCur <= 0.001f

        if (!supported || off) {
            bassCur = 0f
            surroundCur = 0f
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val sampleRate = format.sampleRate.coerceAtLeast(8000)
        // Smooth slider changes so they do not click.
        bassCur += (bassTarget - bassCur) * 0.25f
        surroundCur += (surroundTarget - surroundCur) * 0.25f
        updateShelf(sampleRate, bassCur)
        ensureDelay(sampleRate)
        val bassOn = bassCur > 0.001f
        val surroundOn = surroundCur > 0.001f
        val sideDelaySamples = surroundCur * sampleRate * 0.008f
        val widthGain = 1f + 1.3f * surroundCur

        val out = replaceOutputBuffer(remaining)
        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val inL = inputBuffer.short.toInt() / 32768f
                    val inR = inputBuffer.short.toInt() / 32768f
                    processFrame(inL, inR, bassOn, surroundOn, widthGain, sideDelaySamples) { l, r ->
                        out.putShort(floatToPcm16(l))
                        out.putShort(floatToPcm16(r))
                    }
                }
                while (inputBuffer.hasRemaining()) out.put(inputBuffer.get())
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    val inL = inputBuffer.float
                    val inR = inputBuffer.float
                    processFrame(inL, inR, bassOn, surroundOn, widthGain, sideDelaySamples) { l, r ->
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
        bassOn: Boolean,
        surroundOn: Boolean,
        widthGain: Float,
        sideDelaySamples: Float,
        emit: (Float, Float) -> Unit,
    ) {
        val l = if (bassOn) shelf(inL, stateL) else inL
        val r = if (bassOn) shelf(inR, stateR) else inR

        var outL = l
        var outR = r
        if (surroundOn) {
            val mid = (l + r) * 0.5f
            val side = (l - r) * 0.5f
            val widened = side * widthGain
            // Delayed copy of the side signal: adds depth while the mono centre stays unchanged.
            val size = sideDelay.size
            val d = sideDelaySamples.coerceIn(0f, (size - 2).toFloat())
            val i0 = (sideIndex - d.toInt() + size * 2) % size
            val i1 = (i0 - 1 + size) % size
            val frac = d - d.toInt()
            val delayed = sideDelay[i0] + (sideDelay[i1] - sideDelay[i0]) * frac
            sideDelay[sideIndex] = widened
            sideIndex++
            if (sideIndex >= size) sideIndex = 0
            val sideOut = widened * 0.8f + delayed * 0.55f
            outL = mid + sideOut
            outR = mid - sideOut
        }
        emit(softClip(outL), softClip(outR))
    }

    /** Smooth limiter: clean below 0.8, rounds off peaks above it instead of harsh clipping. */
    private fun softClip(x: Float): Float {
        val a = abs(x)
        if (a <= 0.8f) return x
        val over = (a - 0.8f) / 0.2f
        val y = 0.8f + 0.2f * (over / (1f + over))
        return if (x < 0f) -y else y
    }

    private fun floatToPcm16(v: Float): Short {
        val clamped = v.coerceIn(-1f, 1f)
        val scaled = (clamped * 32767f).roundToInt()
        return scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}
