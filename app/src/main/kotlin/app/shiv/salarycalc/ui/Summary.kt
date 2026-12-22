// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import android.content.Context
import app.shiv.salarycalc.R
import app.shiv.salarycalc.logic.OfferComparison
import app.shiv.salarycalc.logic.OfferResult
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryInputs
import app.shiv.salarycalc.model.SalaryResult
import app.shiv.salarycalc.model.TaxResult

/** Localised salary summary for the Copy / Share actions. */
fun buildSalarySummary(
    context: Context,
    inputs: SalaryInputs,
    result: SalaryResult,
): String =
    listOf(
        context.getString(
            R.string.summary_salary_title,
            result.tax.financialYear.label,
            context.getString(inputs.regime.labelRes()),
        ),
        "",
        context.getString(R.string.summary_annual_ctc, formatInr(result.annualCtc)),
        context.getString(R.string.summary_gross_salary, formatInr(result.grossSalary)),
        context.getString(R.string.summary_employee_pf, formatInr(result.employeePf)),
        context.getString(
            R.string.summary_professional_tax,
            formatInr(result.professionalTax),
        ),
        context.getString(R.string.summary_income_tax_tds, formatInr(result.incomeTax)),
        context.getString(R.string.summary_annual_in_hand, formatInr(result.annualInHand)),
        context.getString(R.string.summary_monthly_in_hand, formatInr(result.monthlyInHand)),
        context.getString(
            R.string.summary_effective_tax_rate_gross,
            formatDecimal(result.tax.effectiveRate),
        ),
        "",
        context.getString(R.string.summary_disclaimer),
    ).joinToString("\n")

/** Localised income-tax summary for the Copy / Share actions. */
fun buildTaxSummary(
    context: Context,
    result: TaxResult,
): String {
    val lines =
        mutableListOf(
            context.getString(
                R.string.summary_tax_title,
                result.financialYear.label,
                context.getString(result.regime.labelRes()),
            ),
            "",
            context.getString(R.string.summary_gross_income, formatInr(result.grossIncome)),
            context.getString(
                R.string.summary_total_deductions,
                formatInr(result.totalDeductions),
            ),
            context.getString(R.string.summary_taxable_income, formatInr(result.taxableIncome)),
            context.getString(
                R.string.summary_tax_before_rebate,
                formatInr(result.taxBeforeRebate),
            ),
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
            formatDecimal(result.effectiveRate, 2),
        ),
    )
    lines.add("")
    lines.add(context.getString(R.string.summary_disclaimer))
    return lines.joinToString("\n")
}

/** Localised comparison summary for the Copy / Share actions on the Compare tab. */
fun buildCompareSummary(
    context: Context,
    comparison: OfferComparison,
): String {
    val lines =
        mutableListOf(
            context.getString(
                R.string.summary_compare_title,
                comparison.offerA.result.tax.financialYear.label,
            ),
            "",
        )

    fun addOffer(
        label: String,
        offer: OfferResult,
    ) {
        val profile = offer.profile
        val result = offer.result
        lines.add(label)
        lines.add(context.getString(R.string.summary_annual_ctc, formatInr(profile.annualCtc)))
        lines.add(
            context.getString(
                R.string.summary_compare_basic_percent,
                formatBasicPercent(profile.basicPercentOfCtc),
            ),
        )
        lines.add(
            context.getString(
                R.string.summary_compare_regime,
                context.getString(profile.regime.labelRes()),
            ),
        )
        lines.add(
            context.getString(
                R.string.summary_compare_city,
                context.getString(
                    if (profile.metro) {
                        R.string.summary_compare_metro
                    } else {
                        R.string.summary_compare_non_metro
                    },
                ),
            ),
        )
        if (profile.employerNps80CCD2 > 0.0) {
            lines.add(
                context.getString(
                    R.string.summary_compare_employer_nps,
                    formatInr(profile.employerNps80CCD2),
                ),
            )
        }
        if (profile.regime == Regime.OLD) {
            val d = profile.deductions
            if (d.section80C > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_section_80c,
                        formatInr(d.section80C),
                    ),
                )
            }
            if (d.section80D > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_section_80d,
                        formatInr(d.section80D),
                    ),
                )
            }
            if (d.nps80CCD1B > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_nps_80ccd1b,
                        formatInr(d.nps80CCD1B),
                    ),
                )
            }
            if (d.homeLoanInterest > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_home_loan,
                        formatInr(d.homeLoanInterest),
                    ),
                )
            }
            if (d.hraExemption > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_hra,
                        formatInr(d.hraExemption),
                    ),
                )
            }
            if (d.otherDeductions > 0.0) {
                lines.add(
                    context.getString(
                        R.string.summary_compare_other_deductions,
                        formatInr(d.otherDeductions),
                    ),
                )
            }
        }
        lines.add(
            context.getString(R.string.summary_monthly_in_hand, formatInr(result.monthlyInHand)),
        )
        lines.add(
            context.getString(R.string.summary_annual_in_hand, formatInr(result.annualInHand)),
        )
        lines.add(
            context.getString(R.string.summary_compare_income_tax, formatInr(result.incomeTax)),
        )
        lines.add("")
    }
    addOffer(context.getString(R.string.compare_offer_a), comparison.offerA)
    addOffer(context.getString(R.string.compare_offer_b), comparison.offerB)
    lines.add(compareVerdictLocalized(context, comparison))
    lines.add("")
    val monthlyDiffLabel = context.getString(R.string.compare_row_monthly_diff)
    val annualDiffLabel = context.getString(R.string.compare_row_annual_diff)
    val taxDiffLabel = context.getString(R.string.compare_row_tax_diff)
    lines.add(
        monthlyDiffLabel + ": " +
            formatSignedInr(context, comparison.monthlyInHandDifference),
    )
    lines.add(
        annualDiffLabel + ": " +
            formatSignedInr(context, comparison.annualInHandDifference),
    )
    lines.add(
        taxDiffLabel + ": " +
            formatSignedInr(context, comparison.annualTaxDifference),
    )
    lines.add("")
    lines.add(context.getString(R.string.summary_disclaimer))
    return lines.joinToString("\n")
}

private fun formatBasicPercent(fractionOfCtc: Double): String = formatDecimal(fractionOfCtc * 100.0, 1).trimEnd('0').trimEnd('.')

private fun formatSignedInr(
    context: Context,
    value: Double,
): String =
    when {
        value > 0 -> context.getString(R.string.value_positive, formatInr(value))
        value < 0 -> context.getString(R.string.value_negative, formatInr(-value))
        else -> formatInr(0.0)
    }

private fun compareVerdictLocalized(
    context: Context,
    comparison: OfferComparison,
): String {
    val diffAnnual = comparison.annualInHandDifference
    val diffMonthly = comparison.monthlyInHandDifference
    return when {
        diffAnnual > 0 -> {
            context.getString(
                R.string.compare_verdict_b_more,
                formatInr(diffAnnual),
                formatInr(diffMonthly),
            )
        }

        diffAnnual < 0 -> {
            context.getString(
                R.string.compare_verdict_a_more,
                formatInr(-diffAnnual),
                formatInr(-diffMonthly),
            )
        }

        else -> {
            context.getString(R.string.compare_verdict_same)
        }
    }
}
