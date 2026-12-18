package com.privacy.salarycalc.logic

import kotlin.math.max
import kotlin.math.min

/** Breakdown of the HRA exemption under section 10(13A). All amounts are annual (₹). */
data class HraBreakdown(
    val actualHraReceived: Double,
    val percentOfBasic: Double,
    val rentMinusTenPercentOfBasic: Double,
    val exemption: Double,
    val metro: Boolean
)

/**
 * HRA exemption calculator (issue #21).
 *
 * Exemption = min(actual HRA received, 50% of basic for metro or 40% for non-metro,
 * rent paid − 10% of basic), never negative.
 */
object HraCalculator {
    const val METRO_BASIC_PERCENT = 0.50
    const val NON_METRO_BASIC_PERCENT = 0.40

    fun breakdown(
        rentPaid: Double,
        basicSalary: Double,
        hraReceived: Double,
        metro: Boolean
    ): HraBreakdown {
        val rent = max(0.0, rentPaid)
        val basic = max(0.0, basicSalary)
        val hra = max(0.0, hraReceived)
        val basicLimit = basic * if (metro) METRO_BASIC_PERCENT else NON_METRO_BASIC_PERCENT
        val rentLimit = max(0.0, rent - 0.10 * basic)
        val exemption = max(0.0, min(hra, min(basicLimit, rentLimit)))
        return HraBreakdown(
            actualHraReceived = hra,
            percentOfBasic = basicLimit,
            rentMinusTenPercentOfBasic = rentLimit,
            exemption = exemption,
            metro = metro
        )
    }

    fun exemption(
        rentPaid: Double,
        basicSalary: Double,
        hraReceived: Double,
        metro: Boolean
    ): Double = breakdown(rentPaid, basicSalary, hraReceived, metro).exemption
}
