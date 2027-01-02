// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.info

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.BuildConfig
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.rememberHapticClick
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

private const val GITHUB_REPO_URL = "https://github.com/ShivSt/PrivateSalaryCalculator"

/** What it does, Disclaimer and About in one info page (#243). */
@Composable
internal fun InfoAboutSettingsScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_features_title)) {
            BulletPoint(stringResource(R.string.feature_point_ctc_breakdown))
            BulletPoint(stringResource(R.string.feature_point_annual_monthly))
            BulletPoint(stringResource(R.string.feature_point_take_home))
            BulletPoint(stringResource(R.string.feature_point_regime_compare))
            BulletPoint(stringResource(R.string.feature_point_financial_year))
            BulletPoint(stringResource(R.string.feature_point_deductions))
            BulletPoint(stringResource(R.string.feature_point_hra_80c_helpers))
            BulletPoint(stringResource(R.string.feature_point_offer_compare))
            BulletPoint(stringResource(R.string.feature_point_scope))
        }

        SectionCard(title = stringResource(R.string.about_disclaimer_title)) {
            Text(
                stringResource(R.string.about_disclaimer_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionCard(title = stringResource(R.string.about_about_title)) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.Sm))
            Text(
                stringResource(R.string.about_tax_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            Text(
                stringResource(R.string.about_license),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            GitHubRepoLink()
        }
        Spacer(Modifier.height(Spacing.BottomBreathingRoom))
    }
}

@Composable
private fun GitHubRepoLink() {
    val uriHandler = LocalUriHandler.current
    val hapticOpen =
        rememberHapticClick {
            // No browser handler on some devices - ignore the failure.
            try {
                uriHandler.openUri(GITHUB_REPO_URL)
            } catch (_: RuntimeException) {
                // Nothing to show; the link simply does not open.
            }
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = hapticOpen)
                .padding(vertical = Spacing.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(UiDimensions.SmallIconSize),
        )
        Spacer(Modifier.width(Spacing.StandardGap))
        Text(
            text = stringResource(R.string.about_github_repo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline,
        )
    }
}
