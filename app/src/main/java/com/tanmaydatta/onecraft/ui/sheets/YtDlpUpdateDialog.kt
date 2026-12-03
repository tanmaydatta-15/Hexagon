/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Seal-style Update yt-dlp dialog (Stable vs Nightly channels + Off / Every day / Every week auto-update).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.YtDlpAutoUpdatePref
import com.tanmaydatta.onecraft.data.local.YtDlpChannelPref

@Composable
fun YtDlpUpdateDialog(
    currentVersionLabel: String,
    selectedChannel: YtDlpChannelPref,
    selectedInterval: YtDlpAutoUpdatePref,
    isUpdating: Boolean,
    onSaveAndUpdateNow: (YtDlpChannelPref, YtDlpAutoUpdatePref) -> Unit,
    onSaveOnly: (YtDlpChannelPref, YtDlpAutoUpdatePref) -> Unit,
    onDismiss: () -> Unit
) {
    var channel by remember(selectedChannel) { mutableStateOf(selectedChannel) }
    var interval by remember(selectedInterval) { mutableStateOf(selectedInterval) }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdateAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Update yt-dlp",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ytdlp_update_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = currentVersionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Update channel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtDlpChannelPref.entries.forEach { option ->
                        val isSelected = channel == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { channel = option }
                                .testTag("ytdlp_channel_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { channel = option }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (option == YtDlpChannelPref.STABLE) {
                                            "Recommended stable extractor releases"
                                        } else {
                                            "Bleeding-edge nightly fixes for site changes"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Auto update",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    YtDlpAutoUpdatePref.entries.forEach { pref ->
                        FilterChip(
                            selected = interval == pref,
                            onClick = { interval = pref },
                            label = { Text(pref.label) },
                            modifier = Modifier.testTag("ytdlp_auto_${pref.name.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndUpdateNow(channel, interval) },
                enabled = !isUpdating,
                shape = CircleShape,
                modifier = Modifier.testTag("ytdlp_update_now_btn")
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isUpdating) "Updating..." else "Update")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onSaveOnly(channel, interval)
                    onDismiss()
                },
                enabled = !isUpdating
            ) {
                Text("Save & Close")
            }
        }
    )
}
