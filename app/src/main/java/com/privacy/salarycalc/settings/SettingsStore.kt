package com.privacy.salarycalc.settings

import android.content.Context
import com.privacy.salarycalc.ui.theme.ThemeMode

/**
 * Tiny on-device settings store backed by SharedPreferences.
 *
 * IMPORTANT: this saves ONLY the appearance preference. No salary, income, or any
 * other user-entered value is ever persisted. There is no network access.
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

    private companion object {
        const val KEY_THEME = "theme_mode"
    }
}
