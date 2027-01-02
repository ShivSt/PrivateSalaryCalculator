// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.components.CardShape
import app.shiv.salarycalc.ui.components.SegmentedSelector
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/**
 * Lumen-inspired grouped settings card: a semantic section heading above one clipped
 * rounded card containing rows separated by dividers (#269).
 */
@Composable
internal fun SettingsGroup(
    title: String,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .padding(start = Spacing.CardPadding, top = Spacing.Sm)
                .semantics { heading() }
                .testTag("settings_group_$tag"),
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = UiDimensions.CardElevation),
    ) {
        Column(content = content)
    }
}

@Composable
internal fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = Spacing.CardPadding),
        color = MaterialTheme.colorScheme.surfaceVariant,
    )
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier =
            Modifier
                .size(UiDimensions.IconBadgeSize)
                .clip(CircleShape)
                .background(tint.copy(alpha = UiDimensions.ICON_BADGE_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(UiDimensions.MediumIconSize),
        )
    }
}

@Composable
internal fun <T> SettingsPickerRow(
    label: String,
    icon: ImageVector,
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    labelFor: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.Card, vertical = Spacing.Xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIconBadge(icon, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.BadgeGap))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Spacing.MediumGap))
        SegmentedSelector(
            options = options,
            selected = selected,
            onSelected = onSelected,
            label = labelFor,
        )
    }
}

@Composable
internal fun SettingsResetRow(
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("settings_reset_row")
                .clickable(onClick = onReset)
                .padding(horizontal = Spacing.Card, vertical = Spacing.Xxl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(Icons.Filled.RestartAlt, MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(Spacing.BadgeGap))
        Text(
            text = stringResource(R.string.settings_reset_all),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
    }
}
