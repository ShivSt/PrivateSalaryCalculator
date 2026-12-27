// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.screens

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.BuildConfig
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.CardShape
import app.shiv.salarycalc.ui.components.DropdownSelector
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.ResultRow
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.formatCompactInr
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.theme.LocalSalaryCalcColors
import app.shiv.salarycalc.ui.theme.ThemeMode
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/ShivSt/PrivateSalaryCalculator"

/** Destinations inside the Settings overlay (#243). Navigation is flat: Back from any sub-page returns to ROOT. */
enum class SettingsRoute(
    @StringRes val titleRes: Int,
) {
    ROOT(R.string.settings_title),
    APPEARANCE(R.string.about_appearance_title),
    TAX_REFERENCE(R.string.tax_reference_title),
    PRIVACY(R.string.about_privacy_title),
    WHAT_IT_DOES(R.string.about_features_title),
    DISCLAIMER(R.string.about_disclaimer_title),
    ABOUT(R.string.about_about_title),
}

@Composable
fun SettingsScreen(
    route: SettingsRoute,
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    hapticFeedback: Boolean = true,
    onHapticFeedbackChange: (Boolean) -> Unit = {},
    blockScreenshots: Boolean = false,
    onBlockScreenshotsChange: (Boolean) -> Unit = {},
    onOpenRoute: (SettingsRoute) -> Unit = {},
) {
    when (route) {
        SettingsRoute.ROOT ->
            SettingsHomeScreen(
                modifier = modifier,
                onOpenRoute = onOpenRoute,
            )

        SettingsRoute.APPEARANCE ->
            AppearanceSettingsScreen(
                modifier = modifier,
                themeMode = themeMode,
                onThemeChange = onThemeChange,
                dynamicColor = dynamicColor,
                onDynamicColorChange = onDynamicColorChange,
                hapticFeedback = hapticFeedback,
                onHapticFeedbackChange = onHapticFeedbackChange,
                blockScreenshots = blockScreenshots,
                onBlockScreenshotsChange = onBlockScreenshotsChange,
            )

        SettingsRoute.TAX_REFERENCE -> TaxReferenceScreen(modifier)
        SettingsRoute.PRIVACY -> PrivacyInfoScreen(modifier)
        SettingsRoute.WHAT_IT_DOES -> WhatItDoesScreen(modifier)
        SettingsRoute.DISCLAIMER -> DisclaimerScreen(modifier)
        SettingsRoute.ABOUT -> AboutScreen(modifier)
    }
}

@Composable
private fun SettingsHomeScreen(
    modifier: Modifier = Modifier,
    onOpenRoute: (SettingsRoute) -> Unit,
) {
    val rows =
        listOf(
            SettingsRoute.APPEARANCE to R.string.about_appearance_subtitle,
            SettingsRoute.TAX_REFERENCE to R.string.tax_reference_subtitle,
            SettingsRoute.PRIVACY to R.string.about_privacy_subtitle,
            SettingsRoute.WHAT_IT_DOES to R.string.about_features_subtitle,
            SettingsRoute.DISCLAIMER to R.string.about_disclaimer_subtitle,
            SettingsRoute.ABOUT to R.string.about_about_subtitle,
        )
    AdaptiveScreen(modifier = modifier) {
        for ((route, subtitleRes) in rows) {
            // Card(onClick) gives the standard Material ripple across the entire card,
            // with no extra flash or haptic feedback on row taps (#243).
            Card(
                onClick = { onOpenRoute(route) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("settings_row_${route.name}"),
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(route.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            stringResource(subtitleRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AppearanceSettingsScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    hapticFeedback: Boolean,
    onHapticFeedbackChange: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onBlockScreenshotsChange: (Boolean) -> Unit,
) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_appearance_title)) {
            Text(stringResource(R.string.about_theme), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = ThemeMode.entries,
                selected = themeMode,
                onSelected = onThemeChange,
                label = { it.displayLabel() },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                LabeledSwitch(
                    label = stringResource(R.string.about_dynamic_color),
                    description = stringResource(R.string.about_dynamic_color_desc),
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }
            LabeledSwitch(
                label = stringResource(R.string.about_haptic_feedback),
                description = stringResource(R.string.about_haptic_feedback_desc),
                checked = hapticFeedback,
                onCheckedChange = onHapticFeedbackChange,
                switchModifier = Modifier.testTag("haptic_feedback_switch"),
            )
            LabeledSwitch(
                label = stringResource(R.string.about_block_screenshots),
                description = stringResource(R.string.about_block_screenshots_desc),
                checked = blockScreenshots,
                onCheckedChange = onBlockScreenshotsChange,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PrivacyInfoScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_privacy_title)) {
            Text(
                stringResource(R.string.about_privacy_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            BulletPoint(stringResource(R.string.privacy_point_no_internet))
            BulletPoint(stringResource(R.string.privacy_point_no_ads))
            BulletPoint(stringResource(R.string.privacy_point_no_analytics))
            BulletPoint(stringResource(R.string.privacy_point_no_accounts))
            BulletPoint(stringResource(R.string.privacy_point_no_figures_saved))
            BulletPoint(stringResource(R.string.privacy_point_memory_only))
            BulletPoint(stringResource(R.string.privacy_point_copy_share))
            BulletPoint(stringResource(R.string.privacy_point_previews))
            BulletPoint(stringResource(R.string.privacy_point_no_backups))
            BulletPoint(stringResource(R.string.privacy_point_on_device))
            BulletPoint(stringResource(R.string.privacy_point_deps))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WhatItDoesScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_features_title)) {
            BulletPoint(stringResource(R.string.feature_point_ctc_breakdown))
            BulletPoint(stringResource(R.string.feature_point_annual_monthly))
            BulletPoint(stringResource(R.string.feature_point_take_home))
            BulletPoint(stringResource(R.string.feature_point_regime_compare))
            BulletPoint(stringResource(R.string.feature_point_financial_year))
            BulletPoint(stringResource(R.string.feature_point_deductions))
            BulletPoint(stringResource(R.string.feature_point_hra_80c_helpers))
            BulletPoint(stringResource(R.string.feature_point_offer_compare))
            BulletPoint(stringResource(R.string.feature_point_scope))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DisclaimerScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_disclaimer_title)) {
            Text(
                stringResource(R.string.about_disclaimer_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AboutScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_about_title)) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.about_tax_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.about_license),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            GitHubRepoLink()
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GitHubRepoLink() {
    val uriHandler = LocalUriHandler.current
    val hapticOpen =
        rememberHapticClick {
            // No browser handler on some devices - ignore the failure.
            try {
                uriHandler.openUri(GITHUB_REPO_URL)
            } catch (_: RuntimeException) {
                // Nothing to show; the link simply does not open.
            }
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = hapticOpen)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.about_github_repo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline,
        )
    }
}

@Composable
private fun TaxReferenceScreen(modifier: Modifier = Modifier) {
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
            Spacer(Modifier.height(12.dp))
            SegmentedSelector(
                options = listOf(Regime.NEW, Regime.OLD),
                selected = refRegime,
                onSelected = { refRegime = it },
                label = { it.displayLabel() },
            )

            Spacer(Modifier.height(14.dp))
            SubHeader(stringResource(R.string.tax_ref_sub_income_slabs))
            val slabs = if (refRegime == Regime.NEW) cfg.newRegime.slabs else oldSlabs(cfg)
            expandSlabs(slabs).forEach { (from, to, rate) ->
                ResultRow(rangeLabel(from, to), pct(rate))
            }

            HorizontalDivider(
                Modifier.padding(vertical = 10.dp),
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
                Spacer(Modifier.height(6.dp))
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

            Spacer(Modifier.height(6.dp))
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
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(
                stringResource(R.string.tax_ref_updated, cfg.taxDataUpdated, cfg.financeAct),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SubHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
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

/** Check-icon bullet row shared by the Privacy first and What it does sections. */
@Composable
private fun BulletPoint(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = LocalSalaryCalcColors.current.positive,
            modifier = Modifier.size(20.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
