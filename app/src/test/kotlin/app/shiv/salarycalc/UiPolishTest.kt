package app.shiv.salarycalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the UI polish work for issues #63 (haptics), #64 (tooltips) and #65 (strings). */
class UiPolishTest {

    private fun appFile(path: String): File {
        val candidates = listOf(File("../app/$path"), File("app/$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: error("$path not found")
    }

    private fun src(relative: String): String =
        appFile("src/main/kotlin/app/shiv/salarycalc/$relative").readText()

    private fun stringsXml(): String = appFile("src/main/res/values/strings.xml").readText()

    @Test
    fun haptics_useComposeFeedbackWithoutAddingPermissions() {
        val haptics = src("ui/components/Haptics.kt")
        assertTrue(haptics.contains("LocalHapticFeedback"))
        assertTrue(haptics.contains("performHapticFeedback"))
        assertTrue(haptics.contains("HapticFeedbackType.Confirm"))
        assertTrue(
            "haptics should respect the Settings toggle via a CompositionLocal",
            haptics.contains("LocalHapticsEnabled")
        )
        assertTrue(
            "MainActivity should provide the persisted haptic preference",
            src("MainActivity.kt").contains("LocalHapticsEnabled provides")
        )

        // Controls across tabs and choosers are wired through the shared haptic helpers.
        assertTrue(src("MainActivity.kt").contains("rememberHapticClick"))
        assertTrue(src("ui/components/Choosers.kt").contains("rememberHaptic"))
        assertTrue(src("ui/components/Common.kt").contains("rememberHaptic"))
        assertTrue(src("ui/components/SummaryActions.kt").contains("rememberHapticClick"))
        assertTrue(src("ui/screens/CompareScreen.kt").contains("rememberHapticClick"))
        assertTrue(src("ui/screens/TaxScreen.kt").contains("rememberHapticClick"))

        val manifest = appFile("src/main/AndroidManifest.xml").readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(manifest.contains("VIBRATE"))
        assertFalse(manifest.contains("<uses-permission"))
    }

    @Test
    fun tooltips_coverIconButtonsAndPreserveContentDescriptions() {
        val tooltips = src("ui/components/Tooltips.kt")
        assertTrue(tooltips.contains("TooltipBox"))
        assertTrue(tooltips.contains("PlainTooltip"))
        assertTrue(tooltips.contains("contentDescription = contentDescription"))

        val main = src("MainActivity.kt")
        assertTrue(main.contains("TooltipIconButton("))
        assertTrue(main.contains("R.string.tooltip_settings"))
        assertTrue(main.contains("R.string.tooltip_back"))
        assertFalse(main.contains("tooltip_change_theme"))
        assertFalse(main.contains("contentDescription = \""))

        // Reset moved to the bottom of each calculator tab, so its tooltips live there.
        assertTrue(src("ui/screens/SalaryScreen.kt").contains("R.string.tooltip_reset_salary_inputs"))
        assertTrue(src("ui/screens/TaxScreen.kt").contains("R.string.tooltip_reset_tax_inputs"))

        val compare = src("ui/screens/CompareScreen.kt")
        assertTrue(compare.contains("WithTooltip("))
        assertTrue(compare.contains("R.string.tooltip_reset_offers"))

        val strings = stringsXml()
        assertTrue(strings.contains("name=\"tooltip_reset_salary_inputs\""))
        assertTrue(strings.contains("name=\"tooltip_reset_tax_inputs\""))
        assertTrue(strings.contains("name=\"tooltip_settings\""))
        assertTrue(strings.contains("name=\"tooltip_back\""))
        assertTrue(strings.contains("name=\"tooltip_reset_offers\""))
        assertTrue(strings.contains("name=\"tooltip_copy_summary\""))
        assertTrue(strings.contains("name=\"tooltip_share_summary\""))
        assertFalse(strings.contains("name=\"tooltip_change_theme\""))
    }

    @Test
    fun userFacingStrings_areCentralisedInStringsXml() {
        val strings = stringsXml()
        val expectedKeys = listOf(
            "tab_salary", "tab_tax", "tab_compare", "settings_title",
            "your_ctc_title", "deductions_title", "tax_income_details_title",
            "compare_offer_a", "compare_offer_b", "about_appearance_title",
            "about_github_repo", "tooltip_settings", "tooltip_back",
            "summary_salary_title", "summary_tax_title", "summary_disclaimer"
        )
        for (key in expectedKeys) {
            assertTrue("strings.xml missing $key", strings.contains("name=\"$key\""))
        }
        assertFalse("tab_more should be replaced by the Settings action", strings.contains("name=\"tab_more\""))

        // Compose UI files should reference resources instead of hardcoding visible labels.
        val uiFiles = listOf(
            "MainActivity.kt",
            "ui/components/Common.kt",
            "ui/components/Choosers.kt",
            "ui/components/SummaryActions.kt",
            "ui/components/fields/AgeBandChooser.kt",
            "ui/components/fields/BasicPercentSlider.kt",
            "ui/components/fields/DeductionsSection.kt",
            "ui/components/fields/MetroCitySwitch.kt",
            "ui/components/fields/RegimeSelector.kt",
            "ui/screens/SettingsScreen.kt",
            "ui/screens/CompareScreen.kt",
            "ui/screens/SalaryScreen.kt",
            "ui/screens/TaxScreen.kt",
            "ui/sections/compare/CompareAssumptionsSection.kt",
            "ui/sections/compare/CompareResultsSection.kt",
            "ui/sections/compare/OfferEditorSection.kt",
            "ui/sections/salary/SalaryInputSections.kt",
            "ui/sections/salary/SalaryRegimeCheckSection.kt",
            "ui/sections/salary/SalaryResultsSection.kt",
            "ui/sections/tax/HraSection.kt",
            "ui/sections/tax/Section80cTrackerSection.kt",
            "ui/sections/tax/TaxInputsSection.kt",
            "ui/sections/tax/TaxResultsSection.kt"
        )
        val literalText = Regex("""\bText\(\s*"[^"]+""")
        val literalContentDescription = Regex("""contentDescription\s*=\s*"[^"]+""")
        for (path in uiFiles) {
            val source = src(path)
            assertFalse(
                "$path still hardcodes a Text literal",
                literalText.containsMatchIn(source)
            )
            assertFalse(
                "$path still hardcodes a contentDescription literal",
                literalContentDescription.containsMatchIn(source)
            )
        }
    }

    @Test
    fun employerNpsRate_comesFromTaxDataInsteadOfUiLiterals() {
        for (screen in listOf(
            "ui/sections/salary/SalaryInputSections.kt",
            "ui/sections/tax/TaxInputsSection.kt",
            "ui/sections/compare/OfferEditorSection.kt"
        )) {
            val source = src(screen)
            assertFalse(
                "$screen must not hardcode the employer NPS rate",
                source.contains("14 else 10")
            )
            assertTrue(
                "$screen should read the rate from CalculatorProjections",
                source.contains("CalculatorProjections.employerNpsRatePercent")
            )
        }
    }
}
