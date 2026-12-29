// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.annotation.StringRes
import app.shiv.salarycalc.R

/**
 * Settings destination inside the More tab (#264). Appearance is expanded inline here;
 * `AppearanceSettingsScreen` remains a standalone composable should Settings grow
 * into dedicated sub-pages again.
 */
enum class SettingsRoute(
    @StringRes val titleRes: Int,
) {
    ROOT(R.string.settings_title),
}
