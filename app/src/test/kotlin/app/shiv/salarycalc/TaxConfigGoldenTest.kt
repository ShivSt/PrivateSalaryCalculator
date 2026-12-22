// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.TaxData
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the statutory values per financial year.
 *
 * Production code only reads [TaxData]; this test deliberately repeats the literals so an
 * accidental config edit fails loudly instead of silently changing every calculation and
 * label. When a new FY really changes a value, split [expected] into a per-FY map and
 * update only that year's entry.
 */
class TaxConfigGoldenTest {
    private val eps = 1e-9

    private fun snapshot(c: FyConfig): Map<String, Double> =
        mapOf(
            "newRegime.standardDeduction" to c.newRegime.standardDeduction,
            "newRegime.rebateTaxableLimit" to c.newRegime.rebateTaxableLimit,
            "newRegime.rebateMaxAmount" to c.newRegime.rebateMaxAmount,
            "newRegime.npsEmployerCapRate" to c.newRegime.npsEmployerCapRate,
            "oldRegime.standardDeduction" to c.oldRegime.standardDeduction,
            "oldRegime.rebateTaxableLimit" to c.oldRegime.rebateTaxableLimit,
            "oldRegime.rebateMaxAmount" to c.oldRegime.rebateMaxAmount,
            "oldRegime.exemptionBelow60" to c.oldRegime.exemptionBelow60,
            "oldRegime.exemptionSenior" to c.oldRegime.exemptionSenior,
            "oldRegime.exemptionSuperSenior" to c.oldRegime.exemptionSuperSenior,
            "oldRegime.cap80C" to c.oldRegime.cap80C,
            "oldRegime.cap80CCD1B" to c.oldRegime.cap80CCD1B,
            "oldRegime.cap80D" to c.oldRegime.cap80D,
            "oldRegime.cap80DSenior" to c.oldRegime.cap80DSenior,
            "oldRegime.capHomeLoanInterest" to c.oldRegime.capHomeLoanInterest,
            "oldRegime.npsEmployerCapRate" to c.oldRegime.npsEmployerCapRate,
            "salary.pfRate" to c.salary.pfRate,
            "salary.pfWageCeiling" to c.salary.pfWageCeiling,
            "salary.gratuityRate" to c.salary.gratuityRate,
            "salary.hraMetroPercent" to c.salary.hraMetroPercent,
            "salary.hraNonMetroPercent" to c.salary.hraNonMetroPercent,
            "salary.hraRentBasicPercent" to c.salary.hraRentBasicPercent,
            "salary.professionalTaxDefault" to c.salary.professionalTaxDefault,
            "salary.professionalTaxMax" to c.salary.professionalTaxMax,
            "cessRate" to c.cessRate,
            "newRegimeSurchargeCap" to c.newRegimeSurchargeCap,
        )

    private val expected =
        mapOf(
            "newRegime.standardDeduction" to 75_000.0,
            "newRegime.rebateTaxableLimit" to 1_200_000.0,
            "newRegime.rebateMaxAmount" to 60_000.0,
            "newRegime.npsEmployerCapRate" to 0.14,
            "oldRegime.standardDeduction" to 50_000.0,
            "oldRegime.rebateTaxableLimit" to 500_000.0,
            "oldRegime.rebateMaxAmount" to 12_500.0,
            "oldRegime.exemptionBelow60" to 250_000.0,
            "oldRegime.exemptionSenior" to 300_000.0,
            "oldRegime.exemptionSuperSenior" to 500_000.0,
            "oldRegime.cap80C" to 150_000.0,
            "oldRegime.cap80CCD1B" to 50_000.0,
            "oldRegime.cap80D" to 25_000.0,
            "oldRegime.cap80DSenior" to 50_000.0,
            "oldRegime.capHomeLoanInterest" to 200_000.0,
            "oldRegime.npsEmployerCapRate" to 0.10,
            "salary.pfRate" to 0.12,
            "salary.pfWageCeiling" to 15_000.0,
            "salary.gratuityRate" to 0.0481,
            "salary.hraMetroPercent" to 0.50,
            "salary.hraNonMetroPercent" to 0.40,
            "salary.hraRentBasicPercent" to 0.10,
            "salary.professionalTaxDefault" to 2_400.0,
            "salary.professionalTaxMax" to 2_500.0,
            "cessRate" to 0.04,
            "newRegimeSurchargeCap" to 0.25,
        )

    @Test
    fun everyFinancialYearPinsTheCurrentStatutoryValues() {
        for (fy in FinancialYear.entries) {
            val actual = snapshot(TaxData.config(fy))
            for ((key, value) in expected) {
                assertEquals("$fy $key", value, actual.getValue(key), eps)
            }
        }
    }
}
