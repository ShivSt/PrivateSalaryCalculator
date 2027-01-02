// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.AdaptiveScreen
import app.shiv.salarycalc.ui.components.LabeledSwitch
import app.shiv.salarycalc.ui.displayLabel
import app.shiv.salarycalc.ui.feature.more.MoreLayout
import app.shiv.salarycalc.ui.theme.NavBarStyle
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.ThemeMode

/** Inline Settings home (#264): grouped Lumen-style cards with a reset action (#269). */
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
    onResetSettings: () -> Unit,
) {
    AdaptiveScreen(modifier = modifier) {
        SettingsGroup(
            title = stringResource(R.string.settings_group_display),
            tag = "DISPLAY",
        ) {
            SettingsPickerRow(
                label = stringResource(R.string.about_theme),
                icon = Icons.Filled.BrightnessAuto,
                options = ThemeMode.entries,
                selected = themeMode,
                onSelected = onThemeChange,
                labelFor = { it.displayLabel() },
                modifier = Modifier.testTag("theme_selector"),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsRowDivider()
                LabeledSwitch(
                    label = stringResource(R.string.about_dynamic_color),
                    description = stringResource(R.string.about_dynamic_color_desc),
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    icon = Icons.Filled.AutoAwesome,
                    modifier = Modifier.padding(horizontal = Spacing.CardPadding),
                )
            }
            SettingsRowDivider()
            SettingsPickerRow(
                label = stringResource(R.string.more_layout_label),
                icon = Icons.Filled.GridView,
                options = MoreLayout.entries,
                selected = moreLayout,
                onSelected = onMoreLayoutChange,
                labelFor = { it.displayLabel() },
                modifier = Modifier.testTag("more_layout_selector"),
            )
        }

        SettingsGroup(
            title = stringResource(R.string.settings_group_navigation),
            tag = "NAVIGATION",
        ) {
            SettingsPickerRow(
                label = stringResource(R.string.nav_bar_style_label),
                icon = Icons.Filled.Navigation,
                options = NavBarStyle.entries,
                selected = navBarStyle,
                onSelected = onNavBarStyleChange,
                labelFor = { it.displayLabel() },
                modifier = Modifier.testTag("nav_bar_style_selector"),
            )
        }

        SettingsGroup(
            title = stringResource(R.string.settings_group_interaction_privacy),
            tag = "INTERACTION_PRIVACY",
        ) {
            LabeledSwitch(
                label = stringResource(R.string.about_haptic_feedback),
                description = stringResource(R.string.about_haptic_feedback_desc),
                checked = hapticFeedback,
                onCheckedChange = onHapticFeedbackChange,
                icon = Icons.Filled.Vibration,
                modifier = Modifier.padding(horizontal = Spacing.CardPadding),
                switchModifier = Modifier.testTag("haptic_feedback_switch"),
            )
            SettingsRowDivider()
            LabeledSwitch(
                label = stringResource(R.string.about_block_screenshots),
                description = stringResource(R.string.about_block_screenshots_desc),
                checked = blockScreenshots,
                onCheckedChange = onBlockScreenshotsChange,
                icon = Icons.Filled.Shield,
                modifier = Modifier.padding(horizontal = Spacing.CardPadding),
            )
        }

        SettingsGroup(
            title = stringResource(R.string.settings_group_reset),
            tag = "RESET",
        ) {
            SettingsResetRow(onReset = onResetSettings)
        }
        Spacer(Modifier.height(Spacing.BottomBreathingRoom))
    }
}
