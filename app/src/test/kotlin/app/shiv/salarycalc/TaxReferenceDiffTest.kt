// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.feature.more.info.diffConfigs
import app.shiv.salarycalc.ui.feature.more.info.taxReferenceChanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure FY-to-FY tax reference diff tests (#241). */
class TaxReferenceDiffTest {
    @Test
    fun everyFinancialYearHasAConfig() {
        assertEquals(FinancialYear.entries.toSet(), TaxData.configs.keys)
    }

    @Test
    fun identicalConfigsAndFirstYearProduceNoChanges() {
        val latest = TaxData.config(FinancialYear.latest)
        assertTrue(diffConfigs(latest, latest, Regime.NEW).isEmpty())
        assertTrue(diffConfigs(latest, latest, Regime.OLD).isEmpty())
        assertTrue(taxReferenceChanges(FinancialYear.latest, Regime.NEW).isEmpty())
        assertTrue(taxReferenceChanges(FinancialYear.entries.first(), Regime.NEW).isEmpty())
    }

    @Test
    fun changedConfigsProduceGenericRowsForSlabsRebateAndCaps() {
        val previous = TaxData.config(FinancialYear.latest)
        val changed =
            previous.copy(
                newRegime =
                    previous.newRegime.copy(
                        standardDeduction = previous.newRegime.standardDeduction + 10_000,
                        rebateTaxableLimit = previous.newRegime.rebateTaxableLimit + 50_000,
                        slabs = listOf(TaxBracket(null, 0.06)) + previous.newRegime.slabs.drop(1),
                    ),
                oldRegime =
                    previous.oldRegime.copy(
                        cap80C = previous.oldRegime.cap80C + 25_000,
                    ),
            )

        val newRows = diffConfigs(previous, changed, Regime.NEW)
        assertEquals(
            listOf(
                R.string.tax_ref_sub_income_slabs,
                R.string.tax_ref_standard_deduction,
                R.string.tax_ref_rebate_limit,
            ),
            newRows.map { it.labelRes },
        )
        assertTrue(newRows.all { it.before != it.after })

        val oldRows = diffConfigs(previous, changed, Regime.OLD)
        assertEquals(listOf(R.string.tax_ref_80c_max), oldRows.map { it.labelRes })
    }
}
