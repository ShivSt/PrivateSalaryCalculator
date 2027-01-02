// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/** Generic single-choice chip row (used for the age band). */
@Composable
fun <T> ChipChooser(
    options: List<T>,
    selected: T?,
    onSelected: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.StandardGap),
    ) {
        options.forEach { option ->
            val hapticSelect = rememberHapticClick { onSelected(option) }
            FilterChip(
                selected = option == selected,
                onClick = hapticSelect,
                label = { Text(label(option)) },
                colors =
                    FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = option == selected,
                    ),
                modifier = Modifier.padding(vertical = Spacing.Xxs),
            )
        }
    }
}

/** Radio-style segmented selector — ideal for a small, mutually-exclusive choice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SegmentedSelector(
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            val hapticSelect = rememberHapticClick { onSelected(option) }
            SegmentedButton(
                selected = option == selected,
                onClick = hapticSelect,
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors =
                    SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        activeBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                label = { Text(label(option)) },
            )
        }
    }
}

/** Shared Annual/Monthly breakdown switch for Salary, Tax and Compare results (#229). */
@Composable
fun PeriodSelector(
    monthlyView: Boolean,
    onMonthlyViewChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedSelector(
        modifier = modifier,
        options = listOf(false, true),
        selected = monthlyView,
        onSelected = onMonthlyViewChange,
        label = {
            stringResource(
                if (it) {
                    R.string.salary_breakdown_monthly
                } else {
                    R.string.salary_breakdown_annual
                },
            )
        },
    )
}

/** Exposed dropdown selector — scales well as more options (e.g. financial years) are added. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownSelector(
    label: String,
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val hapticExpandedChange = rememberHapticChange { value: Boolean -> expanded = value }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = hapticExpandedChange,
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = optionLabel(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = TileShape,
            modifier =
                Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                val hapticSelect =
                    rememberHapticClick {
                        onSelected(option)
                        expanded = false
                    }
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = hapticSelect,
                )
            }
        }
    }
}

/**
 * Compact single-line dropdown for the top bar (#104): a chip with an optional leading
 * icon and the standard animated Material menu.
 */
@Composable
fun <T> CompactDropdownSelector(
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    selectedLabel: @Composable (T) -> String,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val hapticExpandedChange = rememberHapticChange { value: Boolean -> expanded = value }
    Box(modifier = modifier) {
        AssistChip(
            onClick = { hapticExpandedChange(true) },
            label = { Text(selectedLabel(selected)) },
            leadingIcon =
                if (leadingIcon != null) {
                    {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(UiDimensions.SmallIconSize),
                        )
                    }
                } else {
                    null
                },
            modifier =
                Modifier.semantics {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                val hapticSelect =
                    rememberHapticClick {
                        onSelected(option)
                        expanded = false
                    }
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = hapticSelect,
                    trailingIcon =
                        if (option == selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        },
                )
            }
        }
    }
}
