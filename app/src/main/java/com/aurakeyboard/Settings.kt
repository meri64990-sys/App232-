package com.aurakeyboard

import android.content.Context
import android.content.SharedPreferences

/**
 * Central `SharedPreferences` access for the whole app.
 *
 * The IME service registers an [SharedPreferences.OnSharedPreferenceChangeListener]
 * on the same store, so every toggle/slider in [MainActivity] is applied to the
 * running keyboard instantly — no IME restart needed.
 */
object Prefs {
    const val FILE = "aura_prefs"

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // ---- Effects ---------------------------------------------------------
    const val FX_ENABLED = "fx_enabled"
    const val FX_RIPPLE = "fx_ripple"
    const val RIPPLE_COUNT = "ripple_count"        // 1..3
    const val RIPPLE_DURATION_MS = "ripple_duration_ms" // 250..900
    const val RIPPLE_THICKNESS_DP = "ripple_thickness_dp" // 2..10
    const val RIPPLE_RADIUS_DP = "ripple_radius_dp"       // 30..150
    const val RIPPLE_COLOR_MODE = "ripple_color_mode"     // 0 accent, 1 gradient, 2 rainbow
    const val FX_POPUP = "fx_popup"
    const val FX_BOUNCE = "fx_bounce"
    const val FX_GLOW = "fx_glow"
    const val FX_TRAIL = "fx_trail"

    // ---- Game / performance ---------------------------------------------
    const val GAME_MODE_MANUAL = "game_mode_manual"
    const val GAME_AUTO = "game_auto"
    const val GAME_INSTANT_DOWN = "game_instant_down"
    const val GAME_LIGHT_EFFECTS = "game_light_effects"
    const val REDUCE_ON_POWERSAVE = "reduce_on_powersave"

    // ---- Appearance ------------------------------------------------------
    const val THEME = "theme"                     // 0 dark, 1 amoled, 2 light, 3 graphite
    const val ACCENT = "accent"                   // preset index
    const val HEIGHT_SCALE = "height_scale"       // 80..130 (%)
    const val FONT_SCALE = "font_scale"           // 80..140 (%)
    const val CORNER_DP = "corner_dp"             // 0..24
    const val GAP_DP = "gap_dp"                   // 2..10
    const val NUMBER_ROW = "number_row"

    // ---- Convenience / gestures -----------------------------------------
    const val GESTURES = "gestures_enabled"
    const val SPACE_SWIPE_LANG = "space_swipe_lang" // swipe UP on space switches layout
    const val DOUBLE_SPACE_PERIOD = "double_space_period"
    const val AUTO_SPACE_PUNCT = "auto_space_punct"
    const val VIBRATION = "vibration_enabled"
    const val VIBRATION_STRENGTH = "vibration_strength" // 1..3

    // ---- Toolbar / clipboard --------------------------------------------
    const val TOOLBAR = "toolbar_enabled"
    const val TOOLBAR_EXPANDED = "toolbar_expanded"
    const val CLIPBOARD = "clipboard_enabled"
    const val ONE_HANDED = "one_handed"           // 0 off, 1 left, 2 right

    fun fxEnabled(p: SharedPreferences) = p.getBoolean(FX_ENABLED, true)
    fun fxRipple(p: SharedPreferences) = p.getBoolean(FX_RIPPLE, true)
    fun rippleCount(p: SharedPreferences) = p.getInt(RIPPLE_COUNT, 2)
    fun rippleDurationMs(p: SharedPreferences) = p.getInt(RIPPLE_DURATION_MS, 550)
    fun rippleThicknessDp(p: SharedPreferences) = p.getInt(RIPPLE_THICKNESS_DP, 5)
    fun rippleRadiusDp(p: SharedPreferences) = p.getInt(RIPPLE_RADIUS_DP, 84)
    fun rippleColorMode(p: SharedPreferences) = p.getInt(RIPPLE_COLOR_MODE, 0)
    fun fxPopup(p: SharedPreferences) = p.getBoolean(FX_POPUP, true)
    fun fxBounce(p: SharedPreferences) = p.getBoolean(FX_BOUNCE, true)
    fun fxGlow(p: SharedPreferences) = p.getBoolean(FX_GLOW, true)
    fun fxTrail(p: SharedPreferences) = p.getBoolean(FX_TRAIL, true)

    fun gameManual(p: SharedPreferences) = p.getBoolean(GAME_MODE_MANUAL, false)
    fun gameAuto(p: SharedPreferences) = p.getBoolean(GAME_AUTO, true)
    fun gameInstantDown(p: SharedPreferences) = p.getBoolean(GAME_INSTANT_DOWN, true)
    fun gameLightEffects(p: SharedPreferences) = p.getBoolean(GAME_LIGHT_EFFECTS, true)
    fun reduceOnPowersave(p: SharedPreferences) = p.getBoolean(REDUCE_ON_POWERSAVE, true)

    fun theme(p: SharedPreferences) = p.getInt(THEME, 0)
    fun accent(p: SharedPreferences) = p.getInt(ACCENT, 0)
    fun heightScale(p: SharedPreferences) = p.getInt(HEIGHT_SCALE, 100)
    fun fontScale(p: SharedPreferences) = p.getInt(FONT_SCALE, 100)
    fun cornerDp(p: SharedPreferences) = p.getInt(CORNER_DP, 16)
    fun gapDp(p: SharedPreferences) = p.getInt(GAP_DP, 5)
    fun numberRow(p: SharedPreferences) = p.getBoolean(NUMBER_ROW, false)

    fun gestures(p: SharedPreferences) = p.getBoolean(GESTURES, true)
    fun spaceSwipeLang(p: SharedPreferences) = p.getBoolean(SPACE_SWIPE_LANG, true)
    fun doubleSpacePeriod(p: SharedPreferences) = p.getBoolean(DOUBLE_SPACE_PERIOD, true)
    fun autoSpacePunct(p: SharedPreferences) = p.getBoolean(AUTO_SPACE_PUNCT, false)
    fun vibration(p: SharedPreferences) = p.getBoolean(VIBRATION, true)
    fun vibrationStrength(p: SharedPreferences) = p.getInt(VIBRATION_STRENGTH, 2)

    fun toolbar(p: SharedPreferences) = p.getBoolean(TOOLBAR, true)
    fun toolbarExpanded(p: SharedPreferences) = p.getBoolean(TOOLBAR_EXPANDED, true)
    fun clipboard(p: SharedPreferences) = p.getBoolean(CLIPBOARD, true)
    fun oneHanded(p: SharedPreferences) = p.getInt(ONE_HANDED, 0)
}

/** Accent color presets (ARGB). Index matches the settings spinner. */
object Accents {
    val COLORS = intArrayOf(
        0xFF22D3EE.toInt(), // cyan
        0xFF8B5CF6.toInt(), // violet
        0xFFF472B6.toInt(), // pink
        0xFF4ADE80.toInt(), // green
        0xFFFB923C.toInt(), // orange
        0xFF60A5FA.toInt()  // blue
    )
    val NAMES = arrayOf("Бирюзовый", "Фиолетовый", "Розовый", "Зелёный", "Оранжевый", "Синий")
    fun color(index: Int): Int =
        COLORS[if (index in COLORS.indices) index else 0]
}

/**
 * Visual theme palette. Colours are materialised once when settings change —
 * never inside the draw loop.
 */
class Palette(
    val background: Int,
    val keyBg: Int,
    val keyBgPressed: Int,
    val keyBgSpecial: Int,
    val keyText: Int,
    val subText: Int,
    val toolbarBg: Int,
    val accent: Int,
    val accent2: Int,
    val popupBg: Int,
    val border: Int
)

object Themes {
    const val DARK = 0
    const val AMOLED = 1
    const val LIGHT = 2
    const val GRAPHITE = 3

    val NAMES = arrayOf("Тёмная", "AMOLED (чёрная)", "Светлая", "Графитовая")

    fun build(theme: Int, accent: Int): Palette {
        val acc = Accents.color(accent)
        val acc2 = shiftHue(acc, 40f)
        return when (theme) {
            AMOLED -> Palette(
                background = 0xFF000000.toInt(),
                keyBg = 0xFF17171C.toInt(),
                keyBgPressed = 0xFF26262E.toInt(),
                keyBgSpecial = 0xFF1E1E24.toInt(),
                keyText = 0xFFF5F7FA.toInt(),
                subText = 0xFF7A8494.toInt(),
                toolbarBg = 0xFF0A0A0D.toInt(),
                accent = acc,
                accent2 = acc2,
                popupBg = 0xFF2A2A32.toInt(),
                border = 0xFF000000.toInt()
            )
            LIGHT -> Palette(
                background = 0xFFDDE3EA.toInt(),
                keyBg = 0xFFFFFFFF.toInt(),
                keyBgPressed = 0xFFE2E8F0.toInt(),
                keyBgSpecial = 0xFFCBD5E1.toInt(),
                keyText = 0xFF111827.toInt(),
                subText = 0xFF64748B.toInt(),
                toolbarBg = 0xFFE8EDF3.toInt(),
                accent = acc,
                accent2 = acc2,
                popupBg = 0xFFFFFFFF.toInt(),
                border = 0x00000000
            )
            GRAPHITE -> Palette(
                background = 0xFF232323.toInt(),
                keyBg = 0xFF343434.toInt(),
                keyBgPressed = 0xFF454545.toInt(),
                keyBgSpecial = 0xFF2C2C2C.toInt(),
                keyText = 0xFFF1F1F1.toInt(),
                subText = 0xFF9A9A9A.toInt(),
                toolbarBg = 0xFF1B1B1B.toInt(),
                accent = acc,
                accent2 = acc2,
                popupBg = 0xFF3D3D3D.toInt(),
                border = 0xFF1A1A1A.toInt()
            )
            else -> Palette(
                background = 0xFF0B1220.toInt(),
                keyBg = 0xFF1B2740.toInt(),
                keyBgPressed = 0xFF2A3A5C.toInt(),
                keyBgSpecial = 0xFF141E33.toInt(),
                keyText = 0xFFF5F7FA.toInt(),
                subText = 0xFF8494B3.toInt(),
                toolbarBg = 0xFF0D1626.toInt(),
                accent = acc,
                accent2 = acc2,
                popupBg = 0xFF26334F.toInt(),
                border = 0xFF0B1220.toInt()
            )
        }
    }

    /** Rotates hue of an ARGB colour using a reusable scratch array (settings-time only). */
    private fun shiftHue(argb: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            android.graphics.Color.red(argb),
            android.graphics.Color.green(argb),
            android.graphics.Color.blue(argb),
            hsv
        )
        hsv[0] = (hsv[0] + degrees) % 360f
        return android.graphics.Color.HSVToColor(hsv)
    }
}
