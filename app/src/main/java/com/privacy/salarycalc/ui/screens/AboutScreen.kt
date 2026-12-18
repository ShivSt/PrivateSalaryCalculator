package com.privacy.salarycalc.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.privacy.salarycalc.BuildConfig
import com.privacy.salarycalc.R
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.FyConfig
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxBracket
import com.privacy.salarycalc.model.TaxData
import com.privacy.salarycalc.ui.components.AdaptiveScreen
import com.privacy.salarycalc.ui.components.DropdownSelector
import com.privacy.salarycalc.ui.components.ExpandableSectionCard
import com.privacy.salarycalc.ui.components.LabeledSwitch
import com.privacy.salarycalc.ui.components.ResultRow
import com.privacy.salarycalc.ui.components.SectionCard
import com.privacy.salarycalc.ui.components.SegmentedSelector
import com.privacy.salarycalc.ui.displayLabel
import com.privacy.salarycalc.ui.formatDecimal
import com.privacy.salarycalc.ui.formatInr
import com.privacy.salarycalc.ui.theme.LocalSalaryCalcColors
import com.privacy.salarycalc.ui.theme.ThemeMode

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    blockScreenshots: Boolean = false,
    onBlockScreenshotsChange: (Boolean) -> Unit = {}
) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_appearance_title)) {
            Text(stringResource(R.string.about_theme), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = ThemeMode.entries,
                selected = themeMode,
                onSelected = onThemeChange,
                label = { it.displayLabel() }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                LabeledSwitch(
                    label = stringResource(R.string.about_dynamic_color),
                    description = stringResource(R.string.about_dynamic_color_desc),
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange
                )
            }
            LabeledSwitch(
                label = stringResource(R.string.about_block_screenshots),
                description = stringResource(R.string.about_block_screenshots_desc),
                checked = blockScreenshots,
                onCheckedChange = onBlockScreenshotsChange
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.about_screenshot_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TaxReferenceCard()

        SectionCard(title = stringResource(R.string.about_privacy_title)) {
            Text(
                stringResource(R.string.about_privacy_intro),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(10.dp))
            PrivacyPoint(stringResource(R.string.privacy_point_no_internet))
            PrivacyPoint(stringResource(R.string.privacy_point_no_ads))
            PrivacyPoint(stringResource(R.string.privacy_point_no_analytics))
            PrivacyPoint(stringResource(R.string.privacy_point_no_accounts))
            PrivacyPoint(stringResource(R.string.privacy_point_no_figures_saved))
            PrivacyPoint(stringResource(R.string.privacy_point_memory_only))
            PrivacyPoint(stringResource(R.string.privacy_point_copy_share))
            PrivacyPoint(stringResource(R.string.privacy_point_previews))
            PrivacyPoint(stringResource(R.string.privacy_point_no_backups))
            PrivacyPoint(stringResource(R.string.privacy_point_on_device))
            PrivacyPoint(stringResource(R.string.privacy_point_deps))
        }

        SectionCard(title = stringResource(R.string.about_features_title)) {
            Text(
                stringResource(R.string.about_features_body),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        SectionCard(title = stringResource(R.string.about_disclaimer_title)) {
            Text(
                stringResource(R.string.about_disclaimer_body),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        SectionCard(title = stringResource(R.string.about_about_title)) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.about_tax_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TaxReferenceCard() {
    var refFy by rememberSaveable { mutableStateOf(FinancialYear.latest) }
    var refRegime by rememberSaveable { mutableStateOf(Regime.NEW) }
    val cfg = TaxData.config(refFy)

    ExpandableSectionCard(
        title = stringResource(R.string.tax_reference_title),
        subtitle = stringResource(R.string.tax_reference_subtitle),
        initiallyExpanded = false
    ) {
        DropdownSelector(
            label = stringResource(R.string.label_financial_year),
            options = FinancialYear.entries,
            selected = refFy,
            onSelected = { refFy = it },
            optionLabel = {
                stringResource(R.string.fy_option, it.label, it.assessmentYear)
            }
        )
        Spacer(Modifier.height(12.dp))
        SegmentedSelector(
            options = listOf(Regime.NEW, Regime.OLD),
            selected = refRegime,
            onSelected = { refRegime = it },
            label = { it.displayLabel() }
        )

        Spacer(Modifier.height(14.dp))
        SubHeader(stringResource(R.string.tax_ref_sub_income_slabs))
        val slabs = if (refRegime == Regime.NEW) cfg.newRegime.slabs else oldSlabs(cfg)
        expandSlabs(slabs).forEach { (from, to, rate) ->
            ResultRow(rangeLabel(from, to), pct(rate))
        }

        HorizontalDivider(
            Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        SubHeader(stringResource(R.string.tax_ref_sub_deductions))
        if (refRegime == Regime.NEW) {
            ResultRow(
                stringResource(R.string.tax_ref_standard_deduction),
                formatInr(cfg.newRegime.standardDeduction)
            )
            ResultRow(
                stringResource(R.string.tax_ref_rebate_limit),
                formatInr(cfg.newRegime.rebateTaxableLimit)
            )
            ResultRow(
                stringResource(R.string.tax_ref_employer_nps_cap),
                stringResource(
                    R.string.tax_ref_employer_nps_cap_value,
                    pct(cfg.newRegime.npsEmployerCapRate)
                )
            )
        } else {
            val or = cfg.oldRegime
            ResultRow(
                stringResource(R.string.tax_ref_standard_deduction),
                formatInr(or.standardDeduction)
            )
            ResultRow(
                stringResource(R.string.tax_ref_rebate_limit),
                formatInr(or.rebateTaxableLimit)
            )
            ResultRow(
                stringResource(R.string.tax_ref_80c_max),
                formatInr(or.cap80C)
            )
            ResultRow(
                stringResource(R.string.tax_ref_80d_max),
                stringResource(
                    R.string.tax_ref_80d_max_value,
                    formatInr(or.cap80D),
                    formatInr(or.cap80DSenior)
                )
            )
            ResultRow(
                stringResource(R.string.tax_ref_nps_1b_max),
                formatInr(or.cap80CCD1B)
            )
            ResultRow(
                stringResource(R.string.tax_ref_home_loan_max),
                formatInr(or.capHomeLoanInterest)
            )
            ResultRow(
                stringResource(R.string.tax_ref_employer_nps_cap),
                stringResource(
                    R.string.tax_ref_employer_nps_cap_value,
                    pct(or.npsEmployerCapRate)
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(
                    R.string.tax_ref_basic_exemption,
                    formatInr(or.exemptionBelow60),
                    formatInr(or.exemptionSenior),
                    formatInr(or.exemptionSuperSenior)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ResultRow(stringResource(R.string.tax_ref_cess), pct(cfg.cessRate))

        Spacer(Modifier.height(6.dp))
        val surchargeTopRate = stringResource(
            if (refRegime == Regime.NEW) R.string.tax_ref_surcharge_new_cap
            else R.string.tax_ref_surcharge_old
        )
        Text(
            stringResource(R.string.tax_ref_surcharge, surchargeTopRate),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            stringResource(R.string.tax_ref_updated, cfg.taxDataUpdated, cfg.financeAct),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SubHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

/** Old-regime slabs for the below-60 exemption (for reference display). */
private fun oldSlabs(cfg: FyConfig): List<TaxBracket> {
    val ex = cfg.oldRegime.exemptionBelow60
    val list = ArrayList<TaxBracket>()
    list.add(TaxBracket(ex, 0.0))
    cfg.oldRegime.upperBrackets.forEach { if (it.upTo == null || it.upTo > ex) list.add(it) }
    return list
}

/** Turns cumulative (upTo, rate) brackets into (from, to, rate) triples. */
private fun expandSlabs(brackets: List<TaxBracket>): List<Triple<Double, Double?, Double>> {
    val out = ArrayList<Triple<Double, Double?, Double>>()
    var from = 0.0
    for (b in brackets) {
        out.add(Triple(from, b.upTo, b.rate))
        from = b.upTo ?: from
    }
    return out
}

@Composable
private fun rangeLabel(from: Double, to: Double?): String = when {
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

@Composable
private fun PrivacyPoint(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = LocalSalaryCalcColors.current.positive,
            modifier = Modifier.size(20.dp).padding(top = 1.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
