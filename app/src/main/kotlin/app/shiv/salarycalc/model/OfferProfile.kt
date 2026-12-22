// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.model

/**
 * One in-memory job-offer profile used by the offer comparison (issue #23).
 * Holds only the inputs needed for a like-for-like CTC comparison; nothing here is
 * persisted to disk.
 */
data class OfferProfile(
    val annualCtc: Double = 0.0,
    val basicPercentOfCtc: Double = AppDefaults.BASIC_PERCENT_OF_CTC,
    val regime: Regime = Regime.NEW,
    val metro: Boolean = true,
    val employerNps80CCD2: Double = 0.0,
    val deductions: TaxDeductions = TaxDeductions(),
) {
    /**
     * Inputs for `SalaryCalculator` using the shared tab assumptions (#103, #105), so an
     * offer is evaluated exactly like the Salary tab for the same settings.
     */
    fun toSalaryInputs(assumptions: SalaryAssumptions): SalaryInputs =
        SalaryInputs(
            annualCtc = annualCtc,
            basicPercentOfCtc = basicPercentOfCtc,
            metro = metro,
            pfCappedAt15k = assumptions.pfCappedAt15k,
            includeGratuity = assumptions.includeGratuity,
            professionalTaxAnnual = assumptions.professionalTaxAnnual,
            // Employer NPS 80CCD(2) is part of CTC and deductible in both regimes, so it must
            // flow through SalaryInputs.employerNps80CCD2 (SalaryCalculator overrides
            // TaxDeductions.nps80CCD2 from this value).
            employerNps80CCD2 = employerNps80CCD2,
            financialYear = assumptions.financialYear,
            regime = regime,
            ageBand = assumptions.ageBand,
            includeEmployeePfIn80C = assumptions.includeEmployeePfIn80C,
            // Old-regime-only deductions are stripped so stale hidden values can never
            // affect a New-regime comparison.
            deductions =
                if (regime == Regime.OLD) {
                    deductions
                } else {
                    deductions.copy(
                        section80C = 0.0,
                        section80D = 0.0,
                        nps80CCD1B = 0.0,
                        homeLoanInterest = 0.0,
                        hraExemption = 0.0,
                        otherDeductions = 0.0,
                    )
                },
        )
}
