package com.rustym.mobile.ui

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import com.rustym.mobile.R

/** One complete colour set. Every screen reads its colours from the active Palette. */
@Immutable
class Palette(
    val name: String,
    val isLight: Boolean,
    val accent: Color,
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val dim: Color,
    val onBg: Color,
) {
    /** Glyph colour for icons/text drawn on top of [accent]. Prefers white unless Ink is much clearer. */
    val onAccent: Color
        get() {
            val onWhite = ColorUtils.calculateContrast(accent.toArgb(), Color.White.toArgb())
            val onInk = ColorUtils.calculateContrast(accent.toArgb(), Ink.toArgb())
            return if (onInk > onWhite * 1.6f) Ink else Color.White
        }
}

private val Ink = Color(0xFF121216)

/** Keep a usable accent on both dark and light surfaces without throwing away the song's hue. */
private fun Palette.withAccentColor(color: Color) = Palette(name, isLight, color, bg, surface1, surface2, dim, onBg)

/** Lift dark/grey/brown artwork colours until icons drawn with them stay visible. */
private fun Palette.withSafeAccent(fallback: Color): Palette =
    withAccentColor(readableAccent(accent, listOf(bg, surface1, surface2), isLight, fallback))

private fun readableAccent(color: Color, backgrounds: List<Color>, isLight: Boolean, fallback: Color): Color {
    var result = color
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(result.toArgb(), hsv)

    // Near-grey artwork has no hue to preserve; borrow the chosen accent's hue so it still reads
    // as a colour instead of a flat grey that disappears into the background.
    if (hsv[1] < 0.18f) {
        val preferred = FloatArray(3)
        AndroidColor.colorToHSV(fallback.toArgb(), preferred)
        result = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(preferred[0], 0.35f, hsv[2].coerceAtLeast(0.45f)),
            ),
        )
    }

    val target = if (isLight) Color.Black else Color.White
    val minContrast = 4.5f
    for (ignored in 0 until 24) {
        if (backgrounds.all { ColorUtils.calculateContrast(result.toArgb(), it.toArgb()) >= minContrast }) break
        result = mix(result, target, 0.08f)
    }
    return result
}

private fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red * (1 - t) + b.red * t,
    green = a.green * (1 - t) + b.green * t,
    blue = a.blue * (1 - t) + b.blue * t,
    alpha = 1f,
)

val MidnightPalette = Palette(
    name = "Midnight", isLight = false,
    accent = Color(0xFFFF3D5E), bg = Color(0xFF0F0F14),
    surface1 = Color(0xFF17171F), surface2 = Color(0xFF20202A),
    dim = Color(0xFF9A9AA8), onBg = Color(0xFFF2F2F6),
)

val AmoledPalette = Palette(
    name = "AMOLED", isLight = false,
    accent = Color(0xFFFF3D5E), bg = Color(0xFF000000),
    surface1 = Color(0xFF0B0B0E), surface2 = Color(0xFF16161B),
    dim = Color(0xFF8E8E9A), onBg = Color(0xFFF2F2F6),
)

val LightPalette = Palette(
    name = "Light", isLight = true,
    accent = Color(0xFFE8274A), bg = Color(0xFFF6F6FA),
    surface1 = Color(0xFFFFFFFF), surface2 = Color(0xFFE9E9F0),
    dim = Color(0xFF6B6B7A), onBg = Color(0xFF14141A),
)

val AllPalettes = listOf(MidnightPalette, AmoledPalette, LightPalette)

/** Holds the chosen theme (observable by Compose) and persists it. */
object ThemeStore {
    private const val PREFS = "rustym_settings"
    private const val KEY = "theme"
    private const val ACCENT_KEY = "accent"
    private const val GLASS_KEY = "glass"
    private const val DYNAMIC_KEY = "dynamic_colors"
    private const val ARTWORK_KEY = "artwork_tint"
    private const val VIOLET_HEART_FONT_KEY = "violet_heart_font"
    private var prefs: SharedPreferences? = null

    val violetHeartFontFamily = FontFamily(Font(R.font.violet_heart))
    const val VIOLET_HEART_FONT_NAME = "Violet Heart"
    const val VIOLET_HEART_FONT_CREATOR = "Chariesa"

    var palette by mutableStateOf(MidnightPalette)
        private set
    /** The raw user choice, before contrast correction (settings highlight uses this). */
    var selectedAccent by mutableStateOf(MidnightPalette.accent)
        private set
    var glassEffects by mutableStateOf(true)
        private set
    var useDynamicColors by mutableStateOf(false)
        private set
    /** Colour the app from the song's cover art. Off = use the picked accent colour. */
    var artworkTint by mutableStateOf(true)
        private set
    /** Optional app font theme copied from the user's installed "Violet Heart" theme. */
    var violetHeartFont by mutableStateOf(false)
        private set
    private var basePalette: Palette = MidnightPalette

    val accentChoices = listOf(
        Color(0xFFFF3D5E), Color(0xFF7C4DFF), Color(0xFF00BFA5),
        Color(0xFF29B6F6), Color(0xFFFFB300), Color(0xFFFF7043),
        Color(0xFFEC407A), Color(0xFF9CCC65),
    )

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        val saved = p.getString(KEY, null)
        basePalette = AllPalettes.firstOrNull { it.name == saved } ?: MidnightPalette
        val accent = Color(p.getInt(ACCENT_KEY, basePalette.accent.toArgb()))
        selectedAccent = accent
        glassEffects = p.getBoolean(GLASS_KEY, true)
        useDynamicColors = p.getBoolean(DYNAMIC_KEY, false)
        artworkTint = p.getBoolean(ARTWORK_KEY, true)
        violetHeartFont = p.getBoolean(VIOLET_HEART_FONT_KEY, false)
        palette = basePalette.withSafeAccent(accent)
    }

    fun select(p: Palette) {
        basePalette = p
        selectedAccent = p.accent
        palette = p.withSafeAccent(p.accent)
        prefs?.edit()?.putString(KEY, p.name)?.putInt(ACCENT_KEY, p.accent.toArgb())?.apply()
    }

    /** Picking a colour stops cover-art tinting, so the chosen colour is kept while music plays. */
    fun selectAccent(color: Color) {
        selectedAccent = color
        artworkTint = false
        palette = basePalette.withSafeAccent(color)
        prefs?.edit()?.putInt(ACCENT_KEY, color.toArgb())?.putBoolean(ARTWORK_KEY, false)?.apply()
    }

    fun updateArtworkTint(enabled: Boolean) {
        artworkTint = enabled
        prefs?.edit()?.putBoolean(ARTWORK_KEY, enabled)?.apply()
        palette = basePalette.withSafeAccent(selectedAccent)
    }

    fun updateGlassEffects(enabled: Boolean) {
        glassEffects = enabled
        prefs?.edit()?.putBoolean(GLASS_KEY, enabled)?.apply()
    }

    /** Material You: derive every colour from the user's wallpaper (Android 12+). */
    fun updateDynamicColors(enabled: Boolean) {
        useDynamicColors = enabled
        prefs?.edit()?.putBoolean(DYNAMIC_KEY, enabled)?.apply()
    }

    /** Use the bundled Violet Heart font across the app UI. */
    fun updateVioletHeartFont(enabled: Boolean) {
        violetHeartFont = enabled
        prefs?.edit()?.putBoolean(VIOLET_HEART_FONT_KEY, enabled)?.apply()
    }

    /** Colours the whole app from the last played song: accent + tinted background/surfaces.
     *  Dark/grey/brown swatches are contrast-lifted instead of making icon glyphs disappear. */
    fun applyArtworkAccent(color: Color) {
        if (!artworkTint) return
        val tinted = basePalette.withArtwork(color)
        palette = tinted.withSafeAccent(basePalette.accent)
    }

    /** Blend the artwork colour into bg + surfaces so every section follows the song. */
    private fun Palette.withArtwork(color: Color): Palette {
        val bgWeight = when {
            isLight -> 0.10f
            bg == AmoledPalette.bg -> 0.12f
            else -> 0.18f
        }
        return Palette(
            name = name, isLight = isLight,
            accent = color,
            bg = mix(bg, color, bgWeight),
            surface1 = mix(surface1, color, bgWeight * 0.55f),
            surface2 = mix(surface2, color, bgWeight * 0.45f),
            dim = dim, onBg = onBg,
        )
    }
}

val LocalPalette = staticCompositionLocalOf { MidnightPalette }

// These keep their old names so every existing screen picks up the active theme automatically.
val Accent: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
val Bg: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.bg
val Surface1: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.surface1
val Surface2: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.surface2
val Dim: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.dim
val OnAccent: Color
    @Composable @ReadOnlyComposable get() = LocalPalette.current.onAccent

private fun Palette.toScheme(): ColorScheme {
    val base = if (isLight) lightColorScheme() else darkColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        background = bg,
        onBackground = onBg,
        surface = surface1,
        onSurface = onBg,
        surfaceVariant = surface2,
        onSurfaceVariant = dim,
        secondaryContainer = surface2,
        onSecondaryContainer = onBg,
        surfaceContainerLow = surface1,
        surfaceContainer = surface1,
        surfaceContainerHigh = surface2,
        surfaceContainerHighest = surface2,
        outline = dim.copy(alpha = 0.55f),
        outlineVariant = dim.copy(alpha = 0.25f),
    )
}

private fun Typography.withFontFamily(fontFamily: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = fontFamily),
    displayMedium = displayMedium.copy(fontFamily = fontFamily),
    displaySmall = displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = titleLarge.copy(fontFamily = fontFamily),
    titleMedium = titleMedium.copy(fontFamily = fontFamily),
    titleSmall = titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = bodySmall.copy(fontFamily = fontFamily),
    labelLarge = labelLarge.copy(fontFamily = fontFamily),
    labelMedium = labelMedium.copy(fontFamily = fontFamily),
    labelSmall = labelSmall.copy(fontFamily = fontFamily),
)

@Composable
fun RustymTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val base = ThemeStore.palette
    val config = LocalConfiguration.current
    // Material You: when enabled on Android 12+, every token comes from the wallpaper palette.
    // remember() keeps the Palette identity stable, so the MaterialTheme scheme is not rebuilt
    // on every recomposition.
    val p = if (ThemeStore.useDynamicColors && android.os.Build.VERSION.SDK_INT >= 31) {
        val dyn = if (base.isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        remember(base.isLight, ThemeStore.selectedAccent, config) {
            Palette(
                name = "Material You", isLight = base.isLight,
                accent = dyn.primary, bg = dyn.background,
                surface1 = dyn.surfaceContainerLow, surface2 = dyn.surfaceContainer,
                dim = dyn.onSurfaceVariant, onBg = dyn.onBackground,
            ).withSafeAccent(ThemeStore.selectedAccent)
        }
    } else base
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.setBackgroundDrawable(ColorDrawable(p.bg.toArgb()))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = p.isLight
                controller.isAppearanceLightNavigationBars = p.isLight
            }
        }
    }
    val scheme = remember(p) { p.toScheme() }
    val typography = remember(ThemeStore.violetHeartFont) {
        val baseType = Typography()
        if (ThemeStore.violetHeartFont) baseType.withFontFamily(ThemeStore.violetHeartFontFamily) else baseType
    }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        // Without this, any Text drawn outside a Scaffold/Surface falls back to black.
        CompositionLocalProvider(
            LocalPalette provides p,
            LocalContentColor provides p.onBg,
        ) { content() }
    }
}
