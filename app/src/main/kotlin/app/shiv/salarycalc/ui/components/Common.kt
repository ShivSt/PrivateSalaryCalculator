// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.IndianAmountOutputTransformation
import app.shiv.salarycalc.ui.amountToInputText
import app.shiv.salarycalc.ui.capAmountInput
import app.shiv.salarycalc.ui.formatInr
import app.shiv.salarycalc.ui.isMalformedAmount
import app.shiv.salarycalc.ui.mapSanitizedOffset
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions
import app.shiv.salarycalc.ui.toAmountOrNull
import kotlinx.coroutines.flow.drop

/** Corner shapes shared across the app, sourced from [UiDimensions] (#290). */
val CardShape = UiDimensions.CardShape
val TileShape = UiDimensions.TileShape

/**
 * Responsive screen scaffold: a vertically-scrolling column whose content is
 * width-capped and centred on large screens (tablets / landscape), and edge-to-edge
 * with comfortable padding on phones.
 */
@Composable
fun AdaptiveScreen(
    modifier: Modifier = Modifier,
    maxContentWidth: androidx.compose.ui.unit.Dp = UiDimensions.MaxPhoneContentWidth,
    content: ColumnScopeContent,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= maxContentWidth
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalBottomContentSpacer.current)
                    .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (wide) Spacing.ScreenHorizontalWide else Spacing.ScreenHorizontal,
                            vertical = Spacing.ScreenVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
            ) {
                content()
            }
        }
    }
}

typealias ColumnScopeContent = @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit

/**
 * Responsive calculator scaffold. Phones keep the single scrolling column; at wide
 * widths (tablets and landscape, >= [TWO_PANE_MIN_WIDTH_DP]) inputs and results are shown
 * side by side, each pane scrolling independently.
 */
@Composable
fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = UiDimensions.MaxTwoPaneContentWidth,
    inputs: ColumnScopeContent,
    results: ColumnScopeContent,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (!isTwoPaneLayout(maxWidth.value)) {
            val sidePadding = if (maxWidth >= UiDimensions.MaxPhoneContentWidth) Spacing.ScreenHorizontalWide else Spacing.ScreenHorizontal
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = UiDimensions.MaxPhoneContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = sidePadding, vertical = Spacing.ScreenVertical),
                    verticalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
                ) {
                    inputs()
                    results()
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier =
                        Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.ScreenHorizontalWide, vertical = Spacing.ScreenVertical),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.TwoPaneGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(bottom = LocalBottomContentSpacer.current)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
                        content = inputs,
                    )
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(bottom = LocalBottomContentSpacer.current)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.ContentGap),
                        content = results,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: ColumnScopeContent,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = UiDimensions.CardElevation),
    ) {
        Column(modifier = Modifier.padding(Spacing.CardPadding)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = Spacing.DividerVertical),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
            content()
        }
    }
}

/** A card whose body can be collapsed/expanded by tapping its header. */
@Composable
fun ExpandableSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    subtitle: String? = null,
    content: ColumnScopeContent,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val expandedState = stringResource(R.string.state_expanded)
    val collapsedState = stringResource(R.string.state_collapsed)
    val expandLabel = stringResource(R.string.action_expand)
    val collapseLabel = stringResource(R.string.action_collapse)
    val hapticToggle = rememberHapticClick { expanded = !expanded }
    val toggleLabel = if (expanded) collapseLabel else expandLabel
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = UiDimensions.CardElevation),
    ) {
        Column {
            // Padding is inside the clickable modifier so the standard ripple covers the
            // full header strip (edge to edge), not just the title text (#247).
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(Spacing.CardPadding)
                        .semantics {
                            stateDescription = if (expanded) expandedState else collapsedState
                        }.clickable(
                            role = Role.Button,
                            onClickLabel = toggleLabel,
                            onClick = hapticToggle,
                        ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (subtitle != null && !expanded) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = toggleLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(horizontal = Spacing.CardPadding)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = Spacing.DividerVertical),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    content()
                }
            }
        }
    }
}

/** A headline metric tile (e.g. monthly take-home). Meant to sit in a Row of tiles. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    Card(
        modifier = modifier,
        shape = TileShape,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
    ) {
        Column(Modifier.padding(Spacing.TilePadding)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.SmallGap))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (caption != null) {
                Text(
                    caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ResultRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color? = null,
) {
    val labelStyle =
        if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    val resolvedValueColor = valueColor ?: MaterialTheme.colorScheme.onSurface
    val fontScale = LocalDensity.current.fontScale

    if (fontScale >= UiDimensions.LARGE_FONT_SCALE_THRESHOLD) {
        // At large accessibility font sizes a side-by-side row leaves no room for long
        // labels, so stack the value under the label and keep it end-aligned.
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.RowVertical),
        ) {
            Text(
                text = label,
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Spacing.Xxs))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
                color = resolvedValueColor,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        BoxWithConstraints(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.RowVertical),
        ) {
            val rowMaxWidth = maxWidth
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.BadgeGap))
                // Cap the value at 55% so a very large number can never squeeze the
                // label out; it wraps onto a second line instead.
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
                    color = resolvedValueColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(max = rowMaxWidth * 0.55f),
                )
            }
        }
    }
}

@Composable
fun AmountField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    supporting: String? = null,
    maxValue: Double? = null,
) {
    val malformed = value.isMalformedAmount()
    var maxWarning by rememberSaveable { mutableStateOf(false) }
    val parsed = value.toAmountOrNull()
    val overMaxValue = if (maxValue != null && parsed != null && parsed > maxValue) maxValue else null
    val resolvedPrefix = prefix ?: stringResource(R.string.currency_symbol)
    val invalidAmountMessage = stringResource(R.string.amount_error_invalid)
    val maxAmountMessage =
        if (maxValue != null) {
            stringResource(R.string.amount_error_max, formatInr(maxValue))
        } else {
            ""
        }
    val supportingMessage =
        when {
            malformed -> invalidAmountMessage
            maxWarning && maxValue != null -> maxAmountMessage
            else -> supporting
        }

    // If another input (basic %, regime, age, PF toggle…) lowers the cap below the
    // stored value, clamp the state and surface the warning immediately.
    LaunchedEffect(overMaxValue) {
        if (overMaxValue != null) {
            maxWarning = true
            onValueChange(amountToInputText(overMaxValue.coerceAtLeast(0.0)))
        }
    }

    // Keep selection in the ungrouped text while the output transformation adds commas.
    // The field owns its TextFieldState; the parent's `value` stays the source of truth.
    // External changes (reset, preset, clamp) replace the text and move the caret to the
    // end, while edits made inside the field already match `value` and are skipped.
    val fieldState = rememberTextFieldState(initialText = value)
    LaunchedEffect(value) {
        if (fieldState.text.toString() != value) {
            fieldState.setTextAndPlaceCursorAtEnd(value)
        }
    }
    // Report edits to the caller once the input transformation has sanitized and capped them.
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.drop(1).collect(onValueChange)
    }
    val inputTransformation =
        remember(maxValue) {
            InputTransformation {
                // Cursor/selection-only changes have no text edits; don't replace the buffer
                // and disturb the caret on Android 17's IME (issue #242).
                if (changes.changeCount == 0) return@InputTransformation
                val typed = asCharSequence().toString()
                val capped = capAmountInput(typed, maxValue)
                maxWarning = capped.clamped
                if (capped.text != typed) {
                    val start =
                        mapSanitizedOffset(typed, selection.start)
                            .coerceIn(0, capped.text.length)
                    val end =
                        mapSanitizedOffset(typed, selection.end)
                            .coerceIn(0, capped.text.length)
                    replace(0, length, capped.text)
                    selection =
                        if (capped.clamped) {
                            TextRange(capped.text.length)
                        } else {
                            TextRange(start, end)
                        }
                }
            }
        }

    OutlinedTextField(
        state = fieldState,
        inputTransformation = inputTransformation,
        outputTransformation = IndianAmountOutputTransformation,
        label = { Text(label) },
        prefix = { Text(resolvedPrefix) },
        lineLimits = TextFieldLineLimits.SingleLine,
        isError = malformed || maxWarning,
        shape = TileShape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        supportingText =
            if (supportingMessage != null) {
                { Text(supportingMessage) }
            } else {
                null
            },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    switchModifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.Sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier =
                    Modifier
                        .size(UiDimensions.IconBadgeSize)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = UiDimensions.ICON_BADGE_ALPHA)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(UiDimensions.MediumIconSize),
                )
            }
            Spacer(Modifier.width(Spacing.BadgeGap))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(Spacing.BadgeGap))
        Switch(
            checked = checked,
            onCheckedChange = rememberHapticChange(onCheckedChange),
            modifier = switchModifier.semantics { contentDescription = label },
        )
    }
}
