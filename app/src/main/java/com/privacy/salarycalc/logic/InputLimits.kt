package com.privacy.salarycalc.logic

import com.privacy.salarycalc.model.AgeBand
import com.privacy.salarycalc.model.FinancialYear
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxData
import kotlin.math.max

/**
 * Single source of truth for the maximum values accepted by the amount fields and
 * enforced again by the calculators.
 */
object InputLimits {
    /** Practical ceiling for amounts without a statutory cap (₹100 crore). */
    const val MAX_ANNUAL_AMOUNT = 1_000_000_000.0

    /** Article 276 ceiling on professional tax. */
    const val PROFESSIONAL_TAX_MAX = 2_500.0

    fun employerNpsCap(basic: Double, regime: Regime, financialYear: FinancialYear): Double {
        val cfg = TaxData.config(financialYear)
        val rate = when (regime) {
            Regime.NEW -> cfg.newRegime.npsEmployerCapRate
            Regime.OLD -> cfg.oldRegime.npsEmployerCapRate
        }
        return max(0.0, basic) * rate
    }

    fun section80CCap(financialYear: FinancialYear): Double =
        TaxData.config(financialYear).oldRegime.cap80C

    /**
     * Maximum manual 80C entry once automatic employee PF is accounted for. Employee PF
     * itself is never capped (12% of basic can exceed ₹1.5L); only its 80C eligibility is.
     */
    fun section80CInputCap(
        employeePf: Double,
        includeEmployeePf: Boolean,
        financialYear: FinancialYear
    ): Double = max(
        0.0,
        section80CCap(financialYear) -
            if (includeEmployeePf) max(0.0, employeePf) else 0.0
    )

    fun section80DCap(ageBand: AgeBand, financialYear: FinancialYear): Double =
        TaxData.config(financialYear).oldRegime.cap80DFor(ageBand)

    fun section80CCD1BCap(financialYear: FinancialYear): Double =
        TaxData.config(financialYear).oldRegime.cap80CCD1B

    fun homeLoanInterestCap(financialYear: FinancialYear): Double =
        TaxData.config(financialYear).oldRegime.capHomeLoanInterest

    /** HRA exemption cannot exceed the actual HRA received in the salary structure. */
    fun hraExemptionCap(hraReceived: Double): Double = max(0.0, hraReceived)
}
