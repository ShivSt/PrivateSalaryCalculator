// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components.fields

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.AppDefaults

/** Basic-salary percentage slider shared by Salary, Offer A and Offer B (#132). */
@Composable
fun BasicPercentSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            stringResource(R.string.salary_basic_percent, value.toInt()),
            style = MaterialTheme.typography.bodyLarge,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = AppDefaults.BASIC_PERCENT_MIN..AppDefaults.BASIC_PERCENT_MAX,
            steps = AppDefaults.BASIC_PERCENT_STEPS,
        )
    }
}
