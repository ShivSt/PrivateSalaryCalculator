package com.privacy.salarycalc.ui

import android.content.Context
import com.privacy.salarycalc.R
import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.model.SalaryResult
import com.privacy.salarycalc.model.TaxResult

/**
 * Plain-text summary of a salary estimate, for the user-initiated copy/share actions.
 * The UI uses the [Context] overload so every label comes from `strings.xml`; this pure
 * overload keeps the original English output available to JVM unit tests.
 */
fun buildSalarySummary(inputs: SalaryInputs, result: SalaryResult): String {
    return listOf(
        "Salary estimate — FY ${result.tax.financialYear.label} (${inputs.regime.label})",
        "",
        "Annual CTC: ${formatInr(result.annualCtc)}",
        "Gross salary: ${formatInr(result.grossSalary)}",
        "Employee PF: ${formatInr(result.employeePf)}",
        "Professional tax: ${formatInr(result.professionalTax)}",
        "Income tax (TDS): ${formatInr(result.incomeTax)}",
        "Annual in-hand: ${formatInr(result.annualInHand)}",
        "Monthly in-hand: ${formatInr(result.monthlyInHand)}",
        "Effective tax rate on gross: ${formatDecimal(result.tax.effectiveRate)}%",
        "",
        "Estimate only — not tax advice."
    ).joinToString("\n")
}

/** Localised salary summary for the Copy / Share actions. */
fun buildSalarySummary(context: Context, inputs: SalaryInputs, result: SalaryResult): String {
    return listOf(
        context.getString(
            R.string.summary_salary_title,
            result.tax.financialYear.label,
            context.getString(inputs.regime.labelRes())
        ),
        "",
        context.getString(R.string.summary_annual_ctc, formatInr(result.annualCtc)),
        context.getString(R.string.summary_gross_salary, formatInr(result.grossSalary)),
        context.getString(R.string.summary_employee_pf, formatInr(result.employeePf)),
        context.getString(
            R.string.summary_professional_tax,
            formatInr(result.professionalTax)
        ),
        context.getString(R.string.summary_income_tax_tds, formatInr(result.incomeTax)),
        context.getString(R.string.summary_annual_in_hand, formatInr(result.annualInHand)),
        context.getString(R.string.summary_monthly_in_hand, formatInr(result.monthlyInHand)),
        context.getString(
            R.string.summary_effective_tax_rate_gross,
            formatDecimal(result.tax.effectiveRate)
        ),
        "",
        context.getString(R.string.summary_disclaimer)
    ).joinToString("\n")
}

/**
 * Plain-text summary of an income-tax estimate, for the user-initiated copy/share actions.
 * The UI uses the [Context] overload so every label comes from `strings.xml`; this pure
 * overload keeps the original English output available to JVM unit tests.
 */
fun buildTaxSummary(result: TaxResult): String {
    val lines = mutableListOf(
        "Income tax estimate — FY ${result.financialYear.label} (${result.regime.label})",
        "",
        "Gross income: ${formatInr(result.grossIncome)}",
        "Total deductions: ${formatInr(result.totalDeductions)}",
        "Taxable income: ${formatInr(result.taxableIncome)}",
        "Tax before rebate: ${formatInr(result.taxBeforeRebate)}"
    )
    if (result.rebate87A > 0) lines.add("Rebate u/s 87A: ${formatInr(result.rebate87A)}")
    if (result.surcharge > 0) lines.add("Surcharge: ${formatInr(result.surcharge)}")
    lines.add("Health & education cess: ${formatInr(result.cess)}")
    lines.add("Total tax (annual): ${formatInr(result.totalTax)}")
    lines.add("Per month: ${formatInr(result.monthlyTax)}")
    lines.add("Effective rate on gross: ${formatDecimal(result.effectiveRate, 2)}%")
    lines.add("")
    lines.add("Estimate only — not tax advice.")
    return lines.joinToString("\n")
}

/** Localised income-tax summary for the Copy / Share actions. */
fun buildTaxSummary(context: Context, result: TaxResult): String {
    val lines = mutableListOf(
        context.getString(
            R.string.summary_tax_title,
            result.financialYear.label,
            context.getString(result.regime.labelRes())
        ),
        "",
        context.getString(R.string.summary_gross_income, formatInr(result.grossIncome)),
        context.getString(
            R.string.summary_total_deductions,
            formatInr(result.totalDeductions)
        ),
        context.getString(R.string.summary_taxable_income, formatInr(result.taxableIncome)),
        context.getString(
            R.string.summary_tax_before_rebate,
            formatInr(result.taxBeforeRebate)
        )
    )
    if (result.rebate87A > 0) {
        lines.add(context.getString(R.string.summary_rebate_87a, formatInr(result.rebate87A)))
    }
    if (result.surcharge > 0) {
        lines.add(context.getString(R.string.summary_surcharge, formatInr(result.surcharge)))
    }
    lines.add(context.getString(R.string.summary_cess, formatInr(result.cess)))
    lines.add(context.getString(R.string.summary_total_tax_annual, formatInr(result.totalTax)))
    lines.add(context.getString(R.string.summary_per_month, formatInr(result.monthlyTax)))
    lines.add(
        context.getString(
            R.string.summary_effective_rate_gross,
            formatDecimal(result.effectiveRate, 2)
        )
    )
    lines.add("")
    lines.add(context.getString(R.string.summary_disclaimer))
    return lines.joinToString("\n")
}
