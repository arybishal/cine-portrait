package app.cineportrait.player.settings

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf

/**
 * Local preferences only. Nothing leaves the device.
 *
 * Liquid Glass is ON by default and is never switched off automatically by device
 * power, frame rate or battery. Only the Settings toggle changes it.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("cine_portrait_settings", Context.MODE_PRIVATE)

    private val _glassEnabled = mutableStateOf(prefs.getBoolean(KEY_GLASS, true))
    val glassEnabled: State<Boolean> get() = _glassEnabled

    /** 0 = follow system, 1 = light, 2 = dark. */
    private val _themeMode = mutableIntStateOf(prefs.getInt(KEY_THEME, 0))
    val themeMode: State<Int> get() = _themeMode

    /** Smart Reframe follow strength: 0 = loose crop, 1 = tight crop. Default 0.5. */
    private val _followStrength = mutableFloatStateOf(prefs.getFloat(KEY_FOLLOW, 0.5f))
    val followStrength: State<Float> get() = _followStrength

    /** Speaker-mode battery saver: 2 analysis samples per second instead of 4. */
    private val _batterySaverAnalysis = mutableStateOf(prefs.getBoolean(KEY_BATTERY_SAVER, false))
    val batterySaverAnalysis: State<Boolean> get() = _batterySaverAnalysis

    /** Subtitle text size scale: 0.75 small .. 1.5 large. */
    private val _subtitleSize = mutableFloatStateOf(prefs.getFloat(KEY_SUB_SIZE, 1f))
    val subtitleSize: State<Float> get() = _subtitleSize

    /** Subtitle colour: white, teal or grey (cool palette only). */
    private val _subtitleColor = mutableStateOf(prefs.getString(KEY_SUB_COLOR, "white") ?: "white")
    val subtitleColor: State<String> get() = _subtitleColor

    /** Dark background box behind subtitle text. */
    private val _subtitleBackground = mutableStateOf(prefs.getBoolean(KEY_SUB_BG, true))
    val subtitleBackground: State<Boolean> get() = _subtitleBackground

    fun setGlassEnabled(enabled: Boolean) {
        _glassEnabled.value = enabled
        prefs.edit().putBoolean(KEY_GLASS, enabled).apply()
    }

    fun setThemeMode(mode: Int) {
        _themeMode.value = mode
        prefs.edit().putInt(KEY_THEME, mode).apply()
    }

    fun setFollowStrength(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _followStrength.value = clamped
        prefs.edit().putFloat(KEY_FOLLOW, clamped).apply()
    }

    fun setBatterySaverAnalysis(enabled: Boolean) {
        _batterySaverAnalysis.value = enabled
        prefs.edit().putBoolean(KEY_BATTERY_SAVER, enabled).apply()
    }

    fun setSubtitleSize(value: Float) {
        val clamped = value.coerceIn(0.75f, 1.5f)
        _subtitleSize.value = clamped
        prefs.edit().putFloat(KEY_SUB_SIZE, clamped).apply()
    }

    fun setSubtitleColor(name: String) {
        val safe = if (name in setOf("white", "teal", "grey")) name else "white"
        _subtitleColor.value = safe
        prefs.edit().putString(KEY_SUB_COLOR, safe).apply()
    }

    fun setSubtitleBackground(enabled: Boolean) {
        _subtitleBackground.value = enabled
        prefs.edit().putBoolean(KEY_SUB_BG, enabled).apply()
    }

    private companion object {
        const val KEY_GLASS = "glass_enabled"
        const val KEY_BATTERY_SAVER = "reframe_battery_saver"
        const val KEY_SUB_SIZE = "subtitle_size"
        const val KEY_SUB_COLOR = "subtitle_color"
        const val KEY_SUB_BG = "subtitle_background"
        const val KEY_THEME = "theme_mode"
        const val KEY_FOLLOW = "reframe_follow_strength"
    }
}
