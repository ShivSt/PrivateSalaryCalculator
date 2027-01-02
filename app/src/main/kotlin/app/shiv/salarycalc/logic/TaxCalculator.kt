// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.EmployerType
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SlabTax
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.model.TaxResult
import kotlin.math.min

/**
 * Indian income-tax computation, driven entirely by the per-year data in [TaxData].
 *
 * Handles: standard deduction, professional tax u/s 16(iii) (salaried, both regimes),
 * chapter VI-A deductions (old regime, capped — including 80D by age band), employer
 * NPS 80CCD(2) (both regimes), 87A rebate + marginal relief, surcharge with marginal
 * relief at the ₹50L/₹1Cr/₹2Cr/₹5Cr thresholds, and cess.
 *
 * ## Money and rounding (#209)
 * The computation runs on integer paise (`Long`) and basis points, with the rounding
 * policy kept in [Paise]. Rupee inputs to [calculate] and the rupee/[Double] values in
 * [FyConfig] are converted to paise once at the boundary; the [TaxResult]'s rupee fields
 * are converted back when the result is assembled. No `Double` money arithmetic happens
 * in between.
 *
 * - Each slab's tax is rounded half-up to the nearest paise and
 *   [TaxResult.taxBeforeRebate] is the sum of those rounded rows, so `slabwise` always
 *   reconciles exactly with `taxBeforeRebate`.
 * - Rebates and marginal relief are exact subtraction on paise amounts.
 * - Surcharge and cess are rounded half-up to the nearest paise.
 * - Taxable income is rounded to the nearest ₹10, half-up, as required by s.288A of the
 *   Income-tax Act, 1961 (FY 2025-26) and s.516 of the Income-tax Act, 2025 (FY 2026-27
 *   onwards).
 * - Final tax payable uses [Paise.roundFinalTax]: ignore paise, then round half-up to the
 *   nearest ₹10 under s.288B of the Income-tax Act, 1961 (FY 2025-26) and s.516 of the
 *   Income-tax Act, 2025 (FY 2026-27 onwards). Individual components stay at paise
 *   precision for transparency in the breakup.
 *
 * Estimator only — not tax advice.
 */
object TaxCalculator {
    /** Section 80D preventive health check-up sub-limit, inside the applicable 80D caps (#228). */
    private val PREVENTIVE_CHECKUP_CAP_PAISE = Paise.fromRupees(InputLimits.SECTION_80D_PREVENTIVE_CAP)

    fun calculate(
        grossIncome: Double,
        regime: Regime,
        financialYear: FinancialYear = FinancialYear.latest,
        ageBand: AgeBand = AgeBand.BELOW_60,
        deductions: TaxDeductions = TaxDeductions(),
        salaried: Boolean = true,
        professionalTax: Double = 0.0,
        basicSalary: Double? = null,
        employerType: EmployerType = EmployerType.PRIVATE,
    ): TaxResult {
        val cfg = TaxData.config(financialYear).inPaise()
        val gross = Paise.fromRupees(grossIncome)
        val d = deductions.inPaise()
        val rawNps = d.nps80CCD2
        // Employer NPS 80CCD(2) is an employee-only benefit (s.124 / s.80CCD(2)).
        val nps80CCD2Applied =
            if (!salaried) {
                0L
            } else if (basicSalary == null) {
                rawNps
            } else {
                val capBps = cfg.npsEmployerCapBps(regime, employerType)
                min(rawNps, Paise.percentOf(Paise.fromRupees(basicSalary), capBps))
            }
        val professionalTaxPaise = Paise.fromRupees(professionalTax)
        return when (regime) {
            Regime.NEW -> {
                computeNew(
                    cfg,
                    gross,
                    nps80CCD2Applied,
                    salaried,
                    professionalTaxPaise,
                )
            }

            Regime.OLD -> {
                computeOld(
                    cfg,
                    gross,
                    ageBand,
                    d,
                    nps80CCD2Applied,
                    salaried,
                    professionalTaxPaise,
                )
            }
        }
    }

    private fun computeNew(
        cfg: PaiseFyConfig,
        gross: Long,
        nps80CCD2Applied: Long,
        salaried: Boolean,
        professionalTax: Long,
    ): TaxResult {
        val nr = cfg.newRegime
        val stdDed = if (salaried) nr.standardDeduction else 0L
        val profTax = if (salaried) professionalTax else 0L
        val totalDeductions = stdDed + profTax + nps80CCD2Applied
        val taxable = Paise.roundToTenRupees(maxOf(0L, gross - totalDeductions))

        val slabs = applySlabs(taxable, nr.slabs)
        val taxBeforeRebate = slabs.tax

        val (rebate, taxAfterRebate) =
            if (taxable <= nr.rebateTaxableLimit) {
                val r = min(taxBeforeRebate, nr.rebateMaxAmount)
                r to (taxBeforeRebate - r)
            } else {
                // Marginal relief: tax cannot exceed income above the rebate threshold.
                val capped = min(taxBeforeRebate, taxable - nr.rebateTaxableLimit)
                0L to capped
            }

        return finalize(
            cfg = cfg,
            regime = Regime.NEW,
            gross = gross,
            stdDed = stdDed,
            totalDeductions = totalDeductions,
            taxable = taxable,
            taxBeforeRebate = taxBeforeRebate,
            rebate = rebate,
            taxAfterRebate = taxAfterRebate,
            slabs = nr.slabs,
            slabwise = slabs.rows,
            nps80CCD2Applied = nps80CCD2Applied,
            section80CApplied = 0L,
        )
    }

    private fun computeOld(
        cfg: PaiseFyConfig,
        gross: Long,
        ageBand: AgeBand,
        d: PaiseDeductions,
        nps80CCD2Applied: Long,
        salaried: Boolean,
        professionalTax: Long,
    ): TaxResult {
        val or = cfg.oldRegime
        val stdDed = if (salaried) or.standardDeduction else 0L
        val profTax = if (salaried) professionalTax else 0L
        val section80CApplied = min(d.section80C, or.cap80C)
        val section80DApplied =
            if (d.section80DSelf > 0L || d.section80DParents > 0L || d.preventiveCheckup > 0L) {
                // Split 80D (#228): self/family and parents cap independently; the
                // ₹5,000 preventive check-up sub-limit fits inside any remaining room.
                val selfCap = or.cap80DFor(ageBand)
                val parentsCap = if (d.parentsSenior) or.cap80DSenior else or.cap80D
                val selfBase = min(d.section80DSelf, selfCap)
                val parentsBase = min(d.section80DParents, parentsCap)
                val preventive = min(d.preventiveCheckup, PREVENTIVE_CHECKUP_CAP_PAISE)
                val selfPrev = min(preventive, selfCap - selfBase)
                val parentsPrev = min(preventive - selfPrev, parentsCap - parentsBase)
                selfBase + parentsBase + selfPrev + parentsPrev
            } else {
                min(d.section80D, or.cap80DFor(ageBand))
            }
        // HRA exemption requires HRA received from an employer.
        val hraExemption = if (salaried) d.hraExemption else 0L
        val chapterVIA =
            section80CApplied +
                section80DApplied +
                min(d.nps80CCD1B, or.cap80CCD1B) +
                min(d.homeLoanInterest, or.capHomeLoanInterest) +
                hraExemption +
                d.otherDeductions

        val totalDeductions = stdDed + profTax + chapterVIA + nps80CCD2Applied
        val taxable = Paise.roundToTenRupees(maxOf(0L, gross - totalDeductions))

        val slabs = oldSlabsFor(or.exemptionFor(ageBand), or.upperBrackets)
        val applied = applySlabs(taxable, slabs)

        val rebate =
            if (taxable <= or.rebateTaxableLimit) {
                min(applied.tax, or.rebateMaxAmount)
            } else {
                0L
            }
        val taxAfterRebate = applied.tax - rebate

        return finalize(
            cfg,
            Regime.OLD,
            gross,
            stdDed,
            totalDeductions,
            taxable,
            applied.tax,
            rebate,
            taxAfterRebate,
            slabs,
            applied.rows,
            nps80CCD2Applied,
            section80CApplied,
        )
    }

    private fun finalize(
        cfg: PaiseFyConfig,
        regime: Regime,
        gross: Long,
        stdDed: Long,
        totalDeductions: Long,
        taxable: Long,
        taxBeforeRebate: Long,
        rebate: Long,
        taxAfterRebate: Long,
        slabs: List<PaiseBracket>,
        slabwise: List<PaiseSlabTax>,
        nps80CCD2Applied: Long,
        section80CApplied: Long,
    ): TaxResult {
        val surcharge = surcharge(cfg, taxable, taxAfterRebate, regime, slabs)
        val cess = Paise.percentOf(taxAfterRebate + surcharge, cfg.cessRateBps)
        val total = Paise.roundFinalTax(taxAfterRebate + surcharge + cess)
        return TaxResult(
            regime = regime,
            financialYear = cfg.year,
            grossIncome = Paise.toRupees(gross),
            standardDeduction = Paise.toRupees(stdDed),
            totalDeductions = Paise.toRupees(totalDeductions),
            taxableIncome = Paise.toRupees(taxable),
            taxBeforeRebate = Paise.toRupees(taxBeforeRebate),
            rebate87A = Paise.toRupees(rebate),
            taxAfterRebate = Paise.toRupees(taxAfterRebate),
            surcharge = Paise.toRupees(surcharge),
            cess = Paise.toRupees(cess),
            totalTax = Paise.toRupees(total),
            slabwise = slabwise.map { it.toSlabTax() },
            nps80CCD2Applied = Paise.toRupees(nps80CCD2Applied),
            section80CApplied = Paise.toRupees(section80CApplied),
        )
    }

    /** Builds old-regime slabs for a given exemption, dropping bands the exemption swallows. */
    private fun oldSlabsFor(
        exemption: Long,
        upper: List<PaiseBracket>,
    ): List<PaiseBracket> {
        val result = ArrayList<PaiseBracket>()
        result.add(PaiseBracket(exemption, 0L))
        for (bracket in upper) {
            if (bracket.upTo == null || bracket.upTo > exemption) result.add(bracket)
        }
        return result
    }

    private fun applySlabs(
        taxable: Long,
        slabs: List<PaiseBracket>,
    ): SlabResult {
        var tax = 0L
        var lower = 0L
        val rows = ArrayList<PaiseSlabTax>()
        for (slab in slabs) {
            val upper = slab.upTo
            if (taxable > lower && slab.rateBps > 0L) {
                val inSlab = (upper?.let { min(taxable, it) } ?: taxable) - lower
                if (inSlab > 0L) {
                    val slabTax = Paise.percentOf(inSlab, slab.rateBps)
                    tax += slabTax
                    rows.add(
                        PaiseSlabTax(
                            from = lower,
                            to = upper,
                            rateBps = slab.rateBps,
                            taxableInSlab = inSlab,
                            tax = slabTax,
                        ),
                    )
                }
            }
            if (upper == null) break
            lower = upper
            if (taxable <= lower) break
        }
        return SlabResult(tax, rows)
    }

    /** Surcharge rate on tax, by total taxable income. New regime caps the top rate. */
    private fun surchargeRateBps(
        cfg: PaiseFyConfig,
        taxable: Long,
        regime: Regime,
    ): Long {
        var rate = 0L
        for (band in cfg.surchargeBands) {
            if (taxable > band.incomeAbove) rate = band.rateBps
        }
        if (regime == Regime.NEW) rate = min(rate, cfg.newRegimeSurchargeCapBps)
        return rate
    }

    /**
     * Surcharge on tax, by total taxable income, with marginal relief.
     *
     * Just above a surcharge threshold, total tax (tax + surcharge) cannot exceed the total
     * tax on the threshold income plus the income earned above the threshold; any surcharge
     * above that cap is waived. [slabs] is used to reconstruct the tax at the threshold,
     * since the slabs (and the old-regime exemption) depend on the taxpayer's age.
     */
    private fun surcharge(
        cfg: PaiseFyConfig,
        taxable: Long,
        taxAfterRebate: Long,
        regime: Regime,
        slabs: List<PaiseBracket>,
    ): Long {
        val rate = surchargeRateBps(cfg, taxable, regime)
        if (rate <= 0L) return 0L
        val full = Paise.percentOf(taxAfterRebate, rate)

        // Highest threshold crossed; at exactly the threshold that band does not apply.
        val threshold = cfg.surchargeBands.lastOrNull { taxable > it.incomeAbove } ?: return full
        val thresholdRate = surchargeRateBps(cfg, threshold.incomeAbove, regime)
        // No step-up in rate (e.g. the new regime's 25% cap above ₹5Cr) means no relief is due.
        if (rate <= thresholdRate) return full

        val taxAtThreshold = applySlabs(threshold.incomeAbove, slabs).tax
        val surchargeAtThreshold = Paise.percentOf(taxAtThreshold, thresholdRate)
        val maxTotal = taxAtThreshold + surchargeAtThreshold + (taxable - threshold.incomeAbove)
        return min(full, maxOf(0L, maxTotal - taxAfterRebate))
    }

    // ---------- Integer-paise tax data (converted once at the boundary) ----------

    private data class SlabResult(
        val tax: Long,
        val rows: List<PaiseSlabTax>,
    )

    private data class PaiseBracket(
        val upTo: Long?,
        val rateBps: Long,
    )

    private data class PaiseSlabTax(
        val from: Long,
        val to: Long?,
        val rateBps: Long,
        val taxableInSlab: Long,
        val tax: Long,
    ) {
        fun toSlabTax(): SlabTax =
            SlabTax(
                from = Paise.toRupees(from),
                to = to?.let { Paise.toRupees(it) },
                ratePercent = Paise.basisPointsToPercent(rateBps),
                taxableInSlab = Paise.toRupees(taxableInSlab),
                tax = Paise.toRupees(tax),
            )
    }

    private data class PaiseSurchargeBand(
        val incomeAbove: Long,
        val rateBps: Long,
    )

    private data class PaiseNewRegime(
        val standardDeduction: Long,
        val rebateTaxableLimit: Long,
        val rebateMaxAmount: Long,
        val slabs: List<PaiseBracket>,
        val npsEmployerCapBps: Long,
    )

    private data class PaiseOldRegime(
        val standardDeduction: Long,
        val rebateTaxableLimit: Long,
        val rebateMaxAmount: Long,
        val exemptionBelow60: Long,
        val exemptionSenior: Long,
        val exemptionSuperSenior: Long,
        val upperBrackets: List<PaiseBracket>,
        val cap80C: Long,
        val cap80CCD1B: Long,
        val cap80D: Long,
        val cap80DSenior: Long,
        val capHomeLoanInterest: Long,
        val npsEmployerCapBps: Long,
    ) {
        fun exemptionFor(age: AgeBand): Long =
            when (age) {
                AgeBand.BELOW_60 -> exemptionBelow60
                AgeBand.SENIOR_60_80 -> exemptionSenior
                AgeBand.SUPER_SENIOR_80_PLUS -> exemptionSuperSenior
            }

        fun cap80DFor(age: AgeBand): Long =
            when (age) {
                AgeBand.BELOW_60 -> cap80D
                AgeBand.SENIOR_60_80, AgeBand.SUPER_SENIOR_80_PLUS -> cap80DSenior
            }
    }

    private data class PaiseFyConfig(
        val year: FinancialYear,
        val newRegime: PaiseNewRegime,
        val oldRegime: PaiseOldRegime,
        val cessRateBps: Long,
        val surchargeBands: List<PaiseSurchargeBand>,
        val newRegimeSurchargeCapBps: Long,
    ) {
        /** 14% for the New regime or a Government employer, 10% for Private + Old regime. */
        fun npsEmployerCapBps(
            regime: Regime,
            employerType: EmployerType,
        ): Long =
            if (regime == Regime.NEW || employerType == EmployerType.GOVERNMENT) {
                newRegime.npsEmployerCapBps
            } else {
                oldRegime.npsEmployerCapBps
            }
    }

    private data class PaiseDeductions(
        val nps80CCD2: Long,
        val section80C: Long,
        val section80D: Long,
        val section80DSelf: Long,
        val section80DParents: Long,
        val parentsSenior: Boolean,
        val preventiveCheckup: Long,
        val nps80CCD1B: Long,
        val homeLoanInterest: Long,
        val hraExemption: Long,
        val otherDeductions: Long,
    )

    private fun TaxDeductions.inPaise(): PaiseDeductions =
        PaiseDeductions(
            nps80CCD2 = Paise.fromRupees(nps80CCD2),
            section80C = Paise.fromRupees(section80C),
            section80D = Paise.fromRupees(section80D),
            section80DSelf = Paise.fromRupees(section80DSelf),
            section80DParents = Paise.fromRupees(section80DParents),
            parentsSenior = parentsSenior,
            preventiveCheckup = Paise.fromRupees(preventiveCheckup),
            nps80CCD1B = Paise.fromRupees(nps80CCD1B),
            homeLoanInterest = Paise.fromRupees(homeLoanInterest),
            hraExemption = Paise.fromRupees(hraExemption),
            otherDeductions = Paise.fromRupees(otherDeductions),
        )

    private fun List<TaxBracket>.inPaise(): List<PaiseBracket> =
        map { bracket ->
            PaiseBracket(
                upTo = bracket.upTo?.let { Paise.fromRupees(it) },
                rateBps = Paise.rateToBasisPoints(bracket.rate),
            )
        }

    private fun FyConfig.inPaise(): PaiseFyConfig =
        PaiseFyConfig(
            year = year,
            newRegime =
                PaiseNewRegime(
                    standardDeduction = Paise.fromRupees(newRegime.standardDeduction),
                    rebateTaxableLimit = Paise.fromRupees(newRegime.rebateTaxableLimit),
                    rebateMaxAmount = Paise.fromRupees(newRegime.rebateMaxAmount),
                    slabs = newRegime.slabs.inPaise(),
                    npsEmployerCapBps = Paise.rateToBasisPoints(newRegime.npsEmployerCapRate),
                ),
            oldRegime =
                PaiseOldRegime(
                    standardDeduction = Paise.fromRupees(oldRegime.standardDeduction),
                    rebateTaxableLimit = Paise.fromRupees(oldRegime.rebateTaxableLimit),
                    rebateMaxAmount = Paise.fromRupees(oldRegime.rebateMaxAmount),
                    exemptionBelow60 = Paise.fromRupees(oldRegime.exemptionBelow60),
                    exemptionSenior = Paise.fromRupees(oldRegime.exemptionSenior),
                    exemptionSuperSenior = Paise.fromRupees(oldRegime.exemptionSuperSenior),
                    upperBrackets = oldRegime.upperBrackets.inPaise(),
                    cap80C = Paise.fromRupees(oldRegime.cap80C),
                    cap80CCD1B = Paise.fromRupees(oldRegime.cap80CCD1B),
                    cap80D = Paise.fromRupees(oldRegime.cap80D),
                    cap80DSenior = Paise.fromRupees(oldRegime.cap80DSenior),
                    capHomeLoanInterest = Paise.fromRupees(oldRegime.capHomeLoanInterest),
                    npsEmployerCapBps = Paise.rateToBasisPoints(oldRegime.npsEmployerCapRate),
                ),
            cessRateBps = Paise.rateToBasisPoints(cessRate),
            surchargeBands =
                surchargeBands.map { band ->
                    PaiseSurchargeBand(
                        incomeAbove = Paise.fromRupees(band.incomeAbove),
                        rateBps = Paise.rateToBasisPoints(band.rate),
                    )
                },
            newRegimeSurchargeCapBps = Paise.rateToBasisPoints(newRegimeSurchargeCap),
        )
}
