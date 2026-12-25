// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.TaxResult
import kotlin.math.roundToLong

/**
 * Integer-paise money helpers for the tax engine (#209).
 *
 * The whole tax computation runs on whole paise (`Long`) and basis points
 * (1 bp = 0.01%). Rupee amounts (`Double`, as typed by the user or stored in the per-year
 * tax data) cross this boundary once through [fromRupees]; results are converted back
 * through [toRupees] only when the [TaxResult] is assembled. No floating-point money
 * arithmetic happens in between.
 *
 * Rounding policy — every rounding step is half-up and lives in this file:
 * - Slab tax: each slab's contribution is rounded to the nearest paise (through
 *   [percentOf]); `taxBeforeRebate` is the sum of those rounded rows, so the slabwise
 *   breakup reconciles with `taxBeforeRebate` exactly.
 * - Surcharge and cess: rounded to the nearest paise ([percentOf]).
 * - Taxable income: rounded to the nearest ₹10 ([roundToTenRupees]) as required by
 *   s.288A of the Income-tax Act, 1961 (FY 2025-26) and s.516 of the Income-tax Act,
 *   2025 (FY 2026-27 onwards): ignore paise, then round to the nearest ₹10, 5 up.
 * - Final tax: [roundFinalTax], currently the nearest rupee. The statutory rounding
 *   under s.288B (FY 2025-26) and s.516 (FY 2026-27 onwards) — ignore paise, then
 *   round to the nearest ₹10, 5 up — is tracked separately in #205 and only switches
 *   [roundFinalTax] to [roundToTenRupees].
 */
internal object Paise {
    const val PER_RUPEE = 100L
    const val PERCENT = 10_000L

    /**
     * Upper bound for a single paise amount. The app caps inputs at ₹100 crore; this is
     * far above that and only keeps `amount * rate` inside [Long] range.
     */
    private const val MAX_PAISE = Long.MAX_VALUE / (PERCENT * 10L)

    /** Boundary conversion: rupee amount -> whole paise, half-up to the nearest paise. */
    fun fromRupees(rupees: Double): Long {
        if (!rupees.isFinite() || rupees <= 0.0) return 0L
        return (rupees * PER_RUPEE).roundToLong().coerceAtMost(MAX_PAISE)
    }

    /** Boundary conversion: whole paise -> rupee amount, for [TaxResult] and its rows. */
    fun toRupees(paise: Long): Double = paise.toDouble() / PER_RUPEE

    /** Boundary conversion: rate fraction (0.05 = 5%) -> basis points (500 = 5%). */
    fun rateToBasisPoints(rate: Double): Long {
        if (!rate.isFinite() || rate <= 0.0) return 0L
        return (rate * PERCENT).roundToLong()
    }

    /** Basis points as the percentage shown in the breakup, e.g. 500 bps -> 5.0. */
    fun basisPointsToPercent(rateBps: Long): Double = rateBps.toDouble() / 100.0

    /** [rateBps] percent of [amount], rounded half-up to the nearest paise. */
    fun percentOf(
        amount: Long,
        rateBps: Long,
    ): Long = halfUpDiv(amount * rateBps, PERCENT)

    /** Half-up rounding to the nearest rupee, in paise. */
    fun roundToRupee(paise: Long): Long = roundToMultiple(paise, PER_RUPEE)

    /**
     * Half-up rounding to the nearest ₹10, in paise. Equivalent to ignoring paise first
     * (s.288A for total income, s.288B / s.516 for tax).
     */
    fun roundToTenRupees(paise: Long): Long = roundToMultiple(paise, PER_RUPEE * 10L)

    /** Rounding applied to the final tax payable. See the class KDoc for #205. */
    fun roundFinalTax(paise: Long): Long = roundToRupee(paise)

    private fun roundToMultiple(
        value: Long,
        unit: Long,
    ): Long = halfUpDiv(value, unit) * unit

    private fun halfUpDiv(
        numerator: Long,
        denominator: Long,
    ): Long = (numerator + denominator / 2L) / denominator
}
