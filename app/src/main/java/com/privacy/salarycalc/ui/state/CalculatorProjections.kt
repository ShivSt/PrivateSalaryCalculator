package com.privacy.salarycalc.ui.state

import com.privacy.salarycalc.logic.InputLimits
import com.privacy.salarycalc.logic.SalaryCalculator
import com.privacy.salarycalc.logic.TaxCalculator
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.model.TaxDeductions
import com.privacy.salarycalc.model.TaxResult
import com.privacy.salarycalc.ui.toAmount

/**
 * Pure projections from the shared [CalculatorState] into the exact inputs used by the
 * Salary and Income Tax tabs. Keeping these here means the UI and the parity tests use
 * the same wiring instead of duplicating it in tests. Every value is defensively clamped
 * to the same limits the amount fields enforce.
 */
object CalculatorProjections {

    fun salaryCtc(state: CalculatorState): Double =
        state.ctc.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)

    fun salaryBasic(state: CalculatorState): Double =
        salaryCtc(state) * (state.basicPercent / 100.0)

    fun salaryHra(state: CalculatorState): Double =
        salaryBasic(state) * if (state.metro) 0.50 else 0.40

    fun employeePf(state: CalculatorState): Double = SalaryCalculator.employeePf(
        annualCtc = salaryCtc(state),
        basicPercentOfCtc = state.basicPercent / 100.0,
        pfCappedAt15k = state.pfCapped
    )

    fun salaryEmployerNpsCap(state: CalculatorState): Double =
        InputLimits.employerNpsCap(salaryBasic(state), state.regime, state.fy)

    fun taxBasicField(state: CalculatorState): Double =
        state.taxBasic.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)

    /** Basic used for the 80CCD(2) cap: the Tax-tab override, else the Salary-tab basic. */
    fun npsBasic(state: CalculatorState): Double =
        taxBasicField(state).takeIf { it > 0.0 } ?: salaryBasic(state)

    fun taxEmployerNpsCap(
        state: CalculatorState,
        regime: Regime = state.regime
    ): Double = InputLimits.employerNpsCap(npsBasic(state), regime, state.fy)

    /** Maximum manual 80C input in either tab (statutory cap minus eligible employee PF). */
    fun section80CInputCap(state: CalculatorState): Double =
        InputLimits.section80CInputCap(employeePf(state), state.pfIn80c, state.fy)

    fun professionalTaxInput(state: CalculatorState): Double =
        state.proTax.toAmount().coerceAtMost(InputLimits.PROFESSIONAL_TAX_MAX)

    /**
     * HRA exemption cannot exceed actual HRA received. Once the Salary-tab CTC is known
     * that HRA is the cap; before then a generous ceiling keeps standalone entry possible.
     */
    fun hraExemptionInputCap(state: CalculatorState): Double =
        salaryHra(state).takeIf { it > 0.0 } ?: InputLimits.MAX_ANNUAL_AMOUNT

    fun salaryInputs(state: CalculatorState): SalaryInputs = SalaryInputs(
        annualCtc = salaryCtc(state),
        basicPercentOfCtc = state.basicPercent / 100.0,
        metro = state.metro,
        pfCappedAt15k = state.pfCapped,
        includeGratuity = state.gratuity,
        professionalTaxAnnual = professionalTaxInput(state),
        employerNps80CCD2 = state.employerNps.toAmount()
            .coerceAtMost(salaryEmployerNpsCap(state)),
        financialYear = state.fy,
        regime = state.regime,
        ageBand = state.ageBand,
        includeEmployeePfIn80C = state.pfIn80c,
        deductions = TaxDeductions(
            section80C = state.d80c.toAmount().coerceAtMost(section80CInputCap(state)),
            section80D = state.d80d.toAmount()
                .coerceAtMost(InputLimits.section80DCap(state.ageBand, state.fy)),
            nps80CCD1B = state.dNps1b.toAmount()
                .coerceAtMost(InputLimits.section80CCD1BCap(state.fy)),
            homeLoanInterest = state.dHome.toAmount()
                .coerceAtMost(InputLimits.homeLoanInterestCap(state.fy)),
            hraExemption = state.dHra.toAmount().coerceAtMost(hraExemptionInputCap(state)),
            otherDeductions = state.dOther.toAmount()
                .coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)
        )
    )

    fun taxDeductions(
        state: CalculatorState,
        employeePf: Double = employeePf(state),
        regime: Regime = state.regime
    ): TaxDeductions = TaxDeductions(
        nps80CCD2 = state.dNps2.toAmount().coerceAtMost(taxEmployerNpsCap(state, regime)),
        section80C = (
            state.d80c.toAmount()
                .coerceAtMost(InputLimits.section80CInputCap(employeePf, state.pfIn80c, state.fy)) +
                if (state.pfIn80c) employeePf else 0.0
            ).coerceAtMost(InputLimits.section80CCap(state.fy)),
        section80D = state.d80d.toAmount()
            .coerceAtMost(InputLimits.section80DCap(state.ageBand, state.fy)),
        nps80CCD1B = state.dNps1b.toAmount()
            .coerceAtMost(InputLimits.section80CCD1BCap(state.fy)),
        homeLoanInterest = state.dHome.toAmount()
            .coerceAtMost(InputLimits.homeLoanInterestCap(state.fy)),
        hraExemption = state.dHra.toAmount().coerceAtMost(hraExemptionInputCap(state)),
        otherDeductions = state.dOther.toAmount()
            .coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)
    )

    fun taxResult(
        state: CalculatorState,
        grossIncome: Double = state.income.toAmount(),
        regime: Regime = state.regime
    ): TaxResult = TaxCalculator.calculate(
        grossIncome = grossIncome.coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT),
        regime = regime,
        financialYear = state.fy,
        ageBand = state.ageBand,
        deductions = taxDeductions(state, regime = regime),
        salaried = state.salaried,
        professionalTax = professionalTaxInput(state),
        basicSalary = npsBasic(state)
    )
}
