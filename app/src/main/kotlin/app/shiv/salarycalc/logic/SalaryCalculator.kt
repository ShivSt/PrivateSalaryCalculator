// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryInputs
import app.shiv.salarycalc.model.SalaryResult
import app.shiv.salarycalc.model.TaxData
import kotlin.math.max
import kotlin.math.min

/**
 * Breaks an annual CTC into a typical Indian salary structure and derives take-home pay.
 *
 * Model:
 *   CTC     = Gross(cash) + Employer PF + Gratuity + Employer NPS (80CCD(2))
 *   Gross   = Basic + HRA + Special Allowance   (special allowance balances the rest)
 *   In-hand = Gross - Employee PF - Professional Tax - Income Tax (TDS)
 *
 * Employer NPS is opt-in: it is carved out of CTC (so it lowers cash take-home) but is
 * tax-deductible under 80CCD(2) in both regimes, up to 14% (new) / 10% (old) of basic.
 *
 * Employee PF is 80C-eligible: in the old regime it is added to the user's 80C deduction
 * (subject to the overall ₹1.5L cap) unless [SalaryInputs.includeEmployeePfIn80C] is off.
 */
object SalaryCalculator {
    /**
     * Employee (and employer) PF for a CTC/basic split. Exposed so the Income Tax tab can
     * apply the same employee-PF-in-80C amount without duplicating the formula. The rate
     * and wage ceiling come from the per-FY config.
     */
    fun employeePf(
        annualCtc: Double,
        basicPercentOfCtc: Double,
        pfCappedAt15k: Boolean,
        financialYear: FinancialYear,
    ): Double {
        val ctc = max(0.0, annualCtc)
        // A zero (or negative) CTC has no salary to contribute PF from, even when the
        // statutory wage ceiling is selected.
        if (ctc <= 0.0) return 0.0
        val salary = TaxData.config(financialYear).salary
        return if (pfCappedAt15k) salary.pfAnnualAtCeiling else ctc * basicPercentOfCtc * salary.pfRate
    }

    fun calculate(inputs: SalaryInputs): SalaryResult {
        val cfg = TaxData.config(inputs.financialYear)
        val salaryCfg = cfg.salary
        val ctc = max(0.0, inputs.annualCtc)
        val basic = ctc * inputs.basicPercentOfCtc

        val pf =
            employeePf(
                ctc,
                inputs.basicPercentOfCtc,
                inputs.pfCappedAt15k,
                inputs.financialYear,
            )
        val employerPf = pf
        val employeePf = pf

        val gratuity = if (inputs.includeGratuity) basic * salaryCfg.gratuityRate else 0.0
        val employerNps = max(0.0, min(inputs.employerNps80CCD2, ctc))
        val hra = basic * if (inputs.metro) salaryCfg.hraMetroPercent else salaryCfg.hraNonMetroPercent

        // Cash gross = payslip components; employer PF, gratuity and employer NPS are CTC-only.
        val grossCash = max(0.0, ctc - employerPf - gratuity - employerNps)
        // Never return a negative component: when basic + HRA don't fit in cash gross, clamp
        // special allowance to 0 (structureClamped becomes true and the UI blocks the breakdown).
        val specialAllowance = max(0.0, grossCash - basic - hra)

        // 80CCD(2) is deductible up to a fraction of basic; the rest of employer NPS is taxable.
        val capRate =
            if (inputs.regime == Regime.NEW) {
                cfg.newRegime.npsEmployerCapRate
            } else {
                cfg.oldRegime.npsEmployerCapRate
            }
        val npsApplied = min(employerNps, capRate * basic)

        // Employer NPS is part of salary income, then deducted under 80CCD(2).
        val grossForTax = grossCash + employerNps
        val section80C =
            inputs.deductions.section80C +
                if (inputs.regime == Regime.OLD && inputs.includeEmployeePfIn80C) employeePf else 0.0
        val taxDeductions =
            inputs.deductions.copy(
                nps80CCD2 = npsApplied,
                section80C = section80C,
            )

        // Professional tax is deductible from salary income u/s 16(iii) in both regimes.
        // With no CTC there is no salary, so it must not create a negative take-home.
        val professionalTax = if (ctc <= 0.0) 0.0 else max(0.0, inputs.professionalTaxAnnual)

        val tax =
            TaxCalculator.calculate(
                grossIncome = grossForTax,
                regime = inputs.regime,
                financialYear = inputs.financialYear,
                ageBand = inputs.ageBand,
                deductions = taxDeductions,
                salaried = true,
                professionalTax = professionalTax,
                basicSalary = basic,
            )

        val totalDeductions = employeePf + professionalTax + tax.totalTax
        val annualInHand = grossCash - totalDeductions

        return SalaryResult(
            annualCtc = ctc,
            basic = basic,
            hra = hra,
            specialAllowance = specialAllowance,
            employerPf = employerPf,
            gratuity = gratuity,
            employerNps = employerNps,
            grossSalary = grossCash,
            employeePf = employeePf,
            professionalTax = professionalTax,
            incomeTax = tax.totalTax,
            totalDeductions = totalDeductions,
            annualInHand = annualInHand,
            nps80CCD2Applied = npsApplied,
            tax = tax,
        )
    }
}
