package com.privacy.salarycalc.model

/**
 * One in-memory job-offer profile used by the offer comparison (issue #23).
 * Holds only the inputs needed for a like-for-like CTC comparison; nothing here is
 * persisted to disk.
 */
data class OfferProfile(
    val annualCtc: Double = 0.0,
    val basicPercentOfCtc: Double = 0.50,
    val regime: Regime = Regime.NEW,
    val metro: Boolean = true,
    val deductions: TaxDeductions = TaxDeductions()
) {
    fun toSalaryInputs(): SalaryInputs = SalaryInputs(
        annualCtc = annualCtc,
        basicPercentOfCtc = basicPercentOfCtc,
        metro = metro,
        regime = regime,
        // Old-regime-only deductions are stripped so stale hidden values can never
        // affect a New-regime comparison. Employer NPS 80CCD(2) still applies.
        deductions = if (regime == Regime.OLD) deductions else deductions.copy(
            section80C = 0.0,
            section80D = 0.0,
            nps80CCD1B = 0.0,
            homeLoanInterest = 0.0,
            hraExemption = 0.0,
            otherDeductions = 0.0
        )
    )
}
