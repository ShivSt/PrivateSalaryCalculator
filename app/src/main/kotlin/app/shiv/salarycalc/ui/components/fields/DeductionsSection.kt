// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components.fields

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.ExpandableSectionCard
import app.shiv.salarycalc.ui.components.LabeledSwitch

/** One amount row rendered by [DeductionsSection]. */
data class DeductionAmount(
    val label: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val maxValue: Double,
    val supporting: String? = null,
)

/** The optional employee-PF-in-80C switch shown between 80C and 80D. */
data class PfIn80CToggle(
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val supporting: String,
)

/**
 * Deductions card shared by Salary, Income Tax, Offer A and Offer B (#132). Each caller
 * supplies its own wording, caps and regime gating; the field order and layout are
 * identical everywhere.
 */
@Composable
fun DeductionsSection(
    employerNps: DeductionAmount,
    section80C: DeductionAmount,
    section80D: DeductionAmount,
    nps80CCD1B: DeductionAmount,
    homeLoanInterest: DeductionAmount,
    hraExemption: DeductionAmount,
    otherDeductions: DeductionAmount,
    regime: Regime,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    pfIn80C: PfIn80CToggle? = null,
    newRegimeNote: String? = null,
    salaried: Boolean = true,
) {
    ExpandableSectionCard(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        initiallyExpanded = initiallyExpanded,
    ) {
        // Employer NPS, the employee-PF-in-80C toggle and HRA exemption are employee-only.
        AnimatedVisibility(visible = salaried) {
            DeductionAmountField(employerNps)
        }
        AnimatedVisibility(visible = regime == Regime.OLD) {
            Column {
                Spacer(Modifier.height(10.dp))
                DeductionAmountField(section80C)
                if (salaried && pfIn80C != null) {
                    Spacer(Modifier.height(4.dp))
                    LabeledSwitch(
                        label = stringResource(R.string.label_pf_in_80c),
                        description = pfIn80C.supporting,
                        checked = pfIn80C.checked,
                        onCheckedChange = pfIn80C.onCheckedChange,
                    )
                }
                Spacer(Modifier.height(8.dp))
                DeductionAmountField(section80D)
                Spacer(Modifier.height(8.dp))
                DeductionAmountField(nps80CCD1B)
                Spacer(Modifier.height(8.dp))
                DeductionAmountField(homeLoanInterest)
                Spacer(Modifier.height(8.dp))
                AnimatedVisibility(visible = salaried) {
                    DeductionAmountField(hraExemption)
                }
                Spacer(Modifier.height(8.dp))
                DeductionAmountField(otherDeductions)
            }
        }
        if (newRegimeNote != null) {
            AnimatedVisibility(visible = regime == Regime.NEW) {
                Text(
                    newRegimeNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DeductionAmountField(field: DeductionAmount) {
    AmountField(
        label = field.label,
        value = field.value,
        onValueChange = field.onValueChange,
        supporting = field.supporting,
        maxValue = field.maxValue,
    )
}
