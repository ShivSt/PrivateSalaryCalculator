// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.info

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.DropdownSelector
import app.shiv.salarycalc.ui.components.ExpandableSectionCard
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatCompactInr
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.Spacing
import kotlin.math.roundToInt

@Composable
internal fun TaxReferenceSettingsScreen(modifier: Modifier = Modifier) {
    var refFy by rememberSaveable { mutableStateOf(FinancialYear.latest) }
    var refRegime by rememberSaveable { mutableStateOf(Regime.NEW) }
    val cfg = TaxData.config(refFy)

    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.tax_reference_title)) {
            DropdownSelector(
                label = stringResource(R.string.label_reference_financial_year),
                options = FinancialYear.entries,
                selected = refFy,
                onSelected = { refFy = it },
                optionLabel = {
                    stringResource(R.string.fy_option, it.label, it.assessmentYear)
                },
            )
            Spacer(Modifier.height(Spacing.ContentGap))
            SegmentedSelector(
                options = listOf(Regime.NEW, Regime.OLD),
                selected = refRegime,
                onSelected = { refRegime = it },
                label = { it.displayLabel() },
            )

            Spacer(Modifier.height(Spacing.Xxl))
            SubHeader(stringResource(R.string.tax_ref_sub_income_slabs))
            val slabs = if (refRegime == Regime.NEW) cfg.newRegime.slabs else oldSlabs(cfg)
            expandSlabs(slabs).forEach { (from, to, rate) ->
                ResultRow(rangeLabel(from, to), pct(rate))
            }

            HorizontalDivider(
                Modifier.padding(vertical = Spacing.DividerVertical),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            SubHeader(stringResource(R.string.tax_ref_sub_deductions))
            if (refRegime == Regime.NEW) {
                ResultRow(
                    stringResource(R.string.tax_ref_standard_deduction),
                    formatInr(cfg.newRegime.standardDeduction),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_rebate_limit),
                    formatInr(cfg.newRegime.rebateTaxableLimit),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_employer_nps_cap),
                    stringResource(
                        R.string.tax_ref_employer_nps_cap_value,
                        pct(cfg.newRegime.npsEmployerCapRate),
                    ),
                )
            } else {
                val or = cfg.oldRegime
                ResultRow(
                    stringResource(R.string.tax_ref_standard_deduction),
                    formatInr(or.standardDeduction),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_rebate_limit),
                    formatInr(or.rebateTaxableLimit),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_80c_max),
                    formatInr(or.cap80C),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_80d_max),
                    stringResource(
                        R.string.tax_ref_80d_max_value,
                        formatInr(or.cap80D),
                        formatInr(or.cap80DSenior),
                    ),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_nps_1b_max),
                    formatInr(or.cap80CCD1B),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_home_loan_max),
                    formatInr(or.capHomeLoanInterest),
                )
                ResultRow(
                    stringResource(R.string.tax_ref_employer_nps_cap),
                    stringResource(
                        R.string.tax_ref_employer_nps_cap_value,
                        pct(or.npsEmployerCapRate),
                    ),
                )
                Text(
                    stringResource(R.string.tax_ref_employer_nps_cap_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.Sm))
                Text(
                    stringResource(
                        R.string.tax_ref_basic_exemption,
                        formatInr(or.exemptionBelow60),
                        formatInr(or.exemptionSenior),
                        formatInr(or.exemptionSuperSenior),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ResultRow(stringResource(R.string.tax_ref_cess), pct(cfg.cessRate))

            Spacer(Modifier.height(Spacing.Sm))
            val surchargeBands = cfg.surchargeBands
            val surchargeText =
                surchargeBands
                    .mapIndexed { index, band ->
                        val rate =
                            if (index == surchargeBands.lastIndex && refRegime == Regime.NEW) {
                                stringResource(
                                    R.string.tax_ref_surcharge_capped,
                                    (cfg.newRegimeSurchargeCap * 100).roundToInt(),
                                )
                            } else {
                                stringResource(R.string.tax_ref_rate, (band.rate * 100).roundToInt())
                            }
                        stringResource(
                            R.string.tax_ref_surcharge_band,
                            rate,
                            formatCompactInr(band.incomeAbove),
                        )
                    }.joinToString(", ")
            Text(
                stringResource(R.string.tax_ref_surcharge, surchargeText),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = Spacing.DividerVertical),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(
                stringResource(R.string.tax_ref_updated, cfg.taxDataUpdated, cfg.financeAct),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val fyIndex = FinancialYear.entries.indexOf(refFy)
        if (fyIndex > 0) {
            val previousFy = FinancialYear.entries[fyIndex - 1]
            Spacer(Modifier.height(Spacing.Xxl))
            SubHeader(stringResource(R.string.tax_ref_diff_title))
            SectionCard(
                modifier = Modifier.testTag("tax_ref_diff"),
            ) {
                Text(
                    stringResource(R.string.tax_ref_diff_header, previousFy.label, refFy.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.Md).testTag("tax_ref_diff_header"),
                )
                val changes = taxReferenceChanges(refFy, refRegime)
                if (changes.isEmpty()) {
                    Text(
                        stringResource(R.string.tax_ref_diff_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("tax_ref_diff_none"),
                    )
                } else {
                    changes.forEachIndexed { index, change ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = Spacing.Md),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                        Text(
                            stringResource(change.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "${change.before} → ${change.after}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.Xxl))
        val salaryCfg = TaxData.config(FinancialYear.latest).salary
        ExpandableSectionCard(
            modifier =
                Modifier
                    .testTag("tax_ref_assumptions")
                    .semantics { heading() },
            title = stringResource(R.string.assumptions_title),
            initiallyExpanded = false,
        ) {
            Column {
                Text(
                    stringResource(
                        R.string.assumptions_gratuity,
                        formatDecimal(salaryCfg.gratuityRate * 100, 2),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.StandardGap))
                Text(
                    stringResource(
                        R.string.assumptions_pro_tax,
                        formatInr(salaryCfg.professionalTaxDefault),
                        formatInr(salaryCfg.professionalTaxMax),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.StandardGap))
                Text(
                    stringResource(
                        R.string.assumptions_pf,
                        formatDecimal(salaryCfg.pfRate * 100, 0),
                        formatInr(salaryCfg.pfWageCeiling),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.StandardGap))
                Text(
                    stringResource(R.string.assumptions_da),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.StandardGap))
                Text(
                    stringResource(R.string.assumptions_scope),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(Spacing.BottomBreathingRoom))
    }
}

@Composable
private fun SubHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = Spacing.Xs).semantics { heading() },
    )
}

/** Old-regime slabs for the below-60 exemption (for reference display). */
internal fun oldSlabs(cfg: FyConfig): List<TaxBracket> {
    val ex = cfg.oldRegime.exemptionBelow60
    val list = ArrayList<TaxBracket>()
    list.add(TaxBracket(ex, 0.0))
    cfg.oldRegime.upperBrackets.forEach { if (it.upTo == null || it.upTo > ex) list.add(it) }
    return list
}

/** Turns cumulative (upTo, rate) brackets into (from, to, rate) triples. */
internal fun expandSlabs(brackets: List<TaxBracket>): List<Triple<Double, Double?, Double>> {
    val out = ArrayList<Triple<Double, Double?, Double>>()
    var from = 0.0
    for (b in brackets) {
        out.add(Triple(from, b.upTo, b.rate))
        from = b.upTo ?: from
    }
    return out
}

@Composable
private fun rangeLabel(
    from: Double,
    to: Double?,
): String =
    when {
        to == null -> stringResource(R.string.tax_ref_range_above, formatInr(from))
        from == 0.0 -> stringResource(R.string.tax_ref_range_upto, formatInr(to))
        else -> stringResource(R.string.tax_ref_range_between, formatInr(from), formatInr(to))
    }

@Composable
private fun pct(rate: Double): String {
    val v = rate * 100.0
    val formatted = if (v % 1.0 == 0.0) v.toInt().toString() else formatDecimal(v)
    return stringResource(R.string.tax_ref_percent, formatted)
}
