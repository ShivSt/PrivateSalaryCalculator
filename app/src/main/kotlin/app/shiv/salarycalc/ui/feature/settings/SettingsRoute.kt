// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.annotation.StringRes
import app.shiv.salarycalc.R

/** Destinations inside the Settings overlay (#243). Back from any sub-page returns to ROOT. */
enum class SettingsRoute(
    @StringRes val titleRes: Int,
) {
    ROOT(R.string.settings_title),
    APPEARANCE(R.string.about_appearance_title),
    TAX_REFERENCE(R.string.tax_reference_title),
    PRIVACY(R.string.about_privacy_title),
    ABOUT(R.string.about_about_title),
}
