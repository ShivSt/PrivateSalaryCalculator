// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.model

/**
 * Product defaults and UI ranges that are not statutory values: they don't change per
 * financial year, so they stay out of [TaxData]. Statutory rates live in [SalaryConfig].
 */
object AppDefaults {
    const val BASIC_PERCENT = 50f
    const val BASIC_PERCENT_MIN = 30f
    const val BASIC_PERCENT_MAX = 60f
    const val BASIC_PERCENT_STEPS = 5
    const val METRO = true

    /** [BASIC_PERCENT] as the fraction used by the calculation models. */
    val BASIC_PERCENT_OF_CTC: Double get() = BASIC_PERCENT / 100.0
}
