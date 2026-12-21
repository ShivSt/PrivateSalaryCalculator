package app.shiv.salarycalc.ui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.logic.InputLimits
import app.shiv.salarycalc.logic.SalaryCalculator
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
    basicPercent: Float = 50f,
    regime: Regime = Regime.NEW,
    metro: Boolean = true,
    employerNps: String = "",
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
    var employerNps by mutableStateOf(employerNps)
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
        employerNps = ""
        d80c = ""
        d80d = ""
        dNps1b = ""
        dHome = ""
        dHra = ""
        dOther = ""
    }

    fun toOfferProfile(assumptions: SalaryAssumptions): OfferProfile {
        val ctcAmount = ctc.toAmount()
        val basic = ctcAmount * basicPercent / 100.0
        val fy = assumptions.financialYear
        // Match the Salary tab: every field is clamped to the same caps, derived from the
        // shared assumptions (#103, #105) rather than fixed defaults.
        val employeePf = SalaryCalculator.employeePf(
            annualCtc = ctcAmount,
            basicPercentOfCtc = basicPercent / 100.0,
            pfCappedAt15k = assumptions.pfCappedAt15k,
            financialYear = fy
        )
        val maxEmployerNps = InputLimits.employerNpsCap(basic, regime, fy)
        val max80C = InputLimits.section80CInputCap(
            employeePf = employeePf,
            includeEmployeePf = assumptions.includeEmployeePfIn80C,
            financialYear = fy
        )
        val max80D = InputLimits.section80DCap(assumptions.ageBand, fy)
        val max80CCD1B = InputLimits.section80CCD1BCap(fy)
        val maxHomeLoan = InputLimits.homeLoanInterestCap(fy)
        val hraPercent = with(TaxData.config(fy).salary) {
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
            deductions = if (regime == Regime.OLD) {
                TaxDeductions(
                    section80C = d80c.toAmount().coerceAtMost(max80C),
                    section80D = d80d.toAmount().coerceAtMost(max80D),
                    nps80CCD1B = dNps1b.toAmount().coerceAtMost(max80CCD1B),
                    homeLoanInterest = dHome.toAmount().coerceAtMost(maxHomeLoan),
                    hraExemption = dHra.toAmount().coerceAtMost(maxHra),
                    otherDeductions = dOther.toAmount().coerceAtMost(InputLimits.MAX_ANNUAL_AMOUNT)
                )
            } else {
                TaxDeductions()
            }
        )
    }

    companion object {
        fun saver(): Saver<OfferProfileState, Any> = listSaver(
            save = { s ->
                listOf(
                    s.ctc, s.basicPercent, s.regime.name, s.metro,
                    s.d80c, s.d80d, s.dNps1b, s.dHome, s.dHra, s.dOther,
                    s.employerNps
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
                    dOther = v[9] as String,
                    employerNps = v.getOrNull(10) as? String ?: ""
                )
            }
        )
    }
}
