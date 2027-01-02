// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.helpers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.Section80CTracker
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToLong

/** Itemised 80C tracker sub-page on the More tab (moved out of TaxScreen, #264). */
@Composable
fun Section80CTrackerScreen(
    state: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val employeePf = CalculatorProjections.employeePf(state)
    val cap80C = InputLimits.section80CCap(state.fy)
    val ppf = state.c80Ppf.toAmount()
    val elss = state.c80Elss.toAmount()
    val life = state.c80Life.toAmount()
    val tuition = state.c80Tuition.toAmount()
    val homePrincipal = state.c80HomePrincipal.toAmount()
    val other = state.c80Other.toAmount()
    val summary =
        remember(
            employeePf,
            state.pfIn80c,
            ppf,
            elss,
            life,
            tuition,
            homePrincipal,
            other,
            cap80C,
        ) {
            Section80CTracker.summarize(
                employeePf = employeePf,
                includeEmployeePf = state.pfIn80c,
                ppf = ppf,
                elss = elss,
                lifeInsurance = life,
                tuitionFees = tuition,
                homeLoanPrincipal = homePrincipal,
                other = other,
                cap = cap80C,
            )
        }
    val capPercent = if (summary.cap > 0) summary.eligible / summary.cap * 100.0 else 0.0
    val hapticUseTotal =
        rememberHapticClick {
            val value = if (state.pfIn80c) summary.nonEmployeePfTotal else summary.total
            val capped = minOf(value, CalculatorProjections.section80CInputCap(state))
            state.d80c = capped.roundToLong().toString()
        }
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.tracker_title)) {
            Text(
                stringResource(R.string.tracker_intro, formatInr(summary.cap)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            ResultRow(
                stringResource(R.string.tracker_employee_pf_row),
                if (state.pfIn80c) {
                    formatInr(employeePf)
                } else {
                    stringResource(
                        R.string.tracker_employee_pf_excluded,
                        formatInr(employeePf),
                    )
                },
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_ppf_annual),
                state.c80Ppf,
                { state.c80Ppf = it },
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_elss_annual),
                state.c80Elss,
                { state.c80Elss = it },
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_life_insurance_annual),
                state.c80Life,
                { state.c80Life = it },
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_tuition_fees_annual),
                state.c80Tuition,
                { state.c80Tuition = it },
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_home_loan_principal_annual),
                state.c80HomePrincipal,
                { state.c80HomePrincipal = it },
                supporting = stringResource(R.string.supporting_home_loan_principal),
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_other_80c),
                state.c80Other,
                { state.c80Other = it },
                maxValue = cap80C,
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            HorizontalDivider(
                Modifier.padding(vertical = Spacing.Md),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            ResultRow(
                stringResource(R.string.tracker_total_row),
                formatInr(summary.total),
                emphasize = true,
            )
            ResultRow(
                stringResource(
                    if (summary.withinCap) {
                        R.string.tracker_remaining_room
                    } else {
                        R.string.tracker_over_cap
                    },
                ),
                formatInr(if (summary.withinCap) summary.remaining else summary.overCap),
                valueColor =
                    if (summary.withinCap) {
                        LocalSalaryCalcColors.current.positive
                    } else {
                        MaterialTheme.colorScheme.error
                    },
            )
            ResultRow(
                stringResource(R.string.tracker_eligible_capped),
                formatInr(summary.eligible),
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            Text(
                stringResource(
                    R.string.tracker_percent_used,
                    formatDecimal(capPercent, 0),
                    formatInr(summary.cap),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            Button(
                onClick = hapticUseTotal,
                modifier = Modifier.fillMaxWidth(),
                enabled = summary.total > 0,
            ) {
                Text(stringResource(R.string.button_use_total_as_80c))
            }
            Spacer(Modifier.height(Spacing.SmallGap))
            Text(
                if (state.pfIn80c) {
                    stringResource(R.string.tracker_use_total_note_pf)
                } else {
                    stringResource(R.string.tracker_use_total_note_plain, formatInr(cap80C))
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
