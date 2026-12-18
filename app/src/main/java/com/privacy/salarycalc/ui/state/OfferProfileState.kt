package com.privacy.salarycalc.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import com.privacy.salarycalc.model.OfferProfile
import com.privacy.salarycalc.model.Regime
import com.privacy.salarycalc.model.TaxDeductions
import com.privacy.salarycalc.ui.toAmount

/**
 * Editable in-memory state for one offer-comparison profile (issue #23).
 *
 * Like [CalculatorState], this lives only in memory and the system's saved-instance-state
 * bundle — nothing is written to SharedPreferences, app storage, or backups.
 */
@Stable
class OfferProfileState(
    ctc: String = "",
    basicPercent: Float = 50f,
    regime: Regime = Regime.NEW,
    metro: Boolean = true,
    d80c: String = "",
    d80d: String = "",
    dNps1b: String = "",
    dHome: String = "",
    dHra: String = "",
    dOther: String = ""
) {
    var ctc by mutableStateOf(ctc)
    var basicPercent by mutableStateOf(basicPercent)
    var regime by mutableStateOf(regime)
    var metro by mutableStateOf(metro)
    var d80c by mutableStateOf(d80c)
    var d80d by mutableStateOf(d80d)
    var dNps1b by mutableStateOf(dNps1b)
    var dHome by mutableStateOf(dHome)
    var dHra by mutableStateOf(dHra)
    var dOther by mutableStateOf(dOther)

    fun reset() {
        ctc = ""
        basicPercent = 50f
        regime = Regime.NEW
        metro = true
        d80c = ""
        d80d = ""
        dNps1b = ""
        dHome = ""
        dHra = ""
        dOther = ""
    }

    fun toOfferProfile(): OfferProfile = OfferProfile(
        annualCtc = ctc.toAmount(),
        basicPercentOfCtc = basicPercent / 100.0,
        regime = regime,
        metro = metro,
        // Hidden Old-regime entries are preserved on this state object, but only passed
        // to the calculator when this offer is actually on the Old Regime.
        deductions = if (regime == Regime.OLD) {
            TaxDeductions(
                section80C = d80c.toAmount(),
                section80D = d80d.toAmount(),
                nps80CCD1B = dNps1b.toAmount(),
                homeLoanInterest = dHome.toAmount(),
                hraExemption = dHra.toAmount(),
                otherDeductions = dOther.toAmount()
            )
        } else {
            TaxDeductions()
        }
    )

    companion object {
        fun saver(): Saver<OfferProfileState, Any> = listSaver(
            save = { s ->
                listOf(
                    s.ctc, s.basicPercent, s.regime.name, s.metro,
                    s.d80c, s.d80d, s.dNps1b, s.dHome, s.dHra, s.dOther
                )
            },
            restore = { v ->
                OfferProfileState(
                    ctc = v[0] as String,
                    basicPercent = v[1] as Float,
                    regime = Regime.valueOf(v[2] as String),
                    metro = v[3] as Boolean,
                    d80c = v[4] as String,
                    d80d = v[5] as String,
                    dNps1b = v[6] as String,
                    dHome = v[7] as String,
                    dHra = v[8] as String,
                    dOther = v[9] as String
                )
            }
        )
    }
}
