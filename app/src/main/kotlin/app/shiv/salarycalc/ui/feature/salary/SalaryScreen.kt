// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.salary

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.WithTooltip
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.sections.salary.SalaryInputSections
import app.shiv.salarycalc.ui.sections.salary.SalaryResultsSection
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

@Composable
fun SalaryScreen(
    state: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val hapticReset = rememberHapticClick { state.resetSalaryInputs() }
    val resetTooltip = stringResource(R.string.tooltip_reset_salary_inputs)

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = { SalaryInputSections(state) },
        results = {
            SalaryResultsSection(state)
            WithTooltip(tooltip = resetTooltip, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = hapticReset,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(UiDimensions.SmallIconSize),
                    )
                    Spacer(Modifier.width(Spacing.StandardGap))
                    Text(stringResource(R.string.reset_salary_inputs))
                }
            }
            Spacer(Modifier.height(Spacing.BottomBreathingRoom))
        },
    )
}
