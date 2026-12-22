// SPDX-License-Identifier: GPL-3.0-or-later

@file:Suppress("ktlint:standard:filename")

package app.shiv.salarycalc.model

/**
 * Statutory data for FY 2026-27 (AY 2027-28), checked against the Finance Act 2026
 * (tax year 2026-27, governed by the Income-tax Act, 2025).
 *
 * The values are unchanged from FY 2025-26, but they are written out explicitly rather
 * than copied, so a future change shows up only in this file (#146).
 */
internal val fy2026_27 =
    FyConfig(
        year = FinancialYear.FY_2026_27,
        newRegime =
            NewRegimeConfig(
                standardDeduction = 75_000.0,
                rebateTaxableLimit = 1_200_000.0,
                rebateMaxAmount = 60_000.0,
                slabs = sharedNewRegimeSlabs,
                npsEmployerCapRate = 0.14,
            ),
        oldRegime =
            OldRegimeConfig(
                standardDeduction = 50_000.0,
                rebateTaxableLimit = 500_000.0,
                rebateMaxAmount = 12_500.0,
                exemptionBelow60 = 250_000.0,
                exemptionSenior = 300_000.0,
                exemptionSuperSenior = 500_000.0,
                upperBrackets = sharedOldRegimeUpperBrackets,
                cap80C = 150_000.0,
                cap80CCD1B = 50_000.0,
                cap80D = 25_000.0,
                cap80DSenior = 50_000.0,
                capHomeLoanInterest = 200_000.0,
                npsEmployerCapRate = 0.10,
            ),
        salary =
            SalaryConfig(
                pfRate = 0.12,
                pfWageCeiling = 15_000.0,
                gratuityRate = 0.0481,
                hraMetroPercent = 0.50,
                hraNonMetroPercent = 0.40,
                hraRentBasicPercent = 0.10,
                professionalTaxDefault = 2_400.0,
                professionalTaxMax = 2_500.0,
            ),
        cessRate = 0.04,
        surchargeBands = sharedSurchargeBands,
        newRegimeSurchargeCap = 0.25,
        financeAct = "Finance Act 2026",
        taxDataUpdated = "December 2026",
    )
