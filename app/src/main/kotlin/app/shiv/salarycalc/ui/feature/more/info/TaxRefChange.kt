// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.info

import androidx.annotation.StringRes
import app.shiv.salarycalc.R
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.ui.formatInr
import kotlin.math.roundToInt

/** One changed statutory value between consecutive financial years (#241). */
internal data class TaxRefChange(
    @StringRes val labelRes: Int,
    val before: String,
    val after: String,
)

/** Pure, generic diff of slabs, rebates, standard deduction, surcharge/cess and caps. */
internal fun taxReferenceChanges(
    fy: FinancialYear,
    regime: Regime,
): List<TaxRefChange> {
    val index = FinancialYear.entries.indexOf(fy)
    if (index <= 0) return emptyList()
    return diffConfigs(TaxData.config(FinancialYear.entries[index - 1]), TaxData.config(fy), regime)
}

internal fun diffConfigs(
    previous: FyConfig,
    current: FyConfig,
    regime: Regime,
): List<TaxRefChange> {
    val changes = mutableListOf<TaxRefChange>()

    fun add(
        @StringRes labelRes: Int,
        before: String,
        after: String,
    ) {
        if (before != after) changes += TaxRefChange(labelRes, before, after)
    }

    add(R.string.tax_ref_sub_income_slabs, slabsSummary(previous, regime), slabsSummary(current, regime))
    if (regime == Regime.NEW) {
        add(R.string.tax_ref_standard_deduction, inr(previous.newRegime.standardDeduction), inr(current.newRegime.standardDeduction))
        add(R.string.tax_ref_rebate_limit, inr(previous.newRegime.rebateTaxableLimit), inr(current.newRegime.rebateTaxableLimit))
        add(R.string.tax_ref_employer_nps_cap, pct(previous.newRegime.npsEmployerCapRate), pct(current.newRegime.npsEmployerCapRate))
    } else {
        val a = previous.oldRegime
        val b = current.oldRegime
        add(R.string.tax_ref_standard_deduction, inr(a.standardDeduction), inr(b.standardDeduction))
        add(R.string.tax_ref_rebate_limit, inr(a.rebateTaxableLimit), inr(b.rebateTaxableLimit))
        add(R.string.tax_ref_80c_max, inr(a.cap80C), inr(b.cap80C))
        add(R.string.tax_ref_80d_max, "${inr(a.cap80D)} / ${inr(a.cap80DSenior)}", "${inr(b.cap80D)} / ${inr(b.cap80DSenior)}")
        add(R.string.tax_ref_nps_1b_max, inr(a.cap80CCD1B), inr(b.cap80CCD1B))
        add(R.string.tax_ref_home_loan_max, inr(a.capHomeLoanInterest), inr(b.capHomeLoanInterest))
        add(R.string.tax_ref_employer_nps_cap, pct(a.npsEmployerCapRate), pct(b.npsEmployerCapRate))
        add(R.string.tax_ref_basic_exemption, inr(a.exemptionBelow60), inr(b.exemptionBelow60))
    }
    add(R.string.tax_ref_cess, pct(previous.cessRate), pct(current.cessRate))
    add(R.string.tax_ref_new_surcharge_cap, pct(previous.newRegimeSurchargeCap), pct(current.newRegimeSurchargeCap))
    add(
        R.string.tax_ref_surcharge,
        previous.surchargeBands.joinToString { "${pct(it.rate)} > ${formatInr(it.incomeAbove)}" },
        current.surchargeBands.joinToString { "${pct(it.rate)} > ${formatInr(it.incomeAbove)}" },
    )
    return changes
}

private fun inr(value: Double): String = formatInr(value)

private fun pct(rate: Double): String = "${(rate * 100.0).roundToInt()}%"

private fun slabsSummary(
    cfg: FyConfig,
    regime: Regime,
): String {
    val slabs = if (regime == Regime.NEW) cfg.newRegime.slabs else oldSlabs(cfg)
    return expandSlabs(slabs).joinToString { (from, to, rate) ->
        val range = if (to == null) "${formatInr(from)}+" else "${formatInr(from)}–${formatInr(to)}"
        "$range:${pct(rate)}"
    }
}
