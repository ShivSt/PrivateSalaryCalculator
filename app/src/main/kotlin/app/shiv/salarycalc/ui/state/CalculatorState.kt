// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.AppDefaults
import app.shiv.salarycalc.model.EmployerType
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
 * and [employerNps]; Income Tax tab owns [income], [salaried], [dNps2], [taxBasic],
 * [employerType] and [taxDa]; the Old-regime
 * helper cards own the HRA calculator fields ([hraRent], [hraBasic], [hraReceived],
 * [hraMetro]) and the itemised 80C tracker fields ([c80Ppf], [c80Elss], [c80Life],
 * [c80Tuition], [c80HomePrincipal], [c80Other]) and the split 80D helper
 * ([d80dSelf], [d80dParents], [parentsSenior], [d80dPreventive]).
 */
@Stable
class CalculatorState(
    // Shared across tabs
    fy: FinancialYear = FinancialYear.latest,
    regime: Regime = Regime.NEW,
    ageBand: AgeBand = AgeBand.BELOW_60,
    proTax: String =
        TaxData
            .config(fy)
            .salary.professionalTaxDefault
            .toLong()
            .toString(),
    d80c: String = "",
    d80d: String = "",
    d80dSelf: String = "",
    d80dParents: String = "",
    parentsSenior: Boolean = false,
    d80dPreventive: String = "",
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
    employerType: EmployerType = EmployerType.PRIVATE,
    taxDa: String = "",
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
    c80Other: String = "",
) {
    // Shared across tabs
    var fy by mutableStateOf(fy)
    var regime by mutableStateOf(regime)
    var ageBand by mutableStateOf(ageBand)
    var proTax by mutableStateOf(proTax)
    var d80c by mutableStateOf(d80c)
    private val d80dState = mutableStateOf(d80d)

    var d80d: String
        get() = d80dState.value
        set(value) {
            d80dState.value = value
            // Editing the single legacy 80D field supersedes the split helper (#228).
            d80dSelf = ""
            d80dParents = ""
            parentsSenior = false
            d80dPreventive = ""
        }
    var d80dSelf by mutableStateOf(d80dSelf)
    var d80dParents by mutableStateOf(d80dParents)
    var parentsSenior by mutableStateOf(parentsSenior)
    var d80dPreventive by mutableStateOf(d80dPreventive)
    var dNps1b by mutableStateOf(dNps1b)
    var dHome by mutableStateOf(dHome)
    var dHra by mutableStateOf(dHra)
    var dOther by mutableStateOf(dOther)
    var pfIn80c by mutableStateOf(pfIn80c)

    // Salary tab
    var ctc by mutableStateOf(ctc)
    var basicPercent by mutableFloatStateOf(basicPercent)
    var metro by mutableStateOf(metro)
    var pfCapped by mutableStateOf(pfCapped)
    var gratuity by mutableStateOf(gratuity)
    var employerNps by mutableStateOf(employerNps)

    // Income Tax tab
    var income by mutableStateOf(income)
    var salaried by mutableStateOf(salaried)
    var dNps2 by mutableStateOf(dNps2)
    var taxBasic by mutableStateOf(taxBasic)
    var employerType by mutableStateOf(employerType)
    var taxDa by mutableStateOf(taxDa)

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
        val defaults = defaults(fy)
        ctc = defaults.ctc
        basicPercent = defaults.basicPercent
        metro = defaults.metro
        pfCapped = defaults.pfCapped
        gratuity = defaults.gratuity
        employerNps = defaults.employerNps
    }

    /**
     * Restores only the Income Tax tab's own inputs (including the HRA and 80C helpers)
     * to their cold-start defaults. Shared settings and the Salary tab's inputs are kept.
     * In-memory only.
     */
    fun resetTaxInputs() {
        val defaults = defaults(fy)
        income = defaults.income
        salaried = defaults.salaried
        dNps2 = defaults.dNps2
        taxBasic = defaults.taxBasic
        employerType = defaults.employerType
        taxDa = defaults.taxDa
        hraRent = defaults.hraRent
        hraBasic = defaults.hraBasic
        hraReceived = defaults.hraReceived
        hraMetro = defaults.hraMetro
        c80Ppf = defaults.c80Ppf
        c80Elss = defaults.c80Elss
        c80Life = defaults.c80Life
        c80Tuition = defaults.c80Tuition
        c80HomePrincipal = defaults.c80HomePrincipal
        c80Other = defaults.c80Other
    }

    companion object {
        /** Cold-start values for [financialYear], shared by construction and the resets. */
        fun defaults(financialYear: FinancialYear = FinancialYear.latest): CalculatorState = CalculatorState(fy = financialYear)

        /**
         * Keyed saver: fields are stored by name, so adding one cannot shift the others.
         */
        fun saver(): Saver<CalculatorState, Any> =
            Saver(
                save = { s ->
                    mapOf(
                        KEY_FY to s.fy.name,
                        KEY_REGIME to s.regime.name,
                        KEY_AGE_BAND to s.ageBand.name,
                        KEY_PRO_TAX to s.proTax,
                        KEY_80C to s.d80c,
                        KEY_80D to s.d80d,
                        KEY_80D_SELF to s.d80dSelf,
                        KEY_80D_PARENTS to s.d80dParents,
                        KEY_PARENTS_SENIOR to s.parentsSenior,
                        KEY_80D_PREVENTIVE to s.d80dPreventive,
                        KEY_NPS_1B to s.dNps1b,
                        KEY_HOME to s.dHome,
                        KEY_HRA to s.dHra,
                        KEY_OTHER to s.dOther,
                        KEY_PF_IN_80C to s.pfIn80c,
                        KEY_CTC to s.ctc,
                        KEY_BASIC_PERCENT to s.basicPercent,
                        KEY_METRO to s.metro,
                        KEY_PF_CAPPED to s.pfCapped,
                        KEY_GRATUITY to s.gratuity,
                        KEY_EMPLOYER_NPS to s.employerNps,
                        KEY_INCOME to s.income,
                        KEY_SALARIED to s.salaried,
                        KEY_NPS_2 to s.dNps2,
                        KEY_HRA_RENT to s.hraRent,
                        KEY_HRA_BASIC to s.hraBasic,
                        KEY_HRA_RECEIVED to s.hraReceived,
                        KEY_HRA_METRO to s.hraMetro,
                        KEY_C80_PPF to s.c80Ppf,
                        KEY_C80_ELSS to s.c80Elss,
                        KEY_C80_LIFE to s.c80Life,
                        KEY_C80_TUITION to s.c80Tuition,
                        KEY_C80_HOME to s.c80HomePrincipal,
                        KEY_C80_OTHER to s.c80Other,
                        KEY_TAX_BASIC to s.taxBasic,
                        KEY_EMPLOYER_TYPE to s.employerType.name,
                        KEY_TAX_DA to s.taxDa,
                    )
                },
                restore = { saved ->
                    when (saved) {
                        is Map<*, *> -> fromMap(saved)
                        else -> null
                    }
                },
            )

        private fun fromMap(saved: Map<*, *>): CalculatorState {
            val d = defaults()
            return CalculatorState(
                fy = (saved[KEY_FY] as? String)?.let { FinancialYear.valueOf(it) } ?: d.fy,
                regime = (saved[KEY_REGIME] as? String)?.let { Regime.valueOf(it) } ?: d.regime,
                ageBand =
                    (saved[KEY_AGE_BAND] as? String)?.let { AgeBand.valueOf(it) }
                        ?: d.ageBand,
                proTax = saved[KEY_PRO_TAX] as? String ?: d.proTax,
                d80c = saved[KEY_80C] as? String ?: d.d80c,
                d80d = saved[KEY_80D] as? String ?: d.d80d,
                d80dSelf = saved[KEY_80D_SELF] as? String ?: d.d80dSelf,
                d80dParents = saved[KEY_80D_PARENTS] as? String ?: d.d80dParents,
                parentsSenior = saved[KEY_PARENTS_SENIOR] as? Boolean ?: d.parentsSenior,
                d80dPreventive = saved[KEY_80D_PREVENTIVE] as? String ?: d.d80dPreventive,
                dNps1b = saved[KEY_NPS_1B] as? String ?: d.dNps1b,
                dHome = saved[KEY_HOME] as? String ?: d.dHome,
                dHra = saved[KEY_HRA] as? String ?: d.dHra,
                dOther = saved[KEY_OTHER] as? String ?: d.dOther,
                pfIn80c = saved[KEY_PF_IN_80C] as? Boolean ?: d.pfIn80c,
                ctc = saved[KEY_CTC] as? String ?: d.ctc,
                basicPercent = saved[KEY_BASIC_PERCENT] as? Float ?: d.basicPercent,
                metro = saved[KEY_METRO] as? Boolean ?: d.metro,
                pfCapped = saved[KEY_PF_CAPPED] as? Boolean ?: d.pfCapped,
                gratuity = saved[KEY_GRATUITY] as? Boolean ?: d.gratuity,
                employerNps = saved[KEY_EMPLOYER_NPS] as? String ?: d.employerNps,
                income = saved[KEY_INCOME] as? String ?: d.income,
                salaried = saved[KEY_SALARIED] as? Boolean ?: d.salaried,
                dNps2 = saved[KEY_NPS_2] as? String ?: d.dNps2,
                hraRent = saved[KEY_HRA_RENT] as? String ?: d.hraRent,
                hraBasic = saved[KEY_HRA_BASIC] as? String ?: d.hraBasic,
                hraReceived = saved[KEY_HRA_RECEIVED] as? String ?: d.hraReceived,
                hraMetro = saved[KEY_HRA_METRO] as? Boolean ?: d.hraMetro,
                c80Ppf = saved[KEY_C80_PPF] as? String ?: d.c80Ppf,
                c80Elss = saved[KEY_C80_ELSS] as? String ?: d.c80Elss,
                c80Life = saved[KEY_C80_LIFE] as? String ?: d.c80Life,
                c80Tuition = saved[KEY_C80_TUITION] as? String ?: d.c80Tuition,
                c80HomePrincipal = saved[KEY_C80_HOME] as? String ?: d.c80HomePrincipal,
                c80Other = saved[KEY_C80_OTHER] as? String ?: d.c80Other,
                taxBasic = saved[KEY_TAX_BASIC] as? String ?: d.taxBasic,
                employerType =
                    (saved[KEY_EMPLOYER_TYPE] as? String)?.let {
                        runCatching { EmployerType.valueOf(it) }.getOrNull()
                    } ?: d.employerType,
                taxDa = saved[KEY_TAX_DA] as? String ?: d.taxDa,
            )
        }

        private const val KEY_FY = "fy"
        private const val KEY_REGIME = "regime"
        private const val KEY_AGE_BAND = "ageBand"
        private const val KEY_PRO_TAX = "proTax"
        private const val KEY_80C = "d80c"
        private const val KEY_80D = "d80d"
        private const val KEY_80D_SELF = "d80dSelf"
        private const val KEY_80D_PARENTS = "d80dParents"
        private const val KEY_PARENTS_SENIOR = "parentsSenior"
        private const val KEY_80D_PREVENTIVE = "d80dPreventive"
        private const val KEY_NPS_1B = "dNps1b"
        private const val KEY_HOME = "dHome"
        private const val KEY_HRA = "dHra"
        private const val KEY_OTHER = "dOther"
        private const val KEY_PF_IN_80C = "pfIn80c"
        private const val KEY_CTC = "ctc"
        private const val KEY_BASIC_PERCENT = "basicPercent"
        private const val KEY_METRO = "metro"
        private const val KEY_PF_CAPPED = "pfCapped"
        private const val KEY_GRATUITY = "gratuity"
        private const val KEY_EMPLOYER_NPS = "employerNps"
        private const val KEY_INCOME = "income"
        private const val KEY_SALARIED = "salaried"
        private const val KEY_NPS_2 = "dNps2"
        private const val KEY_HRA_RENT = "hraRent"
        private const val KEY_HRA_BASIC = "hraBasic"
        private const val KEY_HRA_RECEIVED = "hraReceived"
        private const val KEY_HRA_METRO = "hraMetro"
        private const val KEY_C80_PPF = "c80Ppf"
        private const val KEY_C80_ELSS = "c80Elss"
        private const val KEY_C80_LIFE = "c80Life"
        private const val KEY_C80_TUITION = "c80Tuition"
        private const val KEY_C80_HOME = "c80HomePrincipal"
        private const val KEY_C80_OTHER = "c80Other"
        private const val KEY_TAX_BASIC = "taxBasic"
        private const val KEY_EMPLOYER_TYPE = "employerType"
        private const val KEY_TAX_DA = "taxDa"
    }
}

@Composable
fun rememberCalculatorState(): CalculatorState = rememberSaveable(saver = CalculatorState.saver()) { CalculatorState() }
