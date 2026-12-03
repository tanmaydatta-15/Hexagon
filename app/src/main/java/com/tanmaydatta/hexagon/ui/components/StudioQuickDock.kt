/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Expandable + Quick-Action Studio Dock with spring-physics 45° morphing and cascading haptics.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.hexagon.ui.glass.GlassFeel
import com.tanmaydatta.hexagon.ui.glass.HexagonGlassMotion
import com.tanmaydatta.hexagon.ui.glass.LocalHexagonHaptics
import com.tanmaydatta.hexagon.ui.glass.glassPressScale
import com.tanmaydatta.hexagon.ui.glass.hexagonGlassSurface
import com.tanmaydatta.hexagon.ui.theme.HexagonGreenDark
import com.tanmaydatta.hexagon.ui.theme.isLightScheme
import kotlinx.coroutines.delay

enum class StudioToolId(
    val id: String,
    val label: String,
    val shortDescription: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    DOWNLOAD_URL(
        id = "download",
        label = "Download URL",
        shortDescription = "Configure before download (yt-dlp)",
        icon = Icons.Rounded.Download,
        accentColor = Color(0xFFF59E0B)
    ),
    COMPRESS_VIDEO(
        id = "video",
        label = "Compress Video",
        shortDescription = "Video Lab AV1 / HEVC / H.264",
        icon = Icons.Rounded.Videocam,
        accentColor = Color(0xFF6366F1)
    ),
    CONVERT_PHOTO(
        id = "photo",
        label = "Convert Photo",
        shortDescription = "Photo Studio AVIF / JXL / WebP",
        icon = Icons.Rounded.Image,
        accentColor = Color(0xFFEC4899)
    ),
    EXTRACT_AUDIO(
        id = "audio",
        label = "Extract Audio",
        shortDescription = "Audio Forge IAMF / Opus / FLAC / M4A",
        icon = Icons.Rounded.AudioFile,
        accentColor = Color(0xFF10B981)
    ),
    SCAN_MEDIA(
        id = "scan",
        label = "Scan Local Media",
        shortDescription = "Refresh device MediaStore library",
        icon = Icons.Rounded.Refresh,
        accentColor = Color(0xFF06B6D4)
    ),
    CODEC_RADAR(
        id = "codecs",
        label = "Codec Radar",
        shortDescription = "Hardware AV1 / VP9 / HEVC / Opus check",
        icon = Icons.Rounded.DeveloperBoard,
        accentColor = Color(0xFF3B82F6)
    ),
    EQUALIZER(
        id = "eq",
        label = "10-Band EQ",
        shortDescription = "2D Tone Pad, Bass & Surround",
        icon = Icons.Rounded.GraphicEq,
        accentColor = Color(0xFF8B5CF6)
    ),
    REPLAY_DECK(
        id = "replay",
        label = "Replay Stories",
        shortDescription = "Animated local listening highlights",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = Color(0xFF30D158)
    );

    companion object {
        fun resolvePinned(pinnedIds: List<String>): List<StudioToolId> {
            val mapped = pinnedIds.mapNotNull { key -> entries.find { it.id == key } }.distinct()
            return if (mapped.isEmpty()) {
                listOf(DOWNLOAD_URL, COMPRESS_VIDEO, CONVERT_PHOTO, EXTRACT_AUDIO, SCAN_MEDIA)
            } else {
                mapped.take(5)
            }
        }
    }
}

/**
 * Floating morphing `+` pill that rotates 45° with spring physics and fans upward into a staggered
 * stack of color-coded Liquid Glass quick-action pills with cascading haptic ticks.
 */
@Composable
fun ExpandableStudioQuickDock(
    pinnedToolIds: List<String>,
    onTriggerTool: (StudioToolId) -> Unit,
    onOpenCustomizeDock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHexagonHaptics.current
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    var expanded by rememberSaveable { mutableStateOf(false) }

    val activeTools = remember(pinnedToolIds) {
        StudioToolId.resolvePinned(pinnedToolIds)
    }

    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = HexagonGlassMotion.floatSpring(),
        label = "studio_dock_fab_rotation"
    )

    LaunchedEffect(expanded) {
        if (expanded) {
            haptics.play(GlassFeel.Rise)
            delay(40L)
            haptics.cascade(count = activeTools.size.coerceAtMost(5), feel = GlassFeel.Tick, stepDelayMs = 26L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Soft dismiss scrim when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isLight) 0.22f else 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.play(GlassFeel.Fall)
                        expanded = false
                    }
            )
        }

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Staggered vertical stack of quick-action pills
            activeTools.forEachIndexed { index, tool ->
                val reverseOrder = activeTools.lastIndex - index
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn() +
                        slideInVertically(
                            animationSpec = HexagonGlassMotion.offsetSpring(
                                stiffnessMultiplier = (1.15f - reverseOrder * 0.08f).coerceAtLeast(0.75f)
                            ),
                            initialOffsetY = { (it * (reverseOrder + 1) * 0.45f).toInt() }
                        ) +
                        scaleIn(
                            animationSpec = HexagonGlassMotion.floatSpring(),
                            initialScale = 0.82f
                        ),
                    exit = fadeOut() +
                        slideOutVertically(targetOffsetY = { it / 2 }) +
                        scaleOut(targetScale = 0.85f)
                ) {
                    StudioQuickActionPill(
                        label = tool.label,
                        icon = tool.icon,
                        accentColor = tool.accentColor,
                        onClick = {
                            haptics.play(GlassFeel.Confirm)
                            expanded = false
                            onTriggerTool(tool)
                        },
                        testTag = "studio_dock_action_${tool.id}"
                    )
                }
            }

            // Customize Dock mini-pill when expanded
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + scaleIn(animationSpec = HexagonGlassMotion.floatSpring(), initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f)
            ) {
                Box(
                    modifier = Modifier
                        .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
                        .hexagonGlassSurface(
                            shape = CircleShape,
                            elevated = true,
                            shadowElevation = 6.dp
                        )
                        .clickable {
                            haptics.play(GlassFeel.Tap)
                            expanded = false
                            onOpenCustomizeDock()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("studio_dock_customize_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize dock",
                            tint = HexagonGreenDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Customize Dock",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Primary Morphing + Glass Pill Button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
                    .hexagonGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevated = true,
                        backdropTint = if (expanded) Color(0xFF1C1C1E) else HexagonGreenDark.copy(alpha = 0.22f),
                        shadowElevation = 12.dp
                    )
                    .clickable {
                        if (expanded) {
                            haptics.play(GlassFeel.Fall)
                        }
                        expanded = !expanded
                    }
                    .testTag("studio_quick_dock_fab"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                            } else {
                                HexagonGreenDark
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (expanded) "Close Studio Quick Dock" else "Open Studio Quick Dock",
                        tint = if (expanded) MaterialTheme.colorScheme.onSurface else Color.Black,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioQuickActionPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
            .hexagonGlassSurface(
                shape = CircleShape,
                elevated = true,
                backdropTint = accentColor.copy(alpha = 0.14f),
                shadowElevation = 10.dp
            )
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
