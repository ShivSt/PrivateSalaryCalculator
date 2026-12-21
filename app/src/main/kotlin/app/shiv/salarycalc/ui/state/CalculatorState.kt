package app.shiv.salarycalc.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.AppDefaults
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.TaxData

/**
 * All calculator inputs, hoisted above the tabs so that:
 *  - shared fields (FY, regime, age group, professional tax, old-regime deductions and the
 *    employee-PF-in-80C toggle) stay in sync between the Salary and Income Tax tabs, and
 *  - each tab keeps its own inputs (and scroll/expansion state) when switching tabs.
 *
 * Everything lives in memory and the system's saved-instance-state bundle only — nothing is
 * written to app storage, SharedPreferences, or backups. Clearing the app from recents (or a
 * cold start) resets everything to defaults.
 *
 * Tab-specific fields: Salary tab owns [ctc], [basicPercent], [metro], [pfCapped], [gratuity]
 * and [employerNps]; Income Tax tab owns [income], [salaried], [dNps2] and [taxBasic]; the Old-regime
 * helper cards own the HRA calculator fields ([hraRent], [hraBasic], [hraReceived],
 * [hraMetro]) and the itemised 80C tracker fields ([c80Ppf], [c80Elss], [c80Life],
 * [c80Tuition], [c80HomePrincipal], [c80Other]).
 */
@Stable
class CalculatorState(
    // Shared across tabs
    fy: FinancialYear = FinancialYear.latest,
    regime: Regime = Regime.NEW,
    ageBand: AgeBand = AgeBand.BELOW_60,
    proTax: String = TaxData.config(fy).salary.professionalTaxDefault.toLong().toString(),
    d80c: String = "",
    d80d: String = "",
    dNps1b: String = "",
    dHome: String = "",
    dHra: String = "",
    dOther: String = "",
    pfIn80c: Boolean = true,
    // Salary tab
    ctc: String = "",
    basicPercent: Float = AppDefaults.BASIC_PERCENT,
    metro: Boolean = AppDefaults.METRO,
    pfCapped: Boolean = false,
    gratuity: Boolean = false,
    employerNps: String = "",
    // Income Tax tab
    income: String = "",
    salaried: Boolean = true,
    dNps2: String = "",
    taxBasic: String = "",
    // HRA exemption calculator (Old regime helper)
    hraRent: String = "",
    hraBasic: String = "",
    hraReceived: String = "",
    hraMetro: Boolean = true,
    // Itemised 80C tracker (Old regime helper)
    c80Ppf: String = "",
    c80Elss: String = "",
    c80Life: String = "",
    c80Tuition: String = "",
    c80HomePrincipal: String = "",
    c80Other: String = ""
) {
    // Shared across tabs
    var fy by mutableStateOf(fy)
    var regime by mutableStateOf(regime)
    var ageBand by mutableStateOf(ageBand)
    var proTax by mutableStateOf(proTax)
    var d80c by mutableStateOf(d80c)
    var d80d by mutableStateOf(d80d)
    var dNps1b by mutableStateOf(dNps1b)
    var dHome by mutableStateOf(dHome)
    var dHra by mutableStateOf(dHra)
    var dOther by mutableStateOf(dOther)
    var pfIn80c by mutableStateOf(pfIn80c)

    // Salary tab
    var ctc by mutableStateOf(ctc)
    var basicPercent by mutableStateOf(basicPercent)
    var metro by mutableStateOf(metro)
    var pfCapped by mutableStateOf(pfCapped)
    var gratuity by mutableStateOf(gratuity)
    var employerNps by mutableStateOf(employerNps)

    // Income Tax tab
    var income by mutableStateOf(income)
    var salaried by mutableStateOf(salaried)
    var dNps2 by mutableStateOf(dNps2)
    var taxBasic by mutableStateOf(taxBasic)

    // HRA exemption calculator (Old regime helper)
    var hraRent by mutableStateOf(hraRent)
    var hraBasic by mutableStateOf(hraBasic)
    var hraReceived by mutableStateOf(hraReceived)
    var hraMetro by mutableStateOf(hraMetro)

    // Itemised 80C tracker (Old regime helper)
    var c80Ppf by mutableStateOf(c80Ppf)
    var c80Elss by mutableStateOf(c80Elss)
    var c80Life by mutableStateOf(c80Life)
    var c80Tuition by mutableStateOf(c80Tuition)
    var c80HomePrincipal by mutableStateOf(c80HomePrincipal)
    var c80Other by mutableStateOf(c80Other)

    /**
     * Restores only the Salary tab's own inputs to their cold-start defaults. Shared
     * settings (financial year, regime, age band, professional tax, deductions, PF-in-80C)
     * and the Income Tax tab's inputs are kept. In-memory only.
     */
    fun resetSalaryInputs() {
        ctc = ""
        basicPercent = AppDefaults.BASIC_PERCENT
        metro = AppDefaults.METRO
        pfCapped = false
        gratuity = false
        employerNps = ""
    }

    /**
     * Restores only the Income Tax tab's own inputs (including the HRA and 80C helpers)
     * to their cold-start defaults. Shared settings and the Salary tab's inputs are kept.
     * In-memory only.
     */
    fun resetTaxInputs() {
        income = ""
        salaried = true
        dNps2 = ""
        taxBasic = ""
        // HRA exemption calculator (Old regime helper)
        hraRent = ""
        hraBasic = ""
        hraReceived = ""
        hraMetro = true
        // Itemised 80C tracker (Old regime helper)
        c80Ppf = ""
        c80Elss = ""
        c80Life = ""
        c80Tuition = ""
        c80HomePrincipal = ""
        c80Other = ""
    }

    companion object {
        fun saver(): Saver<CalculatorState, Any> = listSaver<CalculatorState, Any>(
            save = { s ->
                listOf(
                    s.fy.name, s.regime.name, s.ageBand.name, s.proTax,
                    s.d80c, s.d80d, s.dNps1b, s.dHome, s.dHra, s.dOther, s.pfIn80c,
                    s.ctc, s.basicPercent, s.metro, s.pfCapped, s.gratuity, s.employerNps,
                    s.income, s.salaried, s.dNps2,
                    s.hraRent, s.hraBasic, s.hraReceived, s.hraMetro,
                    s.c80Ppf, s.c80Elss, s.c80Life, s.c80Tuition, s.c80HomePrincipal, s.c80Other,
                    s.taxBasic
                )
            },
            restore = { v ->
                CalculatorState(
                    fy = FinancialYear.valueOf(v[0] as String),
                    regime = Regime.valueOf(v[1] as String),
                    ageBand = AgeBand.valueOf(v[2] as String),
                    proTax = v[3] as String,
                    d80c = v[4] as String,
                    d80d = v[5] as String,
                    dNps1b = v[6] as String,
                    dHome = v[7] as String,
                    dHra = v[8] as String,
                    dOther = v[9] as String,
                    pfIn80c = v[10] as Boolean,
                    ctc = v[11] as String,
                    basicPercent = v[12] as Float,
                    metro = v[13] as Boolean,
                    pfCapped = v[14] as Boolean,
                    gratuity = v[15] as Boolean,
                    employerNps = v[16] as String,
                    income = v[17] as String,
                    salaried = v[18] as Boolean,
                    dNps2 = v[19] as String,
                    hraRent = v.getOrNull(20) as? String ?: "",
                    hraBasic = v.getOrNull(21) as? String ?: "",
                    hraReceived = v.getOrNull(22) as? String ?: "",
                    hraMetro = v.getOrNull(23) as? Boolean ?: true,
                    c80Ppf = v.getOrNull(24) as? String ?: "",
                    c80Elss = v.getOrNull(25) as? String ?: "",
                    c80Life = v.getOrNull(26) as? String ?: "",
                    c80Tuition = v.getOrNull(27) as? String ?: "",
                    c80HomePrincipal = v.getOrNull(28) as? String ?: "",
                    c80Other = v.getOrNull(29) as? String ?: "",
                    taxBasic = v.getOrNull(30) as? String ?: ""
                )
            }
        )
    }
}

@Composable
fun rememberCalculatorState(): CalculatorState =
    rememberSaveable(saver = CalculatorState.saver()) { CalculatorState() }
