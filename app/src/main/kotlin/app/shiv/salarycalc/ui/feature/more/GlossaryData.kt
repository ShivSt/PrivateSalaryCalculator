// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.annotation.StringRes
import app.shiv.salarycalc.R

/** Categories of the opt-in Glossary on the More tab (#267). */
enum class GlossaryCategory(
    @StringRes val titleRes: Int,
) {
    INCOME(R.string.glossary_cat_income),
    REGIME(R.string.glossary_cat_regime),
    DEDUCTIONS(R.string.glossary_cat_deductions),
    CALCULATORS(R.string.glossary_cat_calculators),
    DISPLAY(R.string.glossary_cat_display),
}

data class GlossaryTerm(
    @StringRes val termRes: Int,
    @StringRes val definitionRes: Int,
)

data class GlossarySection(
    val category: GlossaryCategory,
    val terms: List<GlossaryTerm>,
)

/** Short, plain-language definitions grouped under category headings. */
val glossarySections: List<GlossarySection> =
    listOf(
        GlossarySection(
            GlossaryCategory.INCOME,
            listOf(
                GlossaryTerm(R.string.glossary_ctc, R.string.glossary_ctc_def),
                GlossaryTerm(R.string.glossary_basic, R.string.glossary_basic_def),
                GlossaryTerm(R.string.glossary_hra, R.string.glossary_hra_def),
                GlossaryTerm(R.string.glossary_da, R.string.glossary_da_def),
                GlossaryTerm(R.string.glossary_employee_pf, R.string.glossary_employee_pf_def),
                GlossaryTerm(R.string.glossary_employer_nps, R.string.glossary_employer_nps_def),
                GlossaryTerm(R.string.glossary_pro_tax, R.string.glossary_pro_tax_def),
            ),
        ),
        GlossarySection(
            GlossaryCategory.REGIME,
            listOf(
                GlossaryTerm(R.string.glossary_new_regime, R.string.glossary_new_regime_def),
                GlossaryTerm(R.string.glossary_old_regime, R.string.glossary_old_regime_def),
                GlossaryTerm(R.string.glossary_slabs, R.string.glossary_slabs_def),
                GlossaryTerm(R.string.glossary_surcharge_cess, R.string.glossary_surcharge_cess_def),
                GlossaryTerm(R.string.glossary_fy_ay, R.string.glossary_fy_ay_def),
            ),
        ),
        GlossarySection(
            GlossaryCategory.DEDUCTIONS,
            listOf(
                GlossaryTerm(R.string.glossary_80c, R.string.glossary_80c_def),
                GlossaryTerm(R.string.glossary_80d, R.string.glossary_80d_def),
                GlossaryTerm(R.string.glossary_nps_1b, R.string.glossary_nps_1b_def),
                GlossaryTerm(R.string.glossary_home_loan, R.string.glossary_home_loan_def),
                GlossaryTerm(R.string.glossary_hra_exemption, R.string.glossary_hra_exemption_def),
                GlossaryTerm(R.string.glossary_other_deductions, R.string.glossary_other_deductions_def),
            ),
        ),
        GlossarySection(
            GlossaryCategory.CALCULATORS,
            listOf(
                GlossaryTerm(R.string.glossary_hra_calculator, R.string.glossary_hra_calculator_def),
                GlossaryTerm(R.string.glossary_80c_tracker, R.string.glossary_80c_tracker_def),
                GlossaryTerm(R.string.glossary_pf_ceiling, R.string.glossary_pf_ceiling_def),
                GlossaryTerm(R.string.glossary_metro, R.string.glossary_metro_def),
                GlossaryTerm(R.string.glossary_age_band, R.string.glossary_age_band_def),
            ),
        ),
        GlossarySection(
            GlossaryCategory.DISPLAY,
            listOf(
                GlossaryTerm(R.string.glossary_theme, R.string.glossary_theme_def),
                GlossaryTerm(R.string.glossary_dynamic_color, R.string.glossary_dynamic_color_def),
                GlossaryTerm(R.string.glossary_haptics, R.string.glossary_haptics_def),
                GlossaryTerm(R.string.glossary_more_layout, R.string.glossary_more_layout_def),
                GlossaryTerm(R.string.glossary_nav_bar, R.string.glossary_nav_bar_def),
            ),
        ),
    )
