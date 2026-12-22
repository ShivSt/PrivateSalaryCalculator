// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.logic

import app.shiv.salarycalc.model.AgeBand
import app.shiv.salarycalc.model.FinancialYear
import app.shiv.salarycalc.model.FyConfig
import app.shiv.salarycalc.model.Regime
import app.shiv.salarycalc.model.SlabTax
import app.shiv.salarycalc.model.TaxBracket
import app.shiv.salarycalc.model.TaxData
import app.shiv.salarycalc.model.TaxDeductions
import app.shiv.salarycalc.model.TaxResult
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Indian income-tax computation, driven entirely by the per-year data in [TaxData].
 *
 * Handles: standard deduction, professional tax u/s 16(iii) (salaried, both regimes),
 * chapter VI-A deductions (old regime, capped — including 80D by age band), employer
 * NPS 80CCD(2) (both regimes), 87A rebate + marginal relief, surcharge with marginal
 * relief at the ₹50L/₹1Cr/₹2Cr/₹5Cr thresholds, and cess.
 *
 * Estimator only — not tax advice.
 */
object TaxCalculator {
    fun calculate(
        grossIncome: Double,
        regime: Regime,
        financialYear: FinancialYear = FinancialYear.latest,
        ageBand: AgeBand = AgeBand.BELOW_60,
        deductions: TaxDeductions = TaxDeductions(),
        salaried: Boolean = true,
        professionalTax: Double = 0.0,
        basicSalary: Double? = null,
    ): TaxResult {
        val cfg = TaxData.config(financialYear)
        val gross = max(0.0, grossIncome)
        val rawNps = max(0.0, deductions.nps80CCD2)
        val nps80CCD2Applied =
            if (basicSalary == null) {
                rawNps
            } else {
                val capRate =
                    when (regime) {
                        Regime.NEW -> cfg.newRegime.npsEmployerCapRate
                        Regime.OLD -> cfg.oldRegime.npsEmployerCapRate
                    }
                min(rawNps, max(0.0, basicSalary) * capRate)
            }
        return when (regime) {
            Regime.NEW -> {
                computeNew(
                    cfg,
                    gross,
                    deductions,
                    nps80CCD2Applied,
                    salaried,
                    professionalTax,
                )
            }

            Regime.OLD -> {
                computeOld(
                    cfg,
                    gross,
                    ageBand,
                    deductions,
                    nps80CCD2Applied,
                    salaried,
                    professionalTax,
                )
            }
        }
    }

    private fun computeNew(
        cfg: FyConfig,
        gross: Double,
        d: TaxDeductions,
        nps80CCD2Applied: Double,
        salaried: Boolean,
        professionalTax: Double,
    ): TaxResult {
        val nr = cfg.newRegime
        val stdDed = if (salaried) nr.standardDeduction else 0.0
        val profTax = if (salaried) max(0.0, professionalTax) else 0.0
        val totalDeductions = stdDed + profTax + nps80CCD2Applied
        val taxable = roundToTen(max(0.0, gross - totalDeductions))

        val (taxBeforeRebate, slabwise) = applySlabs(taxable, nr.slabs)

        val (rebate, taxAfterRebate) =
            if (taxable <= nr.rebateTaxableLimit) {
                val r = min(taxBeforeRebate, nr.rebateMaxAmount)
                r to (taxBeforeRebate - r)
            } else {
                // Marginal relief: tax cannot exceed income above the rebate threshold.
                val capped = min(taxBeforeRebate, taxable - nr.rebateTaxableLimit)
                0.0 to capped
            }

        return finalize(
            cfg,
            Regime.NEW,
            gross,
            stdDed,
            totalDeductions,
            taxable,
            taxBeforeRebate,
            rebate,
            taxAfterRebate,
            nr.slabs,
            slabwise,
            nps80CCD2Applied,
            0.0,
        )
    }

    private fun computeOld(
        cfg: FyConfig,
        gross: Double,
        ageBand: AgeBand,
        d: TaxDeductions,
        nps80CCD2Applied: Double,
        salaried: Boolean,
        professionalTax: Double,
    ): TaxResult {
        val or = cfg.oldRegime
        val stdDed = if (salaried) or.standardDeduction else 0.0
        val profTax = if (salaried) max(0.0, professionalTax) else 0.0
        val section80CApplied = min(max(0.0, d.section80C), or.cap80C)
        val chapterVIA =
            section80CApplied +
                min(max(0.0, d.section80D), or.cap80DFor(ageBand)) +
                min(max(0.0, d.nps80CCD1B), or.cap80CCD1B) +
                min(max(0.0, d.homeLoanInterest), or.capHomeLoanInterest) +
                max(0.0, d.hraExemption) +
                max(0.0, d.otherDeductions)

        val totalDeductions = stdDed + profTax + chapterVIA + nps80CCD2Applied
        val taxable = roundToTen(max(0.0, gross - totalDeductions))

        val slabs = oldSlabsFor(or.exemptionFor(ageBand), or.upperBrackets)
        val (taxBeforeRebate, slabwise) = applySlabs(taxable, slabs)

        val rebate =
            if (taxable <= or.rebateTaxableLimit) {
                min(taxBeforeRebate, or.rebateMaxAmount)
            } else {
                0.0
            }
        val taxAfterRebate = taxBeforeRebate - rebate

        return finalize(
            cfg,
            Regime.OLD,
            gross,
            stdDed,
            totalDeductions,
            taxable,
            taxBeforeRebate,
            rebate,
            taxAfterRebate,
            slabs,
            slabwise,
            nps80CCD2Applied,
            section80CApplied,
        )
    }

    private fun finalize(
        cfg: FyConfig,
        regime: Regime,
        gross: Double,
        stdDed: Double,
        totalDeductions: Double,
        taxable: Double,
        taxBeforeRebate: Double,
        rebate: Double,
        taxAfterRebate: Double,
        slabs: List<TaxBracket>,
        slabwise: List<SlabTax>,
        nps80CCD2Applied: Double,
        section80CApplied: Double,
    ): TaxResult {
        val surcharge = surcharge(cfg, taxable, taxAfterRebate, regime, slabs)
        val cess = round2((taxAfterRebate + surcharge) * cfg.cessRate)
        val total = roundRupee(taxAfterRebate + surcharge + cess)
        return TaxResult(
            regime = regime,
            financialYear = cfg.year,
            grossIncome = gross,
            standardDeduction = stdDed,
            totalDeductions = totalDeductions,
            taxableIncome = taxable,
            taxBeforeRebate = round2(taxBeforeRebate),
            rebate87A = round2(rebate),
            taxAfterRebate = round2(taxAfterRebate),
            surcharge = round2(surcharge),
            cess = cess,
            totalTax = total,
            slabwise = slabwise,
            nps80CCD2Applied = round2(nps80CCD2Applied),
            section80CApplied = round2(section80CApplied),
        )
    }

    /** Builds old-regime slabs for a given exemption, dropping bands the exemption swallows. */
    private fun oldSlabsFor(
        exemption: Double,
        upper: List<TaxBracket>,
    ): List<TaxBracket> {
        val result = ArrayList<TaxBracket>()
        result.add(TaxBracket(exemption, 0.0))
        for (b in upper) {
            if (b.upTo == null || b.upTo > exemption) result.add(b)
        }
        return result
    }

    private fun applySlabs(
        taxable: Double,
        slabs: List<TaxBracket>,
    ): Pair<Double, List<SlabTax>> {
        var tax = 0.0
        var lower = 0.0
        val rows = ArrayList<SlabTax>()
        for (s in slabs) {
            val upper = s.upTo ?: Double.MAX_VALUE
            if (taxable > lower && s.rate > 0.0) {
                val inSlab = min(taxable, upper) - lower
                if (inSlab > 0) {
                    val slabTax = inSlab * s.rate
                    tax += slabTax
                    rows.add(
                        SlabTax(
                            from = lower,
                            to = s.upTo,
                            ratePercent = s.rate * 100.0,
                            taxableInSlab = inSlab,
                            tax = round2(slabTax),
                        ),
                    )
                }
            }
            lower = upper
            if (taxable <= lower) break
        }
        return tax to rows
    }

    /** Surcharge rate on tax, by total taxable income. New regime caps the top rate. */
    private fun surchargeRate(
        cfg: FyConfig,
        taxable: Double,
        regime: Regime,
    ): Double {
        var rate = 0.0
        for (band in cfg.surchargeBands) {
            if (taxable > band.incomeAbove) rate = band.rate
        }
        if (regime == Regime.NEW) rate = min(rate, cfg.newRegimeSurchargeCap)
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
        cfg: FyConfig,
        taxable: Double,
        taxAfterRebate: Double,
        regime: Regime,
        slabs: List<TaxBracket>,
    ): Double {
        val rate = surchargeRate(cfg, taxable, regime)
        if (rate <= 0.0) return 0.0
        val full = taxAfterRebate * rate

        // Highest threshold crossed; at exactly the threshold that band does not apply.
        val threshold = cfg.surchargeBands.lastOrNull { taxable > it.incomeAbove } ?: return full
        val thresholdRate = surchargeRate(cfg, threshold.incomeAbove, regime)
        // No step-up in rate (e.g. the new regime's 25% cap above ₹5Cr) means no relief is due.
        if (rate <= thresholdRate) return full

        val taxAtThreshold = applySlabs(threshold.incomeAbove, slabs).first * (1.0 + thresholdRate)
        val maxTotal = taxAtThreshold + (taxable - threshold.incomeAbove)
        return min(full, max(0.0, maxTotal - taxAfterRebate))
    }

    private fun roundToTen(v: Double): Double = round(v / 10.0) * 10.0

    private fun roundRupee(v: Double): Double = round(v)

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
