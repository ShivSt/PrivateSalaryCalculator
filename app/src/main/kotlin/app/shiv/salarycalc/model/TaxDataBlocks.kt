// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.model

/**
 * Structural building blocks shared by the per-financial-year tax data files.
 *
 * These lists have not diverged between years yet. When one year needs different slabs
 * or surcharge bands, define the list in that year's own file instead of editing the
 * shared one, so the change stays visible per year (#146).
 */

internal val sharedNewRegimeSlabs =
    listOf(
        TaxBracket(400_000.0, 0.0),
        TaxBracket(800_000.0, 0.05),
        TaxBracket(1_200_000.0, 0.10),
        TaxBracket(1_600_000.0, 0.15),
        TaxBracket(2_000_000.0, 0.20),
        TaxBracket(2_400_000.0, 0.25),
        TaxBracket(null, 0.30),
    )

internal val sharedOldRegimeUpperBrackets =
    listOf(
        TaxBracket(500_000.0, 0.05),
        TaxBracket(1_000_000.0, 0.20),
        TaxBracket(null, 0.30),
    )

internal val sharedSurchargeBands =
    listOf(
        SurchargeBand(5_000_000.0, 0.10),
        SurchargeBand(10_000_000.0, 0.15),
        SurchargeBand(20_000_000.0, 0.25),
        SurchargeBand(50_000_000.0, 0.37),
    )
