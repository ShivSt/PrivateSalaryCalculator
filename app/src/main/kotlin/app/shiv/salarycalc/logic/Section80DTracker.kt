// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import kotlin.math.max
import kotlin.math.min

/**
 * Split section 80D summary for the More-tab helper card (#228).
 *
 * Self/family and parents have independent caps; the ₹5,000 preventive check-up
 * sub-limit is allocated to any remaining room in those caps.
 */
data class Section80DSummary(
    val selfCap: Double,
    val parentsCap: Double,
    val selfBase: Double,
    val parentsBase: Double,
    val preventiveEntered: Double,
    val preventiveApplied: Double,
    val selfApplied: Double,
    val parentsApplied: Double,
    val total: Double,
) {
    val combinedCap: Double get() = selfCap + parentsCap
    val remaining: Double get() = max(0.0, combinedCap - total)
    val overCap: Double get() = max(0.0, selfBase - selfCap) + max(0.0, parentsBase - parentsCap)
    val withinCap: Boolean get() = overCap == 0.0 && preventiveEntered <= InputLimits.SECTION_80D_PREVENTIVE_CAP
}

/** Pure logic for the split 80D helper (issue #228). All amounts are annual (₹). */
object Section80DTracker {
    fun summarize(
        self: Double = 0.0,
        parents: Double = 0.0,
        parentsSenior: Boolean = false,
        preventiveCheckup: Double = 0.0,
        ageBand: AgeBand,
        financialYear: FinancialYear,
    ): Section80DSummary {
        val selfCap = InputLimits.section80DCap(ageBand, financialYear)
        val parentsCap = InputLimits.section80DParentsCap(parentsSenior, financialYear)
        val selfBase = min(max(0.0, self), selfCap)
        val parentsBase = min(max(0.0, parents), parentsCap)
        val preventive = min(max(0.0, preventiveCheckup), InputLimits.SECTION_80D_PREVENTIVE_CAP)
        val selfPrev = min(preventive, max(0.0, selfCap - selfBase))
        val parentsPrev = min(preventive - selfPrev, max(0.0, parentsCap - parentsBase))
        val preventiveApplied = selfPrev + parentsPrev
        return Section80DSummary(
            selfCap = selfCap,
            parentsCap = parentsCap,
            selfBase = selfBase,
            parentsBase = parentsBase,
            preventiveEntered = max(0.0, preventiveCheckup),
            preventiveApplied = preventiveApplied,
            selfApplied = selfBase + selfPrev,
            parentsApplied = parentsBase + parentsPrev,
            total = selfBase + parentsBase + preventiveApplied,
        )
    }
}
