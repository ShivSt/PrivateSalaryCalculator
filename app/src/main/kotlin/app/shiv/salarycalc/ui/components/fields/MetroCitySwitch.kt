// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components.fields

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.LabeledSwitch
import kotlin.math.roundToInt

/**
 * Metro/non-metro switch with the HRA percentages from the active financial year.
 * Shared by Salary, Offer A, Offer B and the HRA helper (#132).
 */
@Composable
fun MetroCitySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    financialYear: FinancialYear,
    modifier: Modifier = Modifier,
) {
    val salary = TaxData.config(financialYear).salary
    LabeledSwitch(
        label = stringResource(R.string.label_metro_city),
        description =
            stringResource(
                R.string.desc_metro_hra,
                (salary.hraMetroPercent * 100).roundToInt(),
                (salary.hraNonMetroPercent * 100).roundToInt(),
            ),
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
    )
}
