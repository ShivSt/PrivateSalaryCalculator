// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import kotlin.math.max
import kotlin.math.min

/** Itemised 80C totals compared with the statutory cap. All amounts are annual (₹). */
data class Section80CSummary(
    val employeePf: Double,
    val nonEmployeePfTotal: Double,
    val total: Double,
    val cap: Double,
    val eligible: Double,
    val remaining: Double,
) {
    val overCap: Double get() = max(0.0, total - cap)
    val withinCap: Boolean get() = total <= cap
}

/** Pure logic for the 80C tracker (issue #22). */
object Section80CTracker {
    fun summarize(
        employeePf: Double = 0.0,
        includeEmployeePf: Boolean = true,
        ppf: Double = 0.0,
        elss: Double = 0.0,
        lifeInsurance: Double = 0.0,
        tuitionFees: Double = 0.0,
        homeLoanPrincipal: Double = 0.0,
        other: Double = 0.0,
        cap: Double,
    ): Section80CSummary {
        val epf = if (includeEmployeePf) max(0.0, employeePf) else 0.0
        val nonEpf =
            max(0.0, ppf) +
                max(0.0, elss) +
                max(0.0, lifeInsurance) +
                max(0.0, tuitionFees) +
                max(0.0, homeLoanPrincipal) +
                max(0.0, other)
        val total = epf + nonEpf
        val safeCap = max(0.0, cap)
        return Section80CSummary(
            employeePf = epf,
            nonEmployeePfTotal = nonEpf,
            total = total,
            cap = safeCap,
            eligible = min(total, safeCap),
            remaining = max(0.0, safeCap - total),
        )
    }
}
