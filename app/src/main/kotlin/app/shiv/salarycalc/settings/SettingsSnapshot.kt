// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.settings

import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Immutable snapshot of all non-sensitive preferences, used by reset + timed Undo (#269). */
data class SettingsSnapshot(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val hapticFeedback: Boolean = true,
    val blockScreenshots: Boolean = false,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING,
    val moreLayout: MoreLayout = MoreLayout.LIST,
)
