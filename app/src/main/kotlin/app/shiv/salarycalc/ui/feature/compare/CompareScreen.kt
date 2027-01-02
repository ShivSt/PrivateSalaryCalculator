// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.compare

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.OfferComparer
import app.shiv.salarycalc.ui.buildCompareSummary
import app.shiv.salarycalc.ui.components.AdaptiveTwoPane
import app.shiv.salarycalc.ui.components.PeriodSelector
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SummaryActions
import app.shiv.salarycalc.ui.components.WithTooltip
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.sections.compare.CompareAssumptionsSection
import app.shiv.salarycalc.ui.sections.compare.CompareResultsSection
import app.shiv.salarycalc.ui.sections.compare.OfferEditorSection
import app.shiv.salarycalc.ui.state.CalculatorProjections
import app.shiv.salarycalc.ui.state.CalculatorState
import app.shiv.salarycalc.ui.state.OfferProfileState
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/**
 * Side-by-side job-offer comparison (issue #23). Two in-memory profiles (CTC, basic %,
 * regime, metro, deductions) are evaluated with the same salary/tax engine and the same
 * shared assumptions as the main calculator (#103, #105). Nothing is written to disk.
 */
@Composable
fun CompareScreen(
    calculatorState: CalculatorState,
    modifier: Modifier = Modifier,
) {
    val assumptions = CalculatorProjections.salaryAssumptions(calculatorState)
    val offerA = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val offerB = rememberSaveable(saver = OfferProfileState.saver()) { OfferProfileState() }
    val profileA = offerA.toOfferProfile(assumptions)
    val profileB = offerB.toOfferProfile(assumptions)
    var monthlyView by rememberSaveable { mutableStateOf(false) }
    val hasBothOffers = profileA.annualCtc > 0 && profileB.annualCtc > 0
    val comparison =
        remember(profileA, profileB, assumptions) {
            OfferComparer.compare(profileA, profileB, assumptions)
        }
    val context = LocalContext.current
    val summary = remember(context, comparison) { buildCompareSummary(context, comparison) }
    val hapticReset =
        rememberHapticClick {
            offerA.reset()
            offerB.reset()
        }
    val hapticSwap =
        rememberHapticClick {
            offerA.swapWith(offerB)
        }
    val swapTooltip = stringResource(R.string.tooltip_swap_offers)
    val resetTooltip = stringResource(R.string.tooltip_reset_offers)

    AdaptiveTwoPane(
        modifier = modifier,
        inputs = {
            CompareAssumptionsSection(assumptions)
            OfferEditorSection(
                title = stringResource(R.string.compare_offer_a),
                state = offerA,
                assumptions = assumptions,
            )
            OfferEditorSection(
                title = stringResource(R.string.compare_offer_b),
                state = offerB,
                assumptions = assumptions,
            )
        },
        results = {
            if (hasBothOffers) {
                PeriodSelector(
                    monthlyView = monthlyView,
                    onMonthlyViewChange = { monthlyView = it },
                )
                CompareResultsSection(comparison, monthlyView = monthlyView)
                SectionCard(title = stringResource(R.string.compare_share_summary_title)) {
                    SummaryActions(summary = summary)
                }
            } else {
                SectionCard(title = stringResource(R.string.compare_side_by_side_title)) {
                    Text(
                        stringResource(R.string.compare_empty_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            WithTooltip(tooltip = swapTooltip, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = hapticSwap,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(UiDimensions.SmallIconSize),
                    )
                    Spacer(Modifier.width(Spacing.StandardGap))
                    Text(stringResource(R.string.compare_swap_button))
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
                    Text(stringResource(R.string.compare_reset_button))
                }
            }
            Text(
                stringResource(R.string.compare_memory_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.Xs, vertical = Spacing.Sm),
            )
            Spacer(Modifier.height(Spacing.BottomBreathingRoom))
        },
    )
}
