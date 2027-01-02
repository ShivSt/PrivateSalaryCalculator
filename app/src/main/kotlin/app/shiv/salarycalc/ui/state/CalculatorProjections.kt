// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.state

import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.logic.Section80DSummary
import app.shiv.salarycalc.logic.Section80DTracker
import app.shiv.salarycalc.logic.TaxCalculator
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.SalaryInputs
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.model.TaxResult
import app.shiv.salarycalc.ui.toAmount

/**
 * Pure projections from the shared [CalculatorState] into the exact inputs used by the
 * Salary and Income Tax tabs. Keeping these here means the UI and the parity tests use
 * the same wiring instead of duplicating it in tests. Every value is defensively clamped
 * to the same limits the amount fields enforce.
 */
object CalculatorProjections {
    fun salaryCtc(state: CalculatorState): Double = state.ctc.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)

    fun salaryBasic(state: CalculatorState): Double = salaryCtc(state) * (state.basicPercent / 100.0)

    fun salaryHra(state: CalculatorState): Double {
        val salary = TaxData.config(state.fy).salary
        return salaryBasic(state) *
            if (state.metro) salary.hraMetroPercent else salary.hraNonMetroPercent
    }

    fun employeePf(state: CalculatorState): Double =
        SalaryCalculator.employeePf(
            annualCtc = salaryCtc(state),
            basicPercentOfCtc = state.basicPercent / 100.0,
            pfCappedAt15k = state.pfCapped,
            financialYear = state.fy,
        )

    fun salaryEmployerNpsCap(state: CalculatorState): Double = InputLimits.employerNpsCap(salaryBasic(state), state.regime, state.fy)

    /** Employer NPS 80CCD(2) deductible percentage shown in supporting text (#123). */
    fun employerNpsRatePercent(
        financialYear: FinancialYear,
        regime: Regime,
    ): Int = InputLimits.employerNpsRatePercent(regime, financialYear)

    fun employerNpsRatePercent(
        state: CalculatorState,
        regime: Regime = state.regime,
    ): Int = InputLimits.employerNpsRatePercent(regime, state.fy, state.employerType)

    fun taxBasicField(state: CalculatorState): Double = state.taxBasic.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)

    fun taxDaField(state: CalculatorState): Double = state.taxDa.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)

    /**
     * Salary base for the Tax-tab 80CCD(2) / s.124 cap: the Tax-tab basic override (else the
     * Salary-tab basic), plus DA for Government employees.
     */
    fun npsBasic(state: CalculatorState): Double =
        (taxBasicField(state).takeIf { it > 0.0 } ?: salaryBasic(state)) +
            if (state.employerType == EmployerType.GOVERNMENT) taxDaField(state) else 0.0

    fun taxEmployerNpsCap(
        state: CalculatorState,
        regime: Regime = state.regime,
    ): Double = InputLimits.employerNpsCap(npsBasic(state), regime, state.fy, state.employerType)

    /** Maximum manual 80C input in either tab (statutory cap minus eligible employee PF). */
    fun section80CInputCap(state: CalculatorState): Double =
        InputLimits.section80CInputCap(
            if (state.salaried) employeePf(state) else 0.0,
            state.salaried && state.pfIn80c,
            state.fy,
        )

    fun professionalTaxInput(state: CalculatorState): Double = state.proTax.toAmount().coerceAtMost(InputLimits.professionalTaxMax(state.fy))

    /**
     * Settings shared with the Compare tab (#103, #105): the same values the Salary and
     * Income Tax tabs use, so Compare can never drift into its own defaults.
     */
    fun salaryAssumptions(state: CalculatorState): SalaryAssumptions =
        SalaryAssumptions(
            financialYear = state.fy,
            pfCappedAt15k = state.pfCapped,
            includeGratuity = state.gratuity,
            professionalTaxAnnual = professionalTaxInput(state),
            ageBand = state.ageBand,
            includeEmployeePfIn80C = state.pfIn80c,
        )

    /**
     * HRA exemption cannot exceed actual HRA received. Once the Salary-tab CTC is known
     * that HRA is the cap; before then a generous ceiling keeps standalone entry possible.
     */
    fun hraExemptionInputCap(state: CalculatorState): Double = salaryHra(state).takeIf { it > 0.0 } ?: InputLimits.MAX_ANNUAL_AMOUNT

    /** True once the split 80D More-tab helper has supplied values (#228). */
    fun usesSplit80D(state: CalculatorState): Boolean = state.d80dSelf.isNotEmpty() || state.d80dParents.isNotEmpty() || state.d80dPreventive.isNotEmpty()

    fun section80DSummary(state: CalculatorState): Section80DSummary =
        Section80DTracker.summarize(
            self = state.d80dSelf.toAmount(),
            parents = state.d80dParents.toAmount(),
            parentsSenior = state.parentsSenior,
            preventiveCheckup = state.d80dPreventive.toAmount(),
            ageBand = state.ageBand,
            financialYear = state.fy,
        )

    private data class Section80DFields(
        val total: Double,
        val self: Double,
        val parents: Double,
        val parentsSenior: Boolean,
        val preventive: Double,
    )

    private fun section80DFields(state: CalculatorState): Section80DFields =
        if (usesSplit80D(state)) {
            val summary = section80DSummary(state)
            Section80DFields(
                total = summary.total,
                self = summary.selfApplied,
                parents = summary.parentsApplied,
                parentsSenior = state.parentsSenior,
                preventive = minOf(summary.preventiveEntered, InputLimits.SECTION_80D_PREVENTIVE_CAP),
            )
        } else {
            Section80DFields(
                total =
                    state.d80d
                        .toAmount()
                        .coerceAtMost(InputLimits.section80DCap(state.ageBand, state.fy)),
                self = 0.0,
                parents = 0.0,
                parentsSenior = false,
                preventive = 0.0,
            )
        }

    fun salaryInputs(state: CalculatorState): SalaryInputs {
        val assumptions = salaryAssumptions(state)
        val d80d = section80DFields(state)
        return SalaryInputs(
            annualCtc = salaryCtc(state),
            basicPercentOfCtc = state.basicPercent / 100.0,
            metro = state.metro,
            pfCappedAt15k = assumptions.pfCappedAt15k,
            includeGratuity = assumptions.includeGratuity,
            professionalTaxAnnual = assumptions.professionalTaxAnnual,
            employerNps80CCD2 =
                state.employerNps
                    .toAmount()
                    .coerceAtMost(salaryEmployerNpsCap(state)),
            financialYear = assumptions.financialYear,
            regime = state.regime,
            ageBand = assumptions.ageBand,
            includeEmployeePfIn80C = assumptions.includeEmployeePfIn80C,
            deductions =
                TaxDeductions(
                    section80C = state.d80c.toAmount().coerceAtMost(section80CInputCap(state)),
                    section80D = d80d.total,
                    section80DSelf = d80d.self,
                    section80DParents = d80d.parents,
                    parentsSenior = d80d.parentsSenior,
                    preventiveCheckup = d80d.preventive,
                    nps80CCD1B =
                        state.dNps1b
                            .toAmount()
                            .coerceAtMost(InputLimits.section80CCD1BCap(state.fy)),
                    homeLoanInterest =
                        state.dHome
                            .toAmount()
                            .coerceAtMost(InputLimits.homeLoanInterestCap(state.fy)),
                    hraExemption = state.dHra.toAmount().coerceAtMost(hraExemptionInputCap(state)),
                    otherDeductions =
                        state.dOther
                            .toAmount()
                            .coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT),
                ),
        )
    }

    fun taxDeductions(
        state: CalculatorState,
        employeePf: Double = employeePf(state),
        regime: Regime = state.regime,
    ): TaxDeductions {
        // Employer NPS, HRA exemption and employee PF in 80C are employee-only benefits.
        val eligibleEmployeePf = if (state.salaried) employeePf else 0.0
        val includeEmployeePf = state.salaried && state.pfIn80c
        val d80d = section80DFields(state)
        return TaxDeductions(
            nps80CCD2 =
                if (state.salaried) {
                    state.dNps2.toAmount().coerceAtMost(taxEmployerNpsCap(state, regime))
                } else {
                    0.0
                },
            section80C =
                (
                    state.d80c
                        .toAmount()
                        .coerceAtMost(InputLimits.section80CInputCap(eligibleEmployeePf, includeEmployeePf, state.fy)) +
                        if (includeEmployeePf) employeePf else 0.0
                ).coerceAtMost(InputLimits.section80CCap(state.fy)),
            section80D = d80d.total,
            section80DSelf = d80d.self,
            section80DParents = d80d.parents,
            parentsSenior = d80d.parentsSenior,
            preventiveCheckup = d80d.preventive,
            nps80CCD1B =
                state.dNps1b
                    .toAmount()
                    .coerceAtMost(InputLimits.section80CCD1BCap(state.fy)),
            homeLoanInterest =
                state.dHome
                    .toAmount()
                    .coerceAtMost(InputLimits.homeLoanInterestCap(state.fy)),
            hraExemption =
                if (state.salaried) {
                    state.dHra.toAmount().coerceAtMost(hraExemptionInputCap(state))
                } else {
                    0.0
                },
            otherDeductions =
                state.dOther
                    .toAmount()
                    .coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT),
        )
    }

    fun taxResult(
        state: CalculatorState,
        grossIncome: Double = state.income.toAmount(),
        regime: Regime = state.regime,
    ): TaxResult =
        TaxCalculator.calculate(
            grossIncome = grossIncome.coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT),
            regime = regime,
            financialYear = state.fy,
            ageBand = state.ageBand,
            deductions = taxDeductions(state, regime = regime),
            salaried = state.salaried,
            professionalTax = professionalTaxInput(state),
            basicSalary = npsBasic(state),
            employerType = state.employerType,
        )
}
