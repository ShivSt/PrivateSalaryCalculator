// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
import app.shiv.salarycalc.model.AppDefaults
import app.shiv.salarycalc.model.OfferProfile
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SalaryAssumptions
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.ui.toAmount

/**
 * Editable in-memory state for one offer-comparison profile (issue #23).
 *
 * Like [CalculatorState], this lives only in memory and the system's saved-instance-state
 * bundle — nothing is written to SharedPreferences, app storage, or backups.
 */
@Stable
class OfferProfileState(
    ctc: String = "",
    basicPercent: Float = AppDefaults.BASIC_PERCENT,
    regime: Regime = Regime.NEW,
    metro: Boolean = AppDefaults.METRO,
    employerNps: String = "",
    d80c: String = "",
    d80d: String = "",
    dNps1b: String = "",
    dHome: String = "",
    dHra: String = "",
    dOther: String = "",
) {
    var ctc by mutableStateOf(ctc)
    var basicPercent by mutableFloatStateOf(basicPercent)
    var regime by mutableStateOf(regime)
    var metro by mutableStateOf(metro)
    var employerNps by mutableStateOf(employerNps)
    var d80c by mutableStateOf(d80c)
    var d80d by mutableStateOf(d80d)
    var dNps1b by mutableStateOf(dNps1b)
    var dHome by mutableStateOf(dHome)
    var dHra by mutableStateOf(dHra)
    var dOther by mutableStateOf(dOther)

    fun reset() {
        val defaults = defaults()
        ctc = defaults.ctc
        basicPercent = defaults.basicPercent
        regime = defaults.regime
        metro = defaults.metro
        employerNps = defaults.employerNps
        d80c = defaults.d80c
        d80d = defaults.d80d
        dNps1b = defaults.dNps1b
        dHome = defaults.dHome
        dHra = defaults.dHra
        dOther = defaults.dOther
    }

    /** Exchanges every field with [other] in place so saver-backed holders keep their identity (#230). */
    fun swapWith(other: OfferProfileState) {
        val snapshot = copyOf()
        applyFrom(other)
        other.applyFrom(snapshot)
    }

    private fun copyOf(): OfferProfileState =
        OfferProfileState(
            ctc = ctc,
            basicPercent = basicPercent,
            regime = regime,
            metro = metro,
            employerNps = employerNps,
            d80c = d80c,
            d80d = d80d,
            dNps1b = dNps1b,
            dHome = dHome,
            dHra = dHra,
            dOther = dOther,
        )

    private fun applyFrom(s: OfferProfileState) {
        ctc = s.ctc
        basicPercent = s.basicPercent
        regime = s.regime
        metro = s.metro
        employerNps = s.employerNps
        d80c = s.d80c
        d80d = s.d80d
        dNps1b = s.dNps1b
        dHome = s.dHome
        dHra = s.dHra
        dOther = s.dOther
    }

    fun toOfferProfile(assumptions: SalaryAssumptions): OfferProfile {
        val ctcAmount = ctc.toAmount()
        val basic = ctcAmount * basicPercent / 100.0
        val fy = assumptions.financialYear
        // Match the Salary tab: every field is clamped to the same caps, derived from the
        // shared assumptions (#103, #105) rather than fixed defaults.
        val employeePf =
            SalaryCalculator.employeePf(
                annualCtc = ctcAmount,
                basicPercentOfCtc = basicPercent / 100.0,
                pfCappedAt15k = assumptions.pfCappedAt15k,
                financialYear = fy,
            )
        val maxEmployerNps = InputLimits.employerNpsCap(basic, regime, fy)
        val max80C =
            InputLimits.section80CInputCap(
                employeePf = employeePf,
                includeEmployeePf = assumptions.includeEmployeePfIn80C,
                financialYear = fy,
            )
        val max80D = InputLimits.section80DCap(assumptions.ageBand, fy)
        val max80CCD1B = InputLimits.section80CCD1BCap(fy)
        val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
        val hraPercent =
            with(TaxData.config(fy).salary) {
                if (metro) hraMetroPercent else hraNonMetroPercent
            }
        val salaryHra = basic * hraPercent
        val maxHra = salaryHra.takeIf { it > 0.0 } ?: InputLimits.MAX_ANNUAL_AMOUNT
        return OfferProfile(
            annualCtc = ctcAmount,
            basicPercentOfCtc = basicPercent / 100.0,
            regime = regime,
            metro = metro,
            employerNps80CCD2 = employerNps.toAmount().coerceAtMost(maxEmployerNps),
            // Hidden Old-regime entries are preserved on this state object, but only passed
            // to the calculator when this offer is actually on the Old Regime.
            deductions =
                if (regime == Regime.OLD) {
                    TaxDeductions(
                        section80C = d80c.toAmount().coerceAtMost(max80C),
                        section80D = d80d.toAmount().coerceAtMost(max80D),
                        nps80CCD1B = dNps1b.toAmount().coerceAtMost(max80CCD1B),
                        homeLoanInterest = dHome.toAmount().coerceAtMost(maxHomeLoan),
                        hraExemption = dHra.toAmount().coerceAtMost(maxHra),
                        otherDeductions = dOther.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT),
                    )
                } else {
                    TaxDeductions()
                },
        )
    }

    companion object {
        /** Cold-start values, shared by construction and [reset]. */
        fun defaults(): OfferProfileState = OfferProfileState()

        /**
         * Keyed saver: fields are stored by name, so adding one cannot shift the others.
         */
        fun saver(): Saver<OfferProfileState, Any> =
            Saver(
                save = { s ->
                    mapOf(
                        KEY_CTC to s.ctc,
                        KEY_BASIC_PERCENT to s.basicPercent,
                        KEY_REGIME to s.regime.name,
                        KEY_METRO to s.metro,
                        KEY_EMPLOYER_NPS to s.employerNps,
                        KEY_80C to s.d80c,
                        KEY_80D to s.d80d,
                        KEY_NPS_1B to s.dNps1b,
                        KEY_HOME to s.dHome,
                        KEY_HRA to s.dHra,
                        KEY_OTHER to s.dOther,
                    )
                },
                restore = { saved ->
                    when (saved) {
                        is Map<*, *> -> {
                            OfferProfileState(
                                ctc = saved[KEY_CTC] as? String ?: "",
                                basicPercent =
                                    saved[KEY_BASIC_PERCENT] as? Float
                                        ?: AppDefaults.BASIC_PERCENT,
                                regime =
                                    (saved[KEY_REGIME] as? String)
                                        ?.let { Regime.valueOf(it) } ?: Regime.NEW,
                                metro = saved[KEY_METRO] as? Boolean ?: AppDefaults.METRO,
                                employerNps = saved[KEY_EMPLOYER_NPS] as? String ?: "",
                                d80c = saved[KEY_80C] as? String ?: "",
                                d80d = saved[KEY_80D] as? String ?: "",
                                dNps1b = saved[KEY_NPS_1B] as? String ?: "",
                                dHome = saved[KEY_HOME] as? String ?: "",
                                dHra = saved[KEY_HRA] as? String ?: "",
                                dOther = saved[KEY_OTHER] as? String ?: "",
                            )
                        }

                        else -> {
                            null
                        }
                    }
                },
            )

        private const val KEY_CTC = "ctc"
        private const val KEY_BASIC_PERCENT = "basicPercent"
        private const val KEY_REGIME = "regime"
        private const val KEY_METRO = "metro"
        private const val KEY_EMPLOYER_NPS = "employerNps"
        private const val KEY_80C = "d80c"
        private const val KEY_80D = "d80d"
        private const val KEY_NPS_1B = "dNps1b"
        private const val KEY_HOME = "dHome"
        private const val KEY_HRA = "dHra"
        private const val KEY_OTHER = "dOther"
    }
}
