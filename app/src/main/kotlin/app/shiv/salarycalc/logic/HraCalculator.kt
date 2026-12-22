// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.TaxData
import kotlin.math.max
import kotlin.math.min

/** Breakdown of the HRA exemption under section 10(13A). All amounts are annual (₹). */
data class HraBreakdown(
    val actualHraReceived: Double,
    val percentOfBasic: Double,
    val rentMinusTenPercentOfBasic: Double,
    val exemption: Double,
    val metro: Boolean,
)

/**
 * HRA exemption calculator (issue #21).
 *
 * Exemption = min(actual HRA received, metro/non-metro % of basic, rent paid − %
 * of basic), never negative. Every percentage comes from [TaxData] for the selected
 * financial year.
 */
object HraCalculator {
    fun breakdown(
        rentPaid: Double,
        basicSalary: Double,
        hraReceived: Double,
        metro: Boolean,
        financialYear: FinancialYear,
    ): HraBreakdown {
        val salary = TaxData.config(financialYear).salary
        val rent = max(0.0, rentPaid)
        val basic = max(0.0, basicSalary)
        val hra = max(0.0, hraReceived)
        val basicPercent = if (metro) salary.hraMetroPercent else salary.hraNonMetroPercent
        val basicLimit = basic * basicPercent
        val rentLimit = max(0.0, rent - salary.hraRentBasicPercent * basic)
        val exemption = max(0.0, min(hra, min(basicLimit, rentLimit)))
        return HraBreakdown(
            actualHraReceived = hra,
            percentOfBasic = basicLimit,
            rentMinusTenPercentOfBasic = rentLimit,
            exemption = exemption,
            metro = metro,
        )
    }

    fun exemption(
        rentPaid: Double,
        basicSalary: Double,
        hraReceived: Double,
        metro: Boolean,
        financialYear: FinancialYear,
    ): Double = breakdown(rentPaid, basicSalary, hraReceived, metro, financialYear).exemption
}
