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
        deductions = deductions
    )
}
