package com.privacy.salarycalc.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        SectionCard(title = "Appearance") {
            Text("Theme", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = ThemeMode.entries,
                selected = themeMode,
                onSelected = onThemeChange,
                label = { it.label }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                LabeledSwitch(
                    label = "Material You dynamic color",
                    description = "Use wallpaper-based colors (Android 12+). Off by default.",
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange
                )
            }
            LabeledSwitch(
                label = "Block screenshots",
                description = "Blocks screenshots and screen recording of this app. Off by default.",
                checked = blockScreenshots,
                onCheckedChange = onBlockScreenshotsChange
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "When Block screenshots is on, the app-switcher preview is blanked as well. " +
                    "When it is off, in-app screenshots stay allowed; on Android 13+ the " +
                    "app-switcher preview still hides your salary figures.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TaxReferenceCard()

        SectionCard(title = "Privacy first") {
            Text(
                "This app is built for complete privacy. There is nothing to trust — " +
                    "it is enforced by the app's design:",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(10.dp))
            PrivacyPoint("No internet permission — the app literally cannot send data anywhere")
            PrivacyPoint("No ads and no ad SDKs")
            PrivacyPoint("No analytics, telemetry or crash trackers")
            PrivacyPoint("No accounts and no sign-in")
            PrivacyPoint(
                "Your salary and income figures are never saved — only appearance and " +
                    "privacy preferences (theme, dynamic color, block screenshots) are"
            )
            PrivacyPoint("Offer-comparison profiles and HRA/80C helper entries stay in memory only, like the main calculator")
            PrivacyPoint("Copy and Share happen only when you tap those buttons — nothing is sent automatically")
            PrivacyPoint("App-switcher previews hide your figures; screenshots stay allowed unless you turn on Block screenshots")
            PrivacyPoint("Backups are disabled — nothing is uploaded or transferred to another device")
            PrivacyPoint("All calculations run entirely on your device")
            PrivacyPoint("Open, auditable dependencies (AndroidX + Jetpack Compose only)")
        }

        SectionCard(title = "What it does") {
            Text(
                "• Break your CTC into Basic, HRA, allowances, PF, gratuity and employer NPS\n" +
                    "• Switch the breakdown between annual and monthly figures\n" +
                    "• Estimate monthly and annual take-home pay\n" +
                    "• Compare the New vs Old tax regime\n" +
                    "• Choose the financial year (FY 2025-26, 2026-27)\n" +
                    "• Factor in 80C, 80D, NPS 80CCD(1B) & 80CCD(2), home-loan interest, HRA\n" +
                    "• Work out your HRA exemption and track your 80C investments\n" +
                    "• Compare two job offers side by side (kept in memory only)",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        SectionCard(title = "Disclaimer") {
            Text(
                "This is an estimator to help you understand your salary and taxes. " +
                    "Actual figures depend on your employer's structure and your full tax " +
                    "situation. It is not financial or tax advice. For filing, consult a " +
                    "qualified professional or the Income Tax Department's official utility.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        SectionCard(title = "About") {
            Text("Salary Calculator", style = MaterialTheme.typography.titleMedium)
            Text(
                "Version 1.1.0",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Tax data: FY 2025-26 and FY 2026-27",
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
        title = "Tax rates & deductions",
        subtitle = "View slabs, rebates and deduction limits",
        initiallyExpanded = false
    ) {
        DropdownSelector(
            label = "Financial year",
            options = FinancialYear.entries,
            selected = refFy,
            onSelected = { refFy = it },
            optionLabel = { "FY ${it.label}  (AY ${it.assessmentYear})" }
        )
        Spacer(Modifier.height(12.dp))
        SegmentedSelector(
            options = listOf(Regime.NEW, Regime.OLD),
            selected = refRegime,
            onSelected = { refRegime = it },
            label = { it.label }
        )

        Spacer(Modifier.height(14.dp))
        SubHeader("Income tax slabs")
        val slabs = if (refRegime == Regime.NEW) cfg.newRegime.slabs else oldSlabs(cfg)
        expandSlabs(slabs).forEach { (from, to, rate) ->
            ResultRow(rangeLabel(from, to), pct(rate))
        }

        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.surfaceVariant)
        SubHeader("Deductions & limits")
        if (refRegime == Regime.NEW) {
            ResultRow("Standard deduction", formatInr(cfg.newRegime.standardDeduction))
            ResultRow("Rebate u/s 87A up to (taxable)", formatInr(cfg.newRegime.rebateTaxableLimit))
            ResultRow("Employer NPS 80CCD(2) cap", "${pct(cfg.newRegime.npsEmployerCapRate)} of basic")
        } else {
            val or = cfg.oldRegime
            ResultRow("Standard deduction", formatInr(or.standardDeduction))
            ResultRow("Rebate u/s 87A up to (taxable)", formatInr(or.rebateTaxableLimit))
            ResultRow("Section 80C max", formatInr(or.cap80C))
            ResultRow(
                "Section 80D max",
                "${formatInr(or.cap80D)} (below 60) / ${formatInr(or.cap80DSenior)} (60+)"
            )
            ResultRow("NPS 80CCD(1B) max", formatInr(or.cap80CCD1B))
            ResultRow("Home loan interest max", formatInr(or.capHomeLoanInterest))
            ResultRow("Employer NPS 80CCD(2) cap", "${pct(or.npsEmployerCapRate)} of basic")
            Spacer(Modifier.height(6.dp))
            Text(
                "Basic exemption: ${formatInr(or.exemptionBelow60)} (below 60), " +
                    "${formatInr(or.exemptionSenior)} (60-80), " +
                    "${formatInr(or.exemptionSuperSenior)} (80+).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ResultRow("Health & education cess", pct(cfg.cessRate))

        Spacer(Modifier.height(6.dp))
        Text(
            "Surcharge: 10% above ₹50L, 15% above ₹1Cr, 25% above ₹2Cr, " +
                (if (refRegime == Regime.NEW) "25% (capped)" else "37%") +
                " above ₹5Cr, with marginal relief at each threshold.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            "Tax data updated: ${cfg.taxDataUpdated} · ${cfg.financeAct}",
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

private fun rangeLabel(from: Double, to: Double?): String = when {
    to == null -> "Above ${formatInr(from)}"
    from == 0.0 -> "Up to ${formatInr(to)}"
    else -> "${formatInr(from)} – ${formatInr(to)}"
}

private fun pct(rate: Double): String {
    val v = rate * 100.0
    return if (v % 1.0 == 0.0) "${v.toInt()}%" else "${formatDecimal(v)}%"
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
        Text(
            text = "  $text",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
