// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.model

/** Financial-year tax regime. */
enum class Regime(
    val label: String,
) {
    NEW("New Regime"),
    OLD("Old Regime"),
}

/** Age band affects the basic exemption limit under the OLD regime. */
enum class AgeBand(
    val label: String,
) {
    BELOW_60("Below 60"),
    SENIOR_60_80("60 to 80"),
    SUPER_SENIOR_80_PLUS("Above 80"),
}

/**
 * Deductions used in a tax computation. All values are annual (₹).
 *
 * [nps80CCD2] (employer's NPS contribution) is allowed under **both** regimes.
 * Everything else applies only to the OLD regime.
 */
data class TaxDeductions(
    val nps80CCD2: Double = 0.0, // employer NPS — both regimes
    val section80C: Double = 0.0, // old only, capped (may include employee PF added by SalaryCalculator)
    val section80D: Double = 0.0, // old only, legacy single bucket capped by taxpayer age band
    val section80DSelf: Double = 0.0, // old only, self/family health cover, capped by taxpayer age (#228)
    val section80DParents: Double = 0.0, // old only, parents' health cover, capped by parentsSenior (#228)
    val parentsSenior: Boolean = false, // parents are 60+ for the 80D parents cap (#228)
    val preventiveCheckup: Double = 0.0, // old only, ₹5,000 sub-limit within the 80D caps (#228)
    val nps80CCD1B: Double = 0.0, // old only, capped
    val homeLoanInterest: Double = 0.0, // old only, capped
    val hraExemption: Double = 0.0, // old only
    val otherDeductions: Double = 0.0, // old only
)

/** Full result of an income-tax computation for one regime. */
data class TaxResult(
    val regime: Regime,
    val financialYear: FinancialYear,
    val grossIncome: Double,
    val standardDeduction: Double,
    val totalDeductions: Double, // standard deduction + professional tax + chapter VI-A (+ HRA + 80CCD(2))
    val taxableIncome: Double,
    val taxBeforeRebate: Double,
    val rebate87A: Double,
    val taxAfterRebate: Double,
    val surcharge: Double,
    val cess: Double, // health & education cess
    val totalTax: Double, // annual tax payable
    val slabwise: List<SlabTax>,
    val nps80CCD2Applied: Double = 0.0, // employer-NPS deduction after the basic cap
    val section80CApplied: Double = 0.0, // 80C after the ₹1.5L cap (old regime)
) {
    val monthlyTax: Double get() = totalTax / 12.0
    val effectiveRate: Double
        get() = if (grossIncome > 0) totalTax / grossIncome * 100.0 else 0.0
}

/** One slab's contribution, for the detailed breakup. */
data class SlabTax(
    val from: Double,
    val to: Double?, // null = no upper bound
    val ratePercent: Double,
    val taxableInSlab: Double,
    val tax: Double,
)

/** Assumptions used to break a CTC into components. */
data class SalaryInputs(
    val annualCtc: Double,
    val basicPercentOfCtc: Double = AppDefaults.BASIC_PERCENT_OF_CTC, // 0.40..0.50 typical
    val metro: Boolean = true, // metro => HRA 50% of basic, else 40%
    val pfCappedAt15k: Boolean = false, // true => PF on the statutory wage ceiling
    val includeGratuity: Boolean = false, // off by default (usually vests only after 5 years)
    val professionalTaxAnnual: Double = TaxData.config(FinancialYear.latest).salary.professionalTaxDefault,
    val employerNps80CCD2: Double = 0.0, // opt-in employer NPS, part of CTC
    val financialYear: FinancialYear = FinancialYear.latest,
    val regime: Regime = Regime.NEW,
    val ageBand: AgeBand = AgeBand.BELOW_60,
    val includeEmployeePfIn80C: Boolean = true, // old regime: employee PF counts toward 80C
    val deductions: TaxDeductions = TaxDeductions(),
)

/**
 * Settings shared by every tab (Salary, Income Tax and Compare): financial year, PF
 * assumptions, professional tax, age band and whether employee PF counts toward 80C.
 * Compare inherits these instead of keeping its own copies (#103, #105).
 */
data class SalaryAssumptions(
    val financialYear: FinancialYear = FinancialYear.latest,
    val pfCappedAt15k: Boolean = false,
    val includeGratuity: Boolean = false,
    val professionalTaxAnnual: Double = TaxData.config(financialYear).salary.professionalTaxDefault,
    val ageBand: AgeBand = AgeBand.BELOW_60,
    val includeEmployeePfIn80C: Boolean = true,
)

/** Full salary breakup + take-home. */
data class SalaryResult(
    val annualCtc: Double,
    val basic: Double,
    val hra: Double,
    val specialAllowance: Double, // never negative: clamped to 0 when basic + HRA exceed cash gross
    val employerPf: Double,
    val gratuity: Double,
    val employerNps: Double,
    val grossSalary: Double, // cash gross; basic + hra + special unless structureClamped
    val employeePf: Double,
    val professionalTax: Double,
    val incomeTax: Double,
    val totalDeductions: Double, // employeePf + professionalTax + incomeTax
    val annualInHand: Double,
    val nps80CCD2Applied: Double, // capped employer-NPS deduction actually used
    val tax: TaxResult,
) {
    val monthlyInHand: Double get() = annualInHand / 12.0
    val monthlyGross: Double get() = grossSalary / 12.0

    /** Salary income before deductions as used by the Income Tax tab (= cash gross + employer NPS). */
    val grossForTax: Double get() = tax.grossIncome

    /**
     * True when the chosen basic% leaves no room for special allowance: basic + HRA exceed
     * the cash gross, [specialAllowance] is clamped at 0 and the breakdown is not valid.
     */
    val structureClamped: Boolean get() = specialAllowance <= 0.0
}
