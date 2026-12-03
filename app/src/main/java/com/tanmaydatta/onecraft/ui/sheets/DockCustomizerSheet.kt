/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Interactive Studio Dock Customizer sheet allowing users to pin, unpin, and reorder 4–5 quick tools.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.DEFAULT_PINNED_STUDIO_TOOLS
import com.tanmaydatta.onecraft.ui.components.StudioToolId
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.glass.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.theme.OneCraftGreenDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockCustomizerSheet(
    currentPinnedIds: List<String>,
    onSavePinnedIds: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalOneCraftHaptics.current
    var pinnedTools by remember(currentPinnedIds) {
        mutableStateOf(StudioToolId.resolvePinned(currentPinnedIds))
    }
    val availableTools = remember(pinnedTools) {
        StudioToolId.entries.filterNot { it in pinnedTools }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
                .testTag("dock_customizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Studio Dock",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose 1–6 tools and drag or reorder your floating + toolbar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        haptics.play(GlassFeel.Tick)
                        pinnedTools = StudioToolId.resolvePinned(DEFAULT_PINNED_STUDIO_TOOLS)
                    },
                    modifier = Modifier.testTag("dock_customizer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset default tools"
                    )
                }
            }

            // TOOLBAR Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOOLBAR (${pinnedTools.size}/6)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = OneCraftGreenDark
                )
                Text(
                    text = "Drag handle or tap arrows",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pinnedTools.forEachIndexed { index, tool ->
                    var accumulatedDrag by remember(tool.id, index) { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .oneCraftGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevated = true
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("dock_pinned_row_${tool.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag to reorder ${tool.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(22.dp)
                                    .pointerInput(tool.id, pinnedTools) {
                                        detectVerticalDragGestures(
                                            onDragEnd = { accumulatedDrag = 0f },
                                            onDragCancel = { accumulatedDrag = 0f }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            accumulatedDrag += dragAmount
                                            val threshold = 48f
                                            if (accumulatedDrag > threshold && index < pinnedTools.lastIndex) {
                                                accumulatedDrag = 0f
                                                haptics.play(GlassFeel.Detent)
                                                val updated = pinnedTools.toMutableList()
                                                val moved = updated.removeAt(index)
                                                updated.add(index + 1, moved)
                                                pinnedTools = updated
                                            } else if (accumulatedDrag < -threshold && index > 0) {
                                                accumulatedDrag = 0f
                                                haptics.play(GlassFeel.Detent)
                                                val updated = pinnedTools.toMutableList()
                                                val moved = updated.removeAt(index)
                                                updated.add(index - 1, moved)
                                                pinnedTools = updated
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tool.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tool.shortDescription,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.Tick)
                                        val updated = pinnedTools.toMutableList()
                                        val moved = updated.removeAt(index)
                                        updated.add(index - 1, moved)
                                        pinnedTools = updated
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            if (index < pinnedTools.lastIndex) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.Tick)
                                        val updated = pinnedTools.toMutableList()
                                        val moved = updated.removeAt(index)
                                        updated.add(index + 1, moved)
                                        pinnedTools = updated
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            if (pinnedTools.size > 1) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.ToggleOff)
                                        pinnedTools = pinnedTools.filterNot { it == tool }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = "Unpin ${tool.label}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // OFF THE DOCK Section
            if (availableTools.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "OFF THE DOCK",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableTools.forEach { tool ->
                        val canPin = pinnedTools.size < 6
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPressScale(pressedScale = 0.98f, enabled = canPin, feelOnPress = null)
                                .oneCraftGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    elevated = false
                                )
                                .clickable(enabled = canPin) {
                                    haptics.play(GlassFeel.ToggleOn)
                                    pinnedTools = pinnedTools + tool
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("dock_available_row_${tool.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(tool.accentColor.copy(alpha = if (canPin) 0.9f else 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (canPin) 1f else 0.5f)
                                    )
                                    Text(
                                        text = tool.shortDescription,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = "Pin ${tool.label}",
                                    tint = if (canPin) OneCraftGreenDark else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        haptics.play(GlassFeel.Confirm)
                        onSavePinnedIds(pinnedTools.map { it.id })
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OneCraftGreenDark,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("dock_customizer_save_btn")
                ) {
                    Text("Save Dock", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
