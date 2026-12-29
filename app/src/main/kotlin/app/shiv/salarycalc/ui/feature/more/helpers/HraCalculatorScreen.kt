// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.helpers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.HraCalculator
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.fields.MetroCitySwitch
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** HRA exemption calculator sub-page on the More tab (moved out of TaxScreen, #264). */
@Composable
fun HraCalculatorScreen(
    state: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val salaryBasic = CalculatorProjections.salaryBasic(state)
    val salaryHra = CalculatorProjections.salaryHra(state)
    val rentPaid = state.hraRent.toAmount()
    val basicSalary = state.hraBasic.toAmount()
    val hraReceived = state.hraReceived.toAmount()
    val salaryCfg = TaxData.config(state.fy).salary
    val breakdown =
        remember(rentPaid, basicSalary, hraReceived, state.hraMetro, state.fy) {
            HraCalculator.breakdown(
                rentPaid = rentPaid,
                basicSalary = basicSalary,
                hraReceived = hraReceived,
                metro = state.hraMetro,
                financialYear = state.fy,
            )
        }
    val hasInputs = rentPaid > 0 && basicSalary > 0
    val hapticFill =
        rememberHapticClick {
            state.hraBasic = salaryBasic.roundToLong().toString()
            state.hraReceived = salaryHra.roundToLong().toString()
            state.hraMetro = state.metro
        }
    val hapticUseExemption =
        rememberHapticClick {
            val cap = CalculatorProjections.hraExemptionInputCap(state)
            val applied = minOf(breakdown.exemption, cap)
            state.dHra = applied.roundToLong().toString()
        }
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.hra_card_title)) {
            Text(
                stringResource(
                    R.string.hra_card_intro,
                    (salaryCfg.hraMetroPercent * 100).roundToInt(),
                    (salaryCfg.hraNonMetroPercent * 100).roundToInt(),
                    (salaryCfg.hraRentBasicPercent * 100).roundToInt(),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            AmountField(
                label = stringResource(R.string.label_rent_paid),
                value = state.hraRent,
                onValueChange = { state.hraRent = it },
                maxValue = InputLimits.MAX_ANNUAL_AMOUNT,
            )
            Spacer(Modifier.height(8.dp))
            AmountField(
                label = stringResource(R.string.label_basic_salary_annual),
                value = state.hraBasic,
                onValueChange = { state.hraBasic = it },
                supporting = stringResource(R.string.supporting_basic_da),
                maxValue = InputLimits.MAX_ANNUAL_AMOUNT,
            )
            Spacer(Modifier.height(8.dp))
            AmountField(
                label = stringResource(R.string.label_hra_received_annual),
                value = state.hraReceived,
                onValueChange = { state.hraReceived = it },
                supporting = stringResource(R.string.supporting_hra_component),
                maxValue = InputLimits.MAX_ANNUAL_AMOUNT,
            )
            if (salaryBasic > 0) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = hapticFill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.button_fill_hra_from_salary))
                }
            }
            Spacer(Modifier.height(4.dp))
            MetroCitySwitch(
                checked = state.hraMetro,
                onCheckedChange = { state.hraMetro = it },
                financialYear = state.fy,
            )
            if (hasInputs) {
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.hra_result_actual),
                    formatInr(breakdown.actualHraReceived),
                )
                ResultRow(
                    stringResource(
                        if (state.hraMetro) {
                            R.string.hra_result_50_metro
                        } else {
                            R.string.hra_result_40_nonmetro
                        },
                        (
                            (
                                if (state.hraMetro) {
                                    salaryCfg.hraMetroPercent
                                } else {
                                    salaryCfg.hraNonMetroPercent
                                }
                            ) * 100
                        ).roundToInt(),
                    ),
                    formatInr(breakdown.percentOfBasic),
                )
                ResultRow(
                    stringResource(
                        R.string.hra_result_rent_minus_10,
                        (salaryCfg.hraRentBasicPercent * 100).roundToInt(),
                    ),
                    formatInr(breakdown.rentMinusTenPercentOfBasic),
                )
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
                ResultRow(
                    stringResource(R.string.hra_result_exempt_lowest),
                    formatInr(breakdown.exemption),
                    emphasize = true,
                    valueColor = LocalSalaryCalcColors.current.positive,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = hapticUseExemption,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = breakdown.exemption > 0,
                ) {
                    Text(
                        stringResource(
                            R.string.button_use_hra_as_exemption,
                            formatInr(breakdown.exemption),
                        ),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.hra_update_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
