// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Single source of truth for the maximum values accepted by the amount fields and
 * enforced again by the calculators.
 */
object InputLimits {
    /** Practical ceiling for amounts without a statutory cap (₹100 crore). */
    const val MAX_ANNUAL_AMOUNT = 1_000_000_000.0

    /** Article 276 ceiling on professional tax for the financial year. */
    fun professionalTaxMax(financialYear: FinancialYear): Double = TaxData.config(financialYear).salary.professionalTaxMax

    fun professionalTaxDefault(financialYear: FinancialYear): Double = TaxData.config(financialYear).salary.professionalTaxDefault

    /** Employer NPS 80CCD(2) deductible fraction of the salary base for regime, FY and employer. */
    fun employerNpsCapRate(
        regime: Regime,
        financialYear: FinancialYear,
        employerType: EmployerType = EmployerType.PRIVATE,
    ): Double = TaxData.config(financialYear).npsEmployerCapRate(regime, employerType)

    /** The same rate as a whole percentage, for supporting text and tooltips. */
    fun employerNpsRatePercent(
        regime: Regime,
        financialYear: FinancialYear,
        employerType: EmployerType = EmployerType.PRIVATE,
    ): Int = (employerNpsCapRate(regime, financialYear, employerType) * 100).roundToInt()

    fun employerNpsCap(
        basic: Double,
        regime: Regime,
        financialYear: FinancialYear,
        employerType: EmployerType = EmployerType.PRIVATE,
    ): Double = max(0.0, basic) * employerNpsCapRate(regime, financialYear, employerType)

    fun section80CCap(financialYear: FinancialYear): Double = TaxData.config(financialYear).oldRegime.cap80C

    /**
     * Maximum manual 80C entry once automatic employee PF is accounted for. Employee PF
     * itself is never capped (12% of basic can exceed ₹1.5L); only its 80C eligibility is.
     */
    fun section80CInputCap(
        employeePf: Double,
        includeEmployeePf: Boolean,
        financialYear: FinancialYear,
    ): Double =
        max(
            0.0,
            section80CCap(financialYear) -
                if (includeEmployeePf) max(0.0, employeePf) else 0.0,
        )

    fun section80DCap(
        ageBand: AgeBand,
        financialYear: FinancialYear,
    ): Double = TaxData.config(financialYear).oldRegime.cap80DFor(ageBand)

    /** Parents' 80D cap when they are senior citizens (60+). */
    fun section80DParentsCap(
        parentsSenior: Boolean,
        financialYear: FinancialYear,
    ): Double =
        with(TaxData.config(financialYear).oldRegime) {
            if (parentsSenior) cap80DSenior else cap80D
        }

    /** Maximum preventive health check-up deduction under 80D, inside the bucket caps. */
    const val SECTION_80D_PREVENTIVE_CAP = 5_000.0

    fun section80CCD1BCap(financialYear: FinancialYear): Double = TaxData.config(financialYear).oldRegime.cap80CCD1B

    fun homeLoanInterestCap(financialYear: FinancialYear): Double = TaxData.config(financialYear).oldRegime.capHomeLoanInterest

    /** HRA exemption cannot exceed the actual HRA received in the salary structure. */
    fun hraExemptionCap(hraReceived: Double): Double = max(0.0, hraReceived)
}
