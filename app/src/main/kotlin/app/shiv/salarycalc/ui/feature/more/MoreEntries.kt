// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import app.shiv.salarycalc.R

/** Categories rendered as headings on the More tab, shared by list and card layouts (#264, #266). */
enum class MoreCategory(
    @StringRes val titleRes: Int,
) {
    TOOLS(R.string.more_category_tools),
    REFERENCE(R.string.more_category_reference),
    INFO(R.string.more_category_info),
    PREFERENCES(R.string.more_category_preferences),
}

/** Single source of truth for More tab rows and future cards (#264). */
data class MoreEntry(
    val route: MoreRoute,
    val category: MoreCategory,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
)

val moreEntries: List<MoreEntry> =
    listOf(
        MoreEntry(
            route = MoreRoute.HRA_CALCULATOR,
            category = MoreCategory.TOOLS,
            subtitleRes = R.string.hra_card_subtitle_open,
            icon = Icons.Filled.Calculate,
        ),
        MoreEntry(
            route = MoreRoute.TRACKER_80C,
            category = MoreCategory.TOOLS,
            subtitleRes = R.string.tracker_subtitle_empty,
            icon = Icons.Filled.PieChart,
        ),
        MoreEntry(
            route = MoreRoute.TRACKER_80D,
            category = MoreCategory.TOOLS,
            subtitleRes = R.string.tracker_80d_subtitle,
            icon = Icons.Filled.HealthAndSafety,
        ),
        MoreEntry(
            route = MoreRoute.TAX_REFERENCE,
            category = MoreCategory.REFERENCE,
            subtitleRes = R.string.tax_reference_subtitle,
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
        ),
        MoreEntry(
            route = MoreRoute.GLOSSARY,
            category = MoreCategory.REFERENCE,
            subtitleRes = R.string.more_glossary_subtitle,
            icon = Icons.AutoMirrored.Filled.MenuBook,
        ),
        MoreEntry(
            route = MoreRoute.PRIVACY,
            category = MoreCategory.INFO,
            subtitleRes = R.string.about_privacy_subtitle,
            icon = Icons.Filled.Shield,
        ),
        MoreEntry(
            route = MoreRoute.ABOUT,
            category = MoreCategory.INFO,
            subtitleRes = R.string.about_about_subtitle,
            icon = Icons.Filled.Info,
        ),
        MoreEntry(
            route = MoreRoute.SETTINGS,
            category = MoreCategory.PREFERENCES,
            subtitleRes = R.string.about_appearance_subtitle,
            icon = Icons.Filled.Settings,
        ),
    )
