package com.privacy.salarycalc.ui

import com.privacy.salarycalc.model.SalaryInputs
import com.privacy.salarycalc.model.SalaryResult
import com.privacy.salarycalc.model.TaxResult

/** Plain-text summary of a salary estimate, for the user-initiated copy/share actions. */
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

/** Plain-text summary of an income-tax estimate, for the user-initiated copy/share actions. */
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
