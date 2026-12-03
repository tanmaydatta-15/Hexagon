/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Interactive Liquid Glass & Spring Motion settings page with live preview playground.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.local.SpringMotionPref
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.components.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.OneCraftGlassMotion
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.glass.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.glass.rememberGlassSurfaceTokens
import com.tanmaydatta.onecraft.ui.theme.OneCraftGreenDark
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LiquidGlassSettingsScreen(
    settings: OneCraftSettings,
    onSelectGlassMode: (GlassModePref) -> Unit,
    onSelectSpringMotion: (SpringMotionPref) -> Unit,
    onToggleAdaptiveLuminance: (Boolean) -> Unit,
    onToggleGlassHaptics: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalOneCraftHaptics.current
    val scope = rememberCoroutineScope()
    val bounceAnim = remember { Animatable(0f) }
    var brightBackdropPreview by remember { mutableStateOf(false) }

    val previewScale by animateFloatAsState(
        targetValue = if (bounceAnim.value > 0.5f) 1.07f else 1f,
        animationSpec = OneCraftGlassMotion.floatSpring(),
        label = "glass_preview_bounce_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("liquid_glass_settings_screen"),
        contentPadding = PaddingValues(bottom = 44.dp)
    ) {
        item(key = "header") {
            OneCraftSubScreenHeader(
                title = "Liquid Glass & Motion",
                onBack = onBack,
                backTestTag = "liquid_glass_back_btn"
            )
        }

        // Interactive Live Preview Playground
        item(key = "live_preview") {
            val previewTint = if (brightBackdropPreview) Color(0xFFE7F9EE) else Color(0xFF0E1814)
            val previewTokens = rememberGlassSurfaceTokens(
                elevated = true,
                backdropTint = previewTint,
                overArtwork = true
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(206.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        brush = if (brightBackdropPreview) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFA7F3D0),
                                    Color(0xFF34D399),
                                    Color(0xFF60A5FA),
                                    Color(0xFFFDE68A)
                                )
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF09120E),
                                    Color(0xFF143826),
                                    Color(0xFF1E293B),
                                    Color(0xFF0A0D10)
                                )
                            )
                        }
                    )
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(16.dp)
                    .testTag("liquid_glass_preview_card")
            ) {
                // Decorative ambient light orbs so Frosted / Crystal / Clear transparency is immediately visible
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .offset(x = (-18).dp, y = (-20).dp)
                        .clip(CircleShape)
                        .background(OneCraftGreenDark.copy(alpha = 0.48f))
                )
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 16.dp, y = 20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.42f))
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .oneCraftGlassSurface(
                                    shape = CircleShape,
                                    backdropTint = previewTint,
                                    overArtwork = true
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${settings.glassMode.label} • ${settings.springMotion.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = previewTokens.preferredInk
                            )
                        }
                        Box(
                            modifier = Modifier
                                .glassPressScale(pressedScale = 0.92f)
                                .oneCraftGlassSurface(
                                    shape = CircleShape,
                                    backdropTint = previewTint,
                                    overArtwork = true
                                )
                                .clickable {
                                    haptics.play(GlassFeel.ToggleOn)
                                    brightBackdropPreview = !brightBackdropPreview
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                                .testTag("glass_preview_backdrop_toggle")
                        ) {
                            Text(
                                text = if (brightBackdropPreview) "Dark Art" else "Light Art",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = previewTokens.preferredInk
                            )
                        }
                    }

                    // Live floating mini-player preview pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, (bounceAnim.value * -14f).roundToInt()) }
                            .graphicsLayer {
                                scaleX = previewScale
                                scaleY = previewScale
                            }
                            .glassPressScale(pressedScale = 0.95f)
                            .oneCraftGlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                backdropTint = previewTint,
                                overArtwork = true,
                                shadowElevation = 10.dp
                            )
                            .clickable {
                                haptics.play(GlassFeel.Bloom)
                                scope.launch {
                                    bounceAnim.snapTo(1f)
                                    bounceAnim.animateTo(
                                        targetValue = 0f,
                                        animationSpec = OneCraftGlassMotion.rawFloatSpring(settings.springMotion)
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("glass_preview_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(OneCraftGreenDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tap to test ${settings.springMotion.label} spring",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = previewTokens.preferredInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ζ=${settings.springMotion.dampingRatio} • k=${settings.springMotion.stiffness.roundToInt()} • α=${(settings.glassMode.surfaceAlpha * 100).roundToInt()}%",
                                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                    color = previewTokens.preferredSecondaryInk,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(previewTokens.preferredInk.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Test spring",
                                    tint = previewTokens.preferredInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .glassPressScale(pressedScale = 0.92f)
                                .oneCraftGlassSurface(
                                    shape = CircleShape,
                                    backdropTint = previewTint,
                                    overArtwork = true
                                )
                                .clickable {
                                    haptics.play(GlassFeel.Rise)
                                    scope.launch {
                                        bounceAnim.snapTo(1.25f)
                                        bounceAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = OneCraftGlassMotion.rawFloatSpring(settings.springMotion)
                                        )
                                    }
                                }
                                .padding(vertical = 9.dp)
                                .testTag("glass_preview_spring_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = previewTokens.preferredInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Bounce Demo",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = previewTokens.preferredInk
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .glassPressScale(pressedScale = 0.92f)
                                .oneCraftGlassSurface(
                                    shape = CircleShape,
                                    backdropTint = previewTint,
                                    overArtwork = true
                                )
                                .clickable {
                                    scope.launch {
                                        haptics.cascade(count = 4, feel = GlassFeel.Tick, stepDelayMs = 36L)
                                    }
                                }
                                .padding(vertical = 9.dp)
                                .testTag("glass_preview_haptic_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = previewTokens.preferredInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Cascade Haptics",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = previewTokens.preferredInk
                                )
                            }
                        }
                    }
                }
            }
        }

        // Glass Material Mode Section
        item(key = "glass_mode_header") {
            SettingsSectionHeader("Glass Material Mode")
        }
        item(key = "glass_mode_group") {
            SettingsCardGroup {
                GlassModePref.entries.forEachIndexed { idx, mode ->
                    val selected = settings.glassMode == mode
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPressScale(pressedScale = 0.985f, feelOnPress = null)
                                .clickable {
                                    haptics.play(GlassFeel.Tap)
                                    onSelectGlassMode(mode)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("glass_mode_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = if (selected) OneCraftGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) OneCraftGreenDark.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (mode == GlassModePref.AMOLED_OFF) "0% blur" else "α ${(mode.surfaceAlpha * 100).roundToInt()}%",
                                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                            color = if (selected) OneCraftGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = OneCraftGreenDark,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (idx < GlassModePref.entries.lastIndex) {
                            SettingsRowDivider()
                        }
                    }
                }
            }
        }

        // Spring Physics Presets Section
        item(key = "spring_header") {
            SettingsSectionHeader("Spring Physics Motion")
        }
        item(key = "spring_group") {
            SettingsCardGroup {
                SpringMotionPref.entries.forEachIndexed { idx, preset ->
                    val selected = settings.springMotion == preset
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPressScale(pressedScale = 0.985f, feelOnPress = null)
                                .clickable {
                                    haptics.play(GlassFeel.Confirm)
                                    onSelectSpringMotion(preset)
                                    scope.launch {
                                        bounceAnim.snapTo(1.1f)
                                        bounceAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = OneCraftGlassMotion.rawFloatSpring(preset)
                                        )
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("spring_preset_${preset.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (selected) OneCraftGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) OneCraftGreenDark.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "ζ=${preset.dampingRatio} • k=${preset.stiffness.roundToInt()}",
                                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                            color = if (selected) OneCraftGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = OneCraftGreenDark,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (idx < SpringMotionPref.entries.lastIndex) {
                            SettingsRowDivider()
                        }
                    }
                }
            }
        }

        // Optics & Haptics Toggles
        item(key = "optics_header") {
            SettingsSectionHeader("Optics & Tactile Feedback")
        }
        item(key = "optics_group") {
            SettingsCardGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("setting_adaptive_luminance"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(15.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adaptive luminance ink",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically invert glass labels over bright or dark artwork",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OneCraftSwitch(
                        checked = settings.adaptiveGlassLuminance,
                        onCheckedChange = { enabled ->
                            haptics.play(if (enabled) GlassFeel.ToggleOn else GlassFeel.ToggleOff)
                            onToggleAdaptiveLuminance(enabled)
                        }
                    )
                }
                SettingsRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("setting_glass_haptics"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(15.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Synchronized glass haptics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Crisp tactile clicks and cascading ticks for pills and dock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OneCraftSwitch(
                        checked = settings.glassHapticsEnabled,
                        onCheckedChange = { enabled ->
                            onToggleGlassHaptics(enabled)
                        }
                    )
                }
            }
        }
    }
}
