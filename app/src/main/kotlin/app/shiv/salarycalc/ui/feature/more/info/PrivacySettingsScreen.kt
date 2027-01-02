// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more.info

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.theme.Spacing

@Composable
internal fun PrivacySettingsScreen(modifier: Modifier = Modifier) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_privacy_title)) {
            Text(
                stringResource(R.string.about_privacy_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(Spacing.MediumGap))
            BulletPoint(stringResource(R.string.privacy_point_no_internet))
            BulletPoint(stringResource(R.string.privacy_point_no_ads))
            BulletPoint(stringResource(R.string.privacy_point_no_analytics))
            BulletPoint(stringResource(R.string.privacy_point_no_accounts))
            BulletPoint(stringResource(R.string.privacy_point_no_figures_saved))
            BulletPoint(stringResource(R.string.privacy_point_memory_only))
            BulletPoint(stringResource(R.string.privacy_point_copy_share))
            BulletPoint(stringResource(R.string.privacy_point_previews))
            BulletPoint(stringResource(R.string.privacy_point_no_backups))
            BulletPoint(stringResource(R.string.privacy_point_on_device))
            BulletPoint(stringResource(R.string.privacy_point_deps))
        }
        Spacer(Modifier.height(Spacing.BottomBreathingRoom))
    }
}
