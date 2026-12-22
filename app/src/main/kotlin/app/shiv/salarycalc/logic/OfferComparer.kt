// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.SalaryResult

/** An offer profile together with its calculated salary/tax result. */
data class OfferResult(
    val profile: OfferProfile,
    val result: SalaryResult,
)

/** Two offers compared like-for-like. Differences are B minus A. */
data class OfferComparison(
    val offerA: OfferResult,
    val offerB: OfferResult,
) {
    val annualInHandDifference: Double get() = offerB.result.annualInHand - offerA.result.annualInHand
    val monthlyInHandDifference: Double get() = offerB.result.monthlyInHand - offerA.result.monthlyInHand
    val annualTaxDifference: Double get() = offerB.result.incomeTax - offerA.result.incomeTax
}

/** Pure side-by-side offer comparison (issue #23), built on [SalaryCalculator]. */
object OfferComparer {
    fun evaluate(
        profile: OfferProfile,
        assumptions: SalaryAssumptions,
    ): OfferResult = OfferResult(profile, SalaryCalculator.calculate(profile.toSalaryInputs(assumptions)))

    fun compare(
        offerA: OfferProfile,
        offerB: OfferProfile,
        assumptions: SalaryAssumptions,
    ): OfferComparison =
        OfferComparison(
            evaluate(offerA, assumptions),
            evaluate(offerB, assumptions),
        )
}
