// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.annotation.StringRes
import app.shiv.salarycalc.R

/** Destinations reachable from the More tab (#264). Back from any entry returns to ROOT. */
enum class MoreRoute(
    @StringRes val titleRes: Int,
) {
    ROOT(R.string.tab_more),
    HRA_CALCULATOR(R.string.hra_card_title),
    TRACKER_80C(R.string.tracker_title),
    TRACKER_80D(R.string.tracker_80d_title),
    TAX_REFERENCE(R.string.tax_reference_title),
    GLOSSARY(R.string.more_glossary_title),
    PRIVACY(R.string.about_privacy_title),
    ABOUT(R.string.about_about_title),
    SETTINGS(R.string.settings_title),
}
