// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.settings

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.content.edit
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

/**
 * Tiny on-device settings store backed by SharedPreferences.
 *
 * IMPORTANT: this saves ONLY appearance, navigation, haptic and privacy preferences
 * (theme, dynamic color, navigation bar style, More layout, haptic feedback, screenshot blocking).
 * No salary, income, or any other user-entered value is ever persisted. No network access.
 */
class SettingsStore(
    context: Context,
) {
    private val prefs =
        context.applicationContext
            .getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() =
            runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
            }.getOrDefault(ThemeMode.SYSTEM)
        set(value) {
            prefs.edit { putString(KEY_THEME, value.name) }
        }

    /** Material You dynamic color (Android 12+). Off by default. */
    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) {
            prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, value) }
        }

    /** Haptic ticks on buttons and option taps (issue #99). On by default. */
    var hapticFeedback: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true)
        set(value) {
            prefs.edit { putBoolean(KEY_HAPTIC_FEEDBACK, value) }
        }

    /**
     * Block screenshots and screen recording with FLAG_SECURE. Off by default.
     *
     * Written with commit() rather than apply(): this is a security flag, and an
     * asynchronous write lost to a crash right after the toggle would silently leave
     * the app unblocked on the next launch. The value is a single boolean, so the
     * synchronous write is negligible.
     */
    var blockScreenshots: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false)

        @SuppressLint("ApplySharedPref")
        set(value) {
            prefs.edit(commit = true) { putBoolean(KEY_BLOCK_SCREENSHOTS, value) }
        }

    /** Bottom navigation style (#265). Classic by default; Floating is opt-in. */
    var navBarStyle: NavBarStyle
        get() =
            runCatching {
                NavBarStyle.valueOf(prefs.getString(KEY_NAV_BAR_STYLE, NavBarStyle.CLASSIC.name)!!)
            }.getOrDefault(NavBarStyle.CLASSIC)
        set(value) {
            prefs.edit { putString(KEY_NAV_BAR_STYLE, value.name) }
        }

    /** More tab presentation (#266). List by default. */
    var moreLayout: MoreLayout
        get() =
            runCatching {
                MoreLayout.valueOf(prefs.getString(KEY_MORE_LAYOUT, MoreLayout.LIST.name)!!)
            }.getOrDefault(MoreLayout.LIST)
        set(value) {
            prefs.edit { putString(KEY_MORE_LAYOUT, value.name) }
        }

    fun snapshot(): SettingsSnapshot =
        SettingsSnapshot(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            hapticFeedback = hapticFeedback,
            blockScreenshots = blockScreenshots,
            navBarStyle = navBarStyle,
            moreLayout = moreLayout,
        )

    /** Applies a full preference snapshot synchronously (used by reset and its Undo, #269). */
    @SuppressLint("ApplySharedPref")
    fun apply(snapshot: SettingsSnapshot) {
        prefs.edit(commit = true) {
            putString(KEY_THEME, snapshot.themeMode.name)
            putBoolean(KEY_DYNAMIC_COLOR, snapshot.dynamicColor)
            putBoolean(KEY_HAPTIC_FEEDBACK, snapshot.hapticFeedback)
            putBoolean(KEY_BLOCK_SCREENSHOTS, snapshot.blockScreenshots)
            putString(KEY_NAV_BAR_STYLE, snapshot.navBarStyle.name)
            putString(KEY_MORE_LAYOUT, snapshot.moreLayout.name)
        }
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_HAPTIC_FEEDBACK = "haptic_feedback"
        const val KEY_BLOCK_SCREENSHOTS = "block_screenshots"
        const val KEY_NAV_BAR_STYLE = "nav_bar_style"
        const val KEY_MORE_LAYOUT = "more_layout"
    }
}
