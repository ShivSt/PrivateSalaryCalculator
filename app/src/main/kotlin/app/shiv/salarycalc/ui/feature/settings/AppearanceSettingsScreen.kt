// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.components.SectionCard
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.ThemeMode

@Composable
internal fun AppearanceSettingsScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    hapticFeedback: Boolean,
    onHapticFeedbackChange: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onBlockScreenshotsChange: (Boolean) -> Unit,
    navBarStyle: NavBarStyle,
    onNavBarStyleChange: (NavBarStyle) -> Unit,
    moreLayout: MoreLayout,
    onMoreLayoutChange: (MoreLayout) -> Unit,
) {
    AdaptiveScreen(modifier = modifier) {
        SectionCard(title = stringResource(R.string.about_appearance_title)) {
            Text(stringResource(R.string.about_theme), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = ThemeMode.entries,
                selected = themeMode,
                onSelected = onThemeChange,
                label = { it.displayLabel() },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                LabeledSwitch(
                    label = stringResource(R.string.about_dynamic_color),
                    description = stringResource(R.string.about_dynamic_color_desc),
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }
            LabeledSwitch(
                label = stringResource(R.string.about_haptic_feedback),
                description = stringResource(R.string.about_haptic_feedback_desc),
                checked = hapticFeedback,
                onCheckedChange = onHapticFeedbackChange,
                switchModifier = Modifier.testTag("haptic_feedback_switch"),
            )
            LabeledSwitch(
                label = stringResource(R.string.about_block_screenshots),
                description = stringResource(R.string.about_block_screenshots_desc),
                checked = blockScreenshots,
                onCheckedChange = onBlockScreenshotsChange,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.nav_bar_style_label),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = NavBarStyle.entries,
                selected = navBarStyle,
                onSelected = onNavBarStyleChange,
                label = { it.displayLabel() },
                modifier = Modifier.testTag("nav_bar_style_selector"),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.more_layout_label),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            SegmentedSelector(
                options = MoreLayout.entries,
                selected = moreLayout,
                onSelected = onMoreLayoutChange,
                label = { it.displayLabel() },
                modifier = Modifier.testTag("more_layout_selector"),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
