package com.rustym.mobile.playback

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Different ways the 8D effect moves the sound around the head. */
enum class EightDStyle(val label: String) {
    ORBIT("Orbit"),
    FAST("Fast spin"),
    SLOW("Slow drift"),
    FIGURE8("Figure 8"),
    WIDE("Wide room"),
}

/**
 * Session-scoped sound effects, the way premium players do it:
 * 5-band equalizer, bass boost, surround (virtualizer) and 8D rotation.
 * Created against the player's audio session and driven from Compose state
 * so the Settings page and the Now Playing popover stay in sync.
 */
object AudioFx {
    private const val PREFS = "rustym_sound"
    private var prefs: SharedPreferences? = null

    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    var eqEnabled by mutableStateOf(false)
        private set
    var bandCount by mutableStateOf(0)
        private set
    var bandGains by mutableStateOf<List<Int>>(emptyList()) // band level in milli-bel (-1500..1500)
        private set
    var bandRange by mutableStateOf(-1500 to 1500)
        private set
    var bandLabels by mutableStateOf<List<String>>(emptyList())
        private set
    var bassPercent by mutableStateOf(0) // 0..100
        private set
    var surroundPercent by mutableStateOf(0) // 0..100
        private set
    var eightD by mutableStateOf(false)
        private set
    var eightDStyle by mutableStateOf(EightDStyle.ORBIT)
        private set

    /** Read on every audio buffer by the audio processors; must stay plain, no Compose. */
    @Volatile
    @JvmField
    var eightDActive: Boolean = false

    @Volatile
    @JvmField
    var eightDActiveStyle: EightDStyle = EightDStyle.ORBIT

    /** 0..1 live values for [BassSurroundProcessor]. */
    @Volatile
    @JvmField
    var bassLive: Float = 0f

    @Volatile
    @JvmField
    var surroundLive: Float = 0f

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        eqEnabled = prefs?.getBoolean("eq_enabled", false) ?: false
        eightD = prefs?.getBoolean("eight_d", false) ?: false
        eightDActive = eightD
        bassPercent = prefs?.getInt("bass", 0) ?: 0
        surroundPercent = prefs?.getInt("surround", 0) ?: 0
        eightDStyle = prefs?.getString("eight_d_style", null)
            ?.let { saved -> EightDStyle.entries.firstOrNull { it.name == saved } }
            ?: EightDStyle.ORBIT
        eightDActiveStyle = eightDStyle
        bassLive = bassPercent / 100f
        surroundLive = surroundPercent / 100f
    }

    /** Bind the effects to the player's audio session; called on session creation / change. */
    fun attach(sessionId: Int) {
        if (sessionId == 0) return
        releaseFx()
        runCatching {
            equalizer = Equalizer(0, sessionId).apply {
                bandRange = (getBandLevelRange().getOrNull(0)?.toInt() ?: -1500) to
                    (getBandLevelRange().getOrNull(1)?.toInt() ?: 1500)
                bandCount = numberOfBands.toInt()
                val saved = prefs?.getString("eq_gains", null)
                    ?.split(',')?.mapNotNull { it.toIntOrNull() }.orEmpty()
                if (saved.size >= numberOfBands) {
                    for (b in 0 until numberOfBands) setBandLevel(b.toShort(), saved[b].toShort())
                }
                bandGains = (0 until numberOfBands).map { getBandLevel(it.toShort()).toInt() }
                bandLabels = (0 until numberOfBands).map { b ->
                    val hz = getCenterFreq(b.toShort()) / 1000 // mHz -> Hz
                    if (hz >= 1000) "%.1fk".format(hz / 1000f) else "${hz}Hz"
                }
                enabled = eqEnabled
            }
        }
        runCatching {
            bass = BassBoost(0, sessionId).apply {
                if (strengthSupported) setStrength((bassPercent * 10).coerceIn(0, 1000).toShort())
                enabled = bassPercent > 0
            }
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId).apply {
                if (strengthSupported) setStrength((surroundPercent * 10).coerceIn(0, 1000).toShort())
                enabled = surroundPercent > 0
            }
        }
    }

    fun setEqualizerEnabled(on: Boolean) {
        eqEnabled = on
        runCatching { equalizer?.enabled = on }
        prefs?.edit()?.putBoolean("eq_enabled", on)?.apply()
    }

    fun setBandGain(band: Int, levelMb: Int) {
        runCatching { equalizer?.setBandLevel(band.toShort(), levelMb.toShort()) }
        val gains = bandGains.toMutableList()
        if (band < gains.size) {
            gains[band] = levelMb
            bandGains = gains
        }
    }

    fun setBass(percent: Int) {
        bassPercent = percent.coerceIn(0, 100)
        bassLive = bassPercent / 100f
        runCatching {
            bass?.let { fx ->
                if (fx.strengthSupported) fx.setStrength((bassPercent * 10).coerceIn(0, 1000).toShort())
                fx.enabled = bassPercent > 0
            }
        }
    }

    fun setSurround(percent: Int) {
        surroundPercent = percent.coerceIn(0, 100)
        surroundLive = surroundPercent / 100f
        runCatching {
            virtualizer?.let { fx ->
                if (fx.strengthSupported) fx.setStrength((surroundPercent * 10).coerceIn(0, 1000).toShort())
                fx.enabled = surroundPercent > 0
            }
        }
    }

    /** Save the slider values once a drag ends (not on every tiny movement). */
    fun persist() {
        prefs?.edit()?.apply {
            if (bandGains.isNotEmpty()) putString("eq_gains", bandGains.joinToString(","))
            putInt("bass", bassPercent)
            putInt("surround", surroundPercent)
        }?.apply()
    }

    fun set8D(on: Boolean) {
        eightD = on
        eightDActive = on
        prefs?.edit()?.putBoolean("eight_d", on)?.apply()
    }

    fun set8DStyle(style: EightDStyle) {
        eightDStyle = style
        eightDActiveStyle = style
        prefs?.edit()?.putString("eight_d_style", style.name)?.apply()
    }

    private fun releaseFx() {
        runCatching { equalizer?.enabled = false; equalizer?.release() }
        runCatching { bass?.enabled = false; bass?.release() }
        runCatching { virtualizer?.enabled = false; virtualizer?.release() }
        equalizer = null; bass = null; virtualizer = null
    }

    fun release() {
        // eightDActive mirrors the saved eightD setting and stays as is, so a
        // restarted playback service keeps the 8D effect in its last state.
        releaseFx()
    }
}
