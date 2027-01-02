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
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.AmountField
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.toAmount
import kotlin.math.roundToLong

/** Split 80D helper sub-page on the More tab (#228): self/family, parents, preventive check-up. */
@Composable
fun Section80DTrackerScreen(
    state: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val selfCap = InputLimits.section80DCap(state.ageBand, state.fy)
    val parentsCap = InputLimits.section80DParentsCap(state.parentsSenior, state.fy)
    val preventiveCap = InputLimits.SECTION_80D_PREVENTIVE_CAP
    val self = state.d80dSelf.toAmount()
    val parents = state.d80dParents.toAmount()
    val preventive = state.d80dPreventive.toAmount()
    val summary =
        remember(self, parents, state.parentsSenior, preventive, state.ageBand, state.fy) {
            CalculatorProjections.section80DSummary(state)
        }
    val hapticApply =
        rememberHapticClick {
            // Clear the legacy single bucket first (its setter clears the split), then
            // store the split amounts directly so both buckets and preventive fit their caps.
            val senior = state.parentsSenior
            state.d80d = ""
            state.parentsSenior = senior
            state.d80dSelf = self.roundToLong().toString()
            state.d80dParents = parents.roundToLong().toString()
            state.d80dPreventive = preventive.roundToLong().toString()
        }
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.tracker_80d_title)) {
            Text(
                stringResource(R.string.tracker_80d_intro, formatInr(preventiveCap)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_80d_self),
                state.d80dSelf,
                { state.d80dSelf = it },
                supporting = stringResource(R.string.supporting_80d_self, formatInr(selfCap)),
                maxValue = selfCap,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            LabeledSwitch(
                label = stringResource(R.string.label_80d_parents_senior),
                checked = state.parentsSenior,
                onCheckedChange = { state.parentsSenior = it },
            )
            AmountField(
                stringResource(R.string.label_80d_parents),
                state.d80dParents,
                { state.d80dParents = it },
                supporting = stringResource(R.string.supporting_80d_parents, formatInr(parentsCap)),
                maxValue = parentsCap,
            )
            Spacer(Modifier.height(Spacing.StandardGap))
            AmountField(
                stringResource(R.string.label_80d_preventive),
                state.d80dPreventive,
                { state.d80dPreventive = it },
                supporting = stringResource(R.string.supporting_80d_preventive, formatInr(preventiveCap)),
                maxValue = preventiveCap,
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            HorizontalDivider(
                Modifier.padding(vertical = Spacing.Md),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            ResultRow(
                stringResource(R.string.tracker_80d_self_applied),
                formatInr(summary.selfApplied),
            )
            ResultRow(
                stringResource(R.string.tracker_80d_parents_applied),
                formatInr(summary.parentsApplied),
            )
            ResultRow(
                stringResource(R.string.tracker_80d_preventive_applied),
                formatInr(summary.preventiveApplied),
            )
            HorizontalDivider(
                Modifier.padding(vertical = Spacing.Md),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            ResultRow(
                stringResource(R.string.tracker_80d_total_row),
                formatInr(summary.total),
                emphasize = true,
                valueColor = LocalSalaryCalcColors.current.positive,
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
            Spacer(Modifier.height(Spacing.StandardGap))
            Button(onClick = hapticApply, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.button_use_total_as_80d))
            }
            Spacer(Modifier.height(Spacing.SmallGap))
            Text(
                stringResource(R.string.tracker_80d_use_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
