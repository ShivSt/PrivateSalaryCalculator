package com.privacy.salarycalc.settings

import android.content.Context
import com.privacy.salarycalc.ui.theme.ThemeMode

/**
 * Tiny on-device settings store backed by SharedPreferences.
 *
 * IMPORTANT: this saves ONLY appearance and privacy preferences (theme, dynamic color,
 * screenshot blocking). No salary, income, or any other user-entered value is ever
 * persisted. There is no network access.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
        set(value) {
            prefs.edit().putString(KEY_THEME, value.name).apply()
        }

    /** Material You dynamic color (Android 12+). Off by default. */
    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, value).apply()
        }

    /** Block screenshots and screen recording with FLAG_SECURE. Off by default. */
    var blockScreenshots: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BLOCK_SCREENSHOTS, value).apply()
        }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_BLOCK_SCREENSHOTS = "block_screenshots"
    }
}
