// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.components

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.shiv.salarycalc.R
import app.shiv.salarycalc.ui.theme.Spacing
import app.shiv.salarycalc.ui.theme.UiDimensions

/**
 * User-initiated copy/share controls for an estimate. Nothing leaves the app until one of
 * these buttons is tapped: Copy uses the system clipboard and Share opens the system share
 * sheet via ACTION_SEND. No network permission is involved.
 */
@Composable
fun SummaryActions(
    summary: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copied by remember(summary) { mutableStateOf(false) }
    val copyLabel =
        stringResource(
            if (copied) R.string.summary_copied_button else R.string.summary_copy_button,
        )
    val shareLabel = stringResource(R.string.summary_share_button)
    val privacyNote =
        stringResource(
            if (copied) R.string.summary_copied_note else R.string.summary_privacy_note,
        )
    val copyTooltip = stringResource(R.string.tooltip_copy_summary)
    val shareTooltip = stringResource(R.string.tooltip_share_summary)
    val hapticCopy =
        rememberHapticClick {
            copySummary(context, summary)
            copied = true
        }
    val hapticShare = rememberHapticClick { shareSummary(context, summary) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.StandardGap),
        ) {
            Box(Modifier.weight(1f)) {
                WithTooltip(tooltip = copyTooltip) {
                    OutlinedButton(
                        onClick = hapticCopy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(UiDimensions.SmallIconSize),
                        )
                        Spacer(Modifier.width(Spacing.StandardGap))
                        Text(copyLabel)
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                WithTooltip(tooltip = shareTooltip) {
                    Button(
                        onClick = hapticShare,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(UiDimensions.SmallIconSize),
                        )
                        Spacer(Modifier.width(Spacing.StandardGap))
                        Text(shareLabel)
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.StandardGap))
        Text(
            text = privacyNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun copySummary(
    context: Context,
    text: String,
) {
    val clipboard =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
    val clip = ClipData.newPlainText(context.getString(R.string.summary_clip_label), text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Keep salary figures out of the Android 13+ clipboard preview.
        clip.description.extras =
            PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
    }
    clipboard.setPrimaryClip(clip)
}

private fun shareSummary(
    context: Context,
    text: String,
) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.summary_clip_label))
            putExtra(Intent.EXTRA_TEXT, text)
        }
    context.startActivity(
        Intent.createChooser(send, context.getString(R.string.summary_share_chooser_title)),
    )
}
