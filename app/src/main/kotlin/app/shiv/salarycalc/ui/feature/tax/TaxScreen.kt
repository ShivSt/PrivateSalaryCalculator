// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.tax

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.buildTaxSummary
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.PeriodSelector
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SummaryActions
import app.shiv.salarycalc.ui.components.WithTooltip
import app.shiv.salarycalc.ui.components.fields.DeductionAmount
import app.shiv.salarycalc.ui.components.fields.DeductionsSection
import app.shiv.salarycalc.ui.components.fields.PfIn80CToggle
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.formatCompactInr
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.sections.tax.TaxInputsSection
import app.shiv.salarycalc.ui.sections.tax.TaxOtherRegimeLine
import app.shiv.salarycalc.ui.sections.tax.TaxRegimeDetailCard
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToInt

@Composable
fun TaxScreen(
    state: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val gross = state.income.toAmount()
    val npsBasic = CalculatorProjections.npsBasic(state)
    val maxEmployerNps = CalculatorProjections.taxEmployerNpsCap(state)
    val otherRegime = if (state.regime == Regime.NEW) Regime.OLD else Regime.NEW
    val max80C = CalculatorProjections.section80CInputCap(state)
    val max80D = InputLimits.section80DCap(state.ageBand, state.fy)
    val max80CCD1B = InputLimits.section80CCD1BCap(state.fy)
    val maxHomeLoan = InputLimits.homeLoanInterestCap(state.fy)
    val maxHraExemption = CalculatorProjections.hraExemptionInputCap(state)
    val employerNpsRatePercent = CalculatorProjections.employerNpsRatePercent(state)
    val fyCfg = TaxData.config(state.fy)
    var monthlyView by rememberSaveable { mutableStateOf(false) }
    val hapticReset = rememberHapticClick { state.resetTaxInputs() }
    val resetTooltip = stringResource(R.string.tooltip_reset_tax_inputs)

    val selectedRes = CalculatorProjections.taxResult(state)
    val otherRes =
        CalculatorProjections.taxResult(
            state,
            grossIncome = gross,
            regime = otherRegime,
        )
    val hasIncome = gross > 0
    val context = LocalContext.current
    val summary = remember(context, selectedRes) { buildTaxSummary(context, selectedRes) }

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            TaxInputsSection(state)
        },
        results = {
            AnimatedVisibility(visible = hasIncome) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxl)) {
                    PeriodSelector(
                        monthlyView = monthlyView,
                        onMonthlyViewChange = { monthlyView = it },
                    )
                    TaxRegimeDetailCard(selectedRes, monthlyView = monthlyView)
                    TaxOtherRegimeLine(
                        selected = selectedRes,
                        other = otherRes,
                        monthlyView = monthlyView,
                    )
                    SectionCard(title = stringResource(R.string.salary_share_estimate_title)) {
                        SummaryActions(summary = summary)
                    }
                    Text(
                        stringResource(
                            R.string.tax_footer_note,
                            state.fy.label,
                            state.fy.assessmentYear,
                            (fyCfg.cessRate * 100).roundToInt(),
                            fyCfg.surchargeBands.joinToString("/") {
                                formatCompactInr(it.incomeAbove)
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.Xs),
                    )
                }
            }

            if (!hasIncome) {
                Box(
                    Modifier.fillMaxWidth().padding(Spacing.Wide),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.tax_empty_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                    Text(stringResource(R.string.reset_tax_inputs))
                }
            }

            Spacer(Modifier.height(Spacing.BottomBreathingRoom))
        },
    )
}
