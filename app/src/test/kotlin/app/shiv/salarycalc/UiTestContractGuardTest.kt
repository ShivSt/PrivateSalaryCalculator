// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.ui.feature.more.GlossaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Thin completeness guard (#262): derives the expected Settings destinations, tabs and
 * page-level amount fields from production sources and requires each page test class to
 * register a case for them, so adding a destination or field cannot silently go unguarded.
 */
class UiTestContractGuardTest {
    @Test
    fun moreSubPageCasesCoverEveryProductionRoute() {
        val routes =
            Regex("""^\s*([A-Z0-9_]+)\(R\.string\.""", RegexOption.MULTILINE)
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/feature/more/MoreRoute.kt").readText())
                .map { it.groupValues[1] }
                .toSet() - "ROOT"
        assertEquals(
            "MoreTabTest must register every MoreRoute and body marker",
            routes,
            MoreTabCases.routes.map { it.name }.toSet(),
        )
        assertEquals(
            "MoreTabTest must provide a body marker for every MoreRoute",
            routes,
            MoreTabCases.bodyMarkerNames.keys
                .map { it.name }
                .toSet(),
        )
        val settingsRoutes =
            Regex("""^\s*([A-Z0-9_]+)\(R\.string\.""", RegexOption.MULTILINE)
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/feature/settings/SettingsRoute.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "Settings is one flat destination with Appearance expanded inline (#264)",
            setOf("ROOT"),
            settingsRoutes,
        )
    }

    @Test
    fun navigationBarStyleCasesCoverEveryProductionStyle() {
        val styles =
            Regex("""^\s*([A-Z_]+)\(""", RegexOption.MULTILINE)
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/theme/NavBarStyle.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "NavigationBarStyleTest must register every NavBarStyle",
            styles,
            NavigationBarStyleCases.styles.map { it.name }.toSet(),
        )
    }

    @Test
    fun moreLayoutCasesCoverEveryProductionLayout() {
        val layouts =
            Regex("""^\s*([A-Z_]+)\s*(?:\(|,)""", RegexOption.MULTILINE)
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/feature/more/MoreLayout.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "MoreLayoutTest must register every MoreLayout",
            layouts,
            MoreLayoutCases.layouts.map { it.name }.toSet(),
        )
    }

    @Test
    fun settingsGroupCasesCoverEveryProductionGroup() {
        val groups =
            Regex("""tag = "([A-Z_]+)"""")
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/feature/settings/AppearanceSettingsScreen.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "SettingsResetTest must register every SettingsGroup",
            groups,
            SettingsGroupCases.tags.toSet(),
        )
    }

    @Test
    fun glossaryCategoriesCoverEveryProductionCategory() {
        val categories =
            Regex("""^\s*([A-Z_]+)\(R\.string\.glossary_cat_""", RegexOption.MULTILINE)
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/feature/more/GlossaryData.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "GlossaryData.kt must define every GlossaryCategory",
            categories,
            GlossaryCategory.entries.map { it.name }.toSet(),
        )
    }

    @Test
    fun accessibilityTabCasesCoverEveryProductionTab() {
        val tabs =
            Regex("""Tab\(R\.string\.([a-z0-9_]+)""")
                .findAll(appFile("src/main/kotlin/app/shiv/salarycalc/ui/navigation/AppScaffold.kt").readText())
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            "AccessibilityConventionsTest must register every tab",
            tabs,
            AccessibilityCases.tabResourceNames.toSet(),
        )
    }

    @Test
    fun amountFieldCasesCoverEveryPageEntryAmountField() {
        val uiRoot = appFile("src/main/kotlin/app/shiv/salarycalc/ui")
        assertEquals(
            "AmountEditingRegressionTest must register every Salary amount label",
            amountLabelResources(File(uiRoot, "sections/salary/SalaryInputSections.kt")),
            SalaryAmountCases.labelResourceNames.toSet(),
        )
        assertEquals(
            "TaxAmountEditingRegressionTest must register every Income Tax amount label",
            amountLabelResources(File(uiRoot, "sections/tax/TaxInputsSection.kt")),
            TaxAmountCases.labelResourceNames.toSet(),
        )
        assertEquals(
            "CompareAmountEditingRegressionTest must register every Offer amount label",
            amountLabelResources(File(uiRoot, "sections/compare/OfferEditorSection.kt")),
            CompareAmountCases.labelResourceNames.toSet(),
        )
    }

    @Test
    fun uiSpacingComesFromCommonTokens() {
        val uiRoot = appFile("src/main/kotlin/app/shiv/salarycalc/ui")
        val rawDp =
            Regex("""(?<![\w.])(\d+(?:\.\d+)?)\.dp\b""")
        val offenders =
            uiRoot
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" && it.parentFile?.name != "theme" }
                .flatMap { file ->
                    file.readText().lineSequence().mapIndexed { index, line ->
                        if (rawDp.containsMatchIn(line)) "${file.name}:${index + 1}: ${line.trim()}" else null
                    }
                }.filterNotNull()
                .toList()
        assertTrue(
            "Use Spacing / UiDimensions / NavigationDimensions instead of raw .dp literals: $offenders",
            offenders.isEmpty(),
        )
    }

    private fun appFile(path: String): File {
        val fromModule = File(path)
        return if (fromModule.exists()) fromModule else File("app/$path")
    }

    /** Collects every `R.string.*` passed to `AmountField`/`DeductionAmount` label expressions. */
    private fun amountLabelResources(source: File): Set<String> {
        val result = mutableSetOf<String>()
        val call = Regex("""\b(AmountField|DeductionAmount)\(""")
        val argStart = Regex("""^\s*(value|onValueChange|supporting|maxValue|modifier|prefix)\s*=""")
        val stringRes = Regex("""stringResource\(\s*R\.string\.([A-Za-z0-9_]+)""", RegexOption.DOT_MATCHES_ALL)
        val lines = source.readText().lines()
        var i = 0
        while (i < lines.size) {
            if (!call.containsMatchIn(lines[i])) {
                i++
                continue
            }
            var depth = 0
            var labelBuffer = ""
            var labelIndent = Int.MAX_VALUE
            var collecting = false
            var j = i
            while (j < lines.size) {
                val line = lines[j]
                depth += line.count { it == '(' } - line.count { it == ')' }
                val indent = line.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) Int.MAX_VALUE else it }
                if (!collecting && line.contains("label =")) {
                    collecting = true
                    labelIndent = indent
                    labelBuffer = line.substring(line.indexOf("label ="))
                } else if (collecting) {
                    if (indent <= labelIndent && argStart.containsMatchIn(line)) {
                        collecting = false
                    } else {
                        labelBuffer += "\n$line"
                    }
                }
                j++
                if (depth <= 0) break
            }
            stringRes.findAll(labelBuffer).forEach { result += it.groupValues[1] }
            i = j
        }
        return result
    }
}
