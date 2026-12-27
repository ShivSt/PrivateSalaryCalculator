// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.model

/**
 * Per-financial-year tax configuration types.
 *
 * Each year's values live in its own file (`Fy2025_26.kt`, `Fy2026_27.kt`) and are
 * aggregated by [TaxData], so a rate or schema change shows exactly which years it
 * touches in review (#146). Calculation code never hard-codes a rate.
 *
 * FY 2026-27 was verified against the Finance Act 2026 (tax year 2026-27, governed by
 * the Income-tax Act, 2025). Finance Act 2026 left the FY 2025-26 numbers unchanged:
 * new-regime slabs and rebate are in s.202 / s.156, the standard deduction in s.19(1),
 * and employer NPS 80CCD(2) in s.124.
 */

enum class FinancialYear(
    val label: String,
    val assessmentYear: String,
) {
    FY_2025_26("2025-26", "2026-27"),
    FY_2026_27("2026-27", "2027-28"),
    ;

    /** Compact form for the top-bar chip, e.g. "26-27". */
    val shortLabel: String get() = label.takeLast(5)

    companion object {
        /** Most recent year — used as the default selection. */
        val latest: FinancialYear = FY_2026_27
    }
}

/** A tax slab expressed as an upper bound (null = no ceiling) and the marginal rate. */
data class TaxBracket(
    val upTo: Double?,
    val rate: Double,
)

/** A surcharge tier: applies when total taxable income exceeds [incomeAbove]. */
data class SurchargeBand(
    val incomeAbove: Double,
    val rate: Double,
)

data class NewRegimeConfig(
    val standardDeduction: Double,
    val rebateTaxableLimit: Double, // 87A: full rebate up to this taxable income
    val rebateMaxAmount: Double,
    val slabs: List<TaxBracket>,
    val npsEmployerCapRate: Double, // 80CCD(2) deductible up to this fraction of basic
)

data class OldRegimeConfig(
    val standardDeduction: Double,
    val rebateTaxableLimit: Double,
    val rebateMaxAmount: Double,
    val exemptionBelow60: Double,
    val exemptionSenior: Double, // age 60-80
    val exemptionSuperSenior: Double, // age 80+
    val upperBrackets: List<TaxBracket>, // after the exemption band, absolute upper bounds
    val cap80C: Double,
    val cap80CCD1B: Double,
    val cap80D: Double, // self/spouse/children health cover, below 60
    val cap80DSenior: Double, // self/spouse/children health cover, age 60+
    val capHomeLoanInterest: Double,
    val npsEmployerCapRate: Double,
) {
    fun exemptionFor(age: AgeBand): Double =
        when (age) {
            AgeBand.BELOW_60 -> exemptionBelow60
            AgeBand.SENIOR_60_80 -> exemptionSenior
            AgeBand.SUPER_SENIOR_80_PLUS -> exemptionSuperSenior
        }

    /** 80D cap for self/spouse/children; higher once the taxpayer is 60 or older. */
    fun cap80DFor(age: AgeBand): Double =
        when (age) {
            AgeBand.BELOW_60 -> cap80D
            AgeBand.SENIOR_60_80, AgeBand.SUPER_SENIOR_80_PLUS -> cap80DSenior
        }
}

/**
 * Salary-structure constants shared by the calculator, the HRA helper and Compare.
 * They live per FY like every other statutory value so a policy change is one edit.
 */
data class SalaryConfig(
    val pfRate: Double, // PF share of basic (employee and employer)
    val pfWageCeiling: Double, // monthly basic ceiling for PF
    val gratuityRate: Double, // gratuity as a fraction of basic
    val hraMetroPercent: Double, // HRA exemption limit in a metro
    val hraNonMetroPercent: Double, // HRA exemption limit elsewhere
    val hraRentBasicPercent: Double, // rent minus this fraction of basic
    val professionalTaxDefault: Double,
    val professionalTaxMax: Double,
) {
    /** Monthly PF when the wage ceiling applies. */
    val pfMonthlyAtCeiling: Double get() = pfWageCeiling * pfRate

    /** Annual PF when the wage ceiling applies. */
    val pfAnnualAtCeiling: Double get() = pfMonthlyAtCeiling * 12.0
}

/** Employer category for the 80CCD(2) / s.124 cap on the Income Tax tab. */
enum class EmployerType {
    PRIVATE,
    GOVERNMENT,
}

/** Everything statutory for one financial year. */
data class FyConfig(
    val year: FinancialYear,
    val newRegime: NewRegimeConfig,
    val oldRegime: OldRegimeConfig,
    val salary: SalaryConfig,
    val cessRate: Double,
    val surchargeBands: List<SurchargeBand>, // ascending by threshold
    val newRegimeSurchargeCap: Double,
    val financeAct: String, // e.g. "Finance Act 2026"
    val taxDataUpdated: String, // month/year the figures were last verified
) {
    /**
     * Employer-NPS cap rate under s.124 / s.80CCD(2): 14% in the New regime for every
     * employer and for Central/State Government employees in the Old regime; 10% otherwise.
     */
    fun npsEmployerCapRate(
        regime: Regime,
        employerType: EmployerType,
    ): Double =
        when {
            regime == Regime.NEW || employerType == EmployerType.GOVERNMENT -> newRegime.npsEmployerCapRate
            else -> oldRegime.npsEmployerCapRate
        }
}

object TaxData {
    val configs: Map<FinancialYear, FyConfig> =
        mapOf(
            FinancialYear.FY_2025_26 to fy2025_26,
            FinancialYear.FY_2026_27 to fy2026_27,
        )

    fun config(year: FinancialYear): FyConfig = configs[year] ?: configs.getValue(FinancialYear.latest)
}
