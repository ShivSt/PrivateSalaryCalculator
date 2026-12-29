// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

@StringRes
fun Regime.labelRes(): Int =
    when (this) {
        Regime.NEW -> R.string.regime_new
        Regime.OLD -> R.string.regime_old
    }

@Composable
fun Regime.displayLabel(): String = stringResource(labelRes())

@StringRes
fun AgeBand.labelRes(): Int =
    when (this) {
        AgeBand.BELOW_60 -> R.string.age_below_60
        AgeBand.SENIOR_60_80 -> R.string.age_60_80
        AgeBand.SUPER_SENIOR_80_PLUS -> R.string.age_80_plus
    }

@Composable
fun AgeBand.displayLabel(): String = stringResource(labelRes())

@StringRes
fun EmployerType.labelRes(): Int =
    when (this) {
        EmployerType.PRIVATE -> R.string.employer_type_private
        EmployerType.GOVERNMENT -> R.string.employer_type_government
    }

@Composable
fun EmployerType.displayLabel(): String = stringResource(labelRes())

@StringRes
fun ThemeMode.labelRes(): Int =
    when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

@Composable
fun ThemeMode.displayLabel(): String = stringResource(labelRes())

@StringRes
fun NavBarStyle.labelRes(): Int =
    when (this) {
        NavBarStyle.FLOATING -> R.string.nav_bar_style_floating
        NavBarStyle.CLASSIC -> R.string.nav_bar_style_classic
    }

@Composable
fun NavBarStyle.displayLabel(): String = stringResource(labelRes())

@StringRes
fun MoreLayout.labelRes(): Int =
    when (this) {
        MoreLayout.LIST -> R.string.more_layout_list
        MoreLayout.CARDS -> R.string.more_layout_cards
    }

@Composable
fun MoreLayout.displayLabel(): String = stringResource(labelRes())
