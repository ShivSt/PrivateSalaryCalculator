package app.shiv.salarycalc.model

/**
 * Per-financial-year tax configuration.
 *
 * All year-specific numbers live here so that adding a new FY is a single entry in
 * [TaxData.configs] — the calculation code in `TaxCalculator` never hard-codes a rate.
 *
 * FY 2026-27 was verified against the Finance Act 2026 (tax year 2026-27, governed by
 * the Income-tax Act, 2025). Finance Act 2026 left the FY 2025-26 numbers unchanged:
 * new-regime slabs and rebate are in s.202 / s.156, the standard deduction in s.19(1),
 * and employer NPS 80CCD(2) in s.124. Update the FY_2026_27 block below if a later
 * amendment changes any figure.
 *
 * [SalaryConfig] keeps the salary-structure constants (PF, gratuity, HRA, professional
 * tax) in the same per-FY source, so screens and calculations never carry their own copy.
 */

enum class FinancialYear(val label: String, val assessmentYear: String) {
    FY_2025_26("2025-26", "2026-27"),
    FY_2026_27("2026-27", "2027-28");

    /** Compact form for the top-bar chip, e.g. "26-27". */
    val shortLabel: String get() = label.takeLast(5)

    companion object {
        /** Most recent year — used as the default selection. */
        val latest: FinancialYear = FY_2026_27
    }
}

/** A tax slab expressed as an upper bound (null = no ceiling) and the marginal rate. */
data class TaxBracket(val upTo: Double?, val rate: Double)

/** A surcharge tier: applies when total taxable income exceeds [incomeAbove]. */
data class SurchargeBand(val incomeAbove: Double, val rate: Double)

data class NewRegimeConfig(
    val standardDeduction: Double,
    val rebateTaxableLimit: Double,   // 87A: full rebate up to this taxable income
    val rebateMaxAmount: Double,
    val slabs: List<TaxBracket>,
    val npsEmployerCapRate: Double    // 80CCD(2) deductible up to this fraction of basic
)

data class OldRegimeConfig(
    val standardDeduction: Double,
    val rebateTaxableLimit: Double,
    val rebateMaxAmount: Double,
    val exemptionBelow60: Double,
    val exemptionSenior: Double,      // age 60-80
    val exemptionSuperSenior: Double, // age 80+
    /** Brackets after the exemption band, with absolute upper bounds. */
    val upperBrackets: List<TaxBracket>,
    val cap80C: Double,
    val cap80CCD1B: Double,
    val cap80D: Double,              // self/spouse/children health cover, below 60
    val cap80DSenior: Double,        // self/spouse/children health cover, age 60+
    val capHomeLoanInterest: Double,
    val npsEmployerCapRate: Double
) {
    fun exemptionFor(age: AgeBand): Double = when (age) {
        AgeBand.BELOW_60 -> exemptionBelow60
        AgeBand.SENIOR_60_80 -> exemptionSenior
        AgeBand.SUPER_SENIOR_80_PLUS -> exemptionSuperSenior
    }

    /** 80D cap for self/spouse/children; higher once the taxpayer is 60 or older. */
    fun cap80DFor(age: AgeBand): Double = when (age) {
        AgeBand.BELOW_60 -> cap80D
        AgeBand.SENIOR_60_80, AgeBand.SUPER_SENIOR_80_PLUS -> cap80DSenior
    }
}

/**
 * Salary-structure constants shared by the calculator, the HRA helper and Compare.
 * They live per FY like every other statutory value so a policy change is one edit.
 */
data class SalaryConfig(
    val pfRate: Double,                 // PF share of basic (employee and employer)
    val pfWageCeiling: Double,           // monthly basic ceiling for PF
    val gratuityRate: Double,            // gratuity as a fraction of basic
    val hraMetroPercent: Double,         // HRA exemption limit in a metro
    val hraNonMetroPercent: Double,      // HRA exemption limit elsewhere
    val hraRentBasicPercent: Double,     // rent minus this fraction of basic
    val professionalTaxDefault: Double,
    val professionalTaxMax: Double
) {
    /** Monthly PF when the wage ceiling applies. */
    val pfMonthlyAtCeiling: Double get() = pfWageCeiling * pfRate

    /** Annual PF when the wage ceiling applies. */
    val pfAnnualAtCeiling: Double get() = pfMonthlyAtCeiling * 12.0
}

data class FyConfig(
    val year: FinancialYear,
    val newRegime: NewRegimeConfig,
    val oldRegime: OldRegimeConfig,
    val salary: SalaryConfig,
    val cessRate: Double,
    val surchargeBands: List<SurchargeBand>, // ascending by threshold
    val newRegimeSurchargeCap: Double,
    val financeAct: String,                  // e.g. "Finance Act 2026"
    val taxDataUpdated: String               // month/year the figures were last verified
)

object TaxData {

    // ---- Reusable building blocks (shared where identical across years) ----

    private val newRegimeSlabs_2025 = listOf(
        TaxBracket(400_000.0, 0.0),
        TaxBracket(800_000.0, 0.05),
        TaxBracket(1_200_000.0, 0.10),
        TaxBracket(1_600_000.0, 0.15),
        TaxBracket(2_000_000.0, 0.20),
        TaxBracket(2_400_000.0, 0.25),
        TaxBracket(null, 0.30)
    )

    private val oldRegimeUpperBrackets = listOf(
        TaxBracket(500_000.0, 0.05),
        TaxBracket(1_000_000.0, 0.20),
        TaxBracket(null, 0.30)
    )

    private val surchargeBands = listOf(
        SurchargeBand(5_000_000.0, 0.10),
        SurchargeBand(10_000_000.0, 0.15),
        SurchargeBand(20_000_000.0, 0.25),
        SurchargeBand(50_000_000.0, 0.37)
    )

    private val fy2025_26 = FyConfig(
        year = FinancialYear.FY_2025_26,
        newRegime = NewRegimeConfig(
            standardDeduction = 75_000.0,
            rebateTaxableLimit = 1_200_000.0,
            rebateMaxAmount = 60_000.0,
            slabs = newRegimeSlabs_2025,
            npsEmployerCapRate = 0.14
        ),
        oldRegime = OldRegimeConfig(
            standardDeduction = 50_000.0,
            rebateTaxableLimit = 500_000.0,
            rebateMaxAmount = 12_500.0,
            exemptionBelow60 = 250_000.0,
            exemptionSenior = 300_000.0,
            exemptionSuperSenior = 500_000.0,
            upperBrackets = oldRegimeUpperBrackets,
            cap80C = 150_000.0,
            cap80CCD1B = 50_000.0,
            cap80D = 25_000.0,
            cap80DSenior = 50_000.0,
            capHomeLoanInterest = 200_000.0,
            npsEmployerCapRate = 0.10   // old regime: 10% of basic
        ),
        salary = SalaryConfig(
            pfRate = 0.12,
            pfWageCeiling = 15_000.0,
            gratuityRate = 0.0481,
            hraMetroPercent = 0.50,
            hraNonMetroPercent = 0.40,
            hraRentBasicPercent = 0.10,
            professionalTaxDefault = 2_400.0,
            professionalTaxMax = 2_500.0
        ),
        cessRate = 0.04,
        surchargeBands = surchargeBands,
        newRegimeSurchargeCap = 0.25,
        financeAct = "Finance Act 2025",
        taxDataUpdated = "December 2026"
    )

    // FY 2026-27 — verified against Finance Act 2026; no numerical changes from FY 2025-26.
    private val fy2026_27 = fy2025_26.copy(
        year = FinancialYear.FY_2026_27,
        financeAct = "Finance Act 2026"
    )

    val configs: Map<FinancialYear, FyConfig> = mapOf(
        FinancialYear.FY_2025_26 to fy2025_26,
        FinancialYear.FY_2026_27 to fy2026_27
    )

    fun config(year: FinancialYear): FyConfig =
        configs[year] ?: configs.getValue(FinancialYear.latest)
}
