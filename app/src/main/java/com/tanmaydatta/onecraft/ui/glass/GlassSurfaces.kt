/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Reusable Liquid Glass surfaces, pills, and cards adapting across AMOLED Off, Frosted, Crystal, and Clear modes.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.ui.theme.isLightScheme

/**
 * Applies the active OneCraft Liquid Glass material (Pure AMOLED Off, Frosted, Crystal, or Clear)
 * with specular border rim lighting and optional Crystal inner rim sheen.
 */
fun Modifier.oneCraftGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = true,
    backdropTint: Color? = null,
    overArtwork: Boolean = false,
    shadowElevation: Dp = 0.dp
): Modifier = composed {
    val config = LocalGlassConfig.current
    val tokens = rememberGlassSurfaceTokens(
        config = config,
        elevated = elevated,
        backdropTint = backdropTint,
        overArtwork = overArtwork
    )
    val effectiveShadow = if (config.effectiveMode == GlassModePref.AMOLED_OFF) {
        (shadowElevation * 0.6f)
    } else {
        shadowElevation
    }

    this
        .then(
            if (effectiveShadow > 0.dp) {
                Modifier.shadow(
                    elevation = effectiveShadow,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                    clip = false
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(brush = tokens.fillBrush, shape = shape)
        .drawWithContent {
            drawContent()
            if (config.isGlassActive && tokens.innerRimColor != Color.Transparent) {
                val sheenHeight = (size.height * 0.42f).coerceAtLeast(12f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tokens.innerRimColor.copy(alpha = tokens.innerRimColor.alpha * 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = sheenHeight
                    ),
                    size = Size(size.width, sheenHeight)
                )
                if (config.effectiveMode == GlassModePref.CRYSTAL) {
                    val inset = 1.5.dp.toPx()
                    drawRoundRect(
                        color = tokens.innerRimColor,
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (size.width - inset * 2f).coerceAtLeast(0f),
                            (size.height - inset * 2f).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }
            }
        }
        .border(width = tokens.borderWidth, brush = tokens.borderBrush, shape = shape)
}

/**
 * High-contrast Liquid Glass surface specifically for overflow menus, popups, and action sheets
 * positioned over artwork or busy text. Guarantees >= 94% opaque backdrop scrim while keeping
 * subtle specular rim lighting so underlying UI never bleeds through.
 */
fun Modifier.oneCraftHighContrastGlassMenuSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    shadowElevation: Dp = 24.dp
): Modifier = composed {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val scrimColor = if (isLight) {
        Color(0xFFF8F8FA).copy(alpha = 0.95f)
    } else {
        Color(0xFF161619).copy(alpha = 0.95f)
    }
    val rimColor = if (isLight) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    this
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.32f),
            spotColor = Color.Black.copy(alpha = 0.38f),
            clip = false
        )
        .clip(shape)
        .background(color = scrimColor, shape = shape)
        .border(width = 0.8.dp, color = rimColor, shape = shape)
}

@Composable
fun OneCraftGlassPill(
    modifier: Modifier = Modifier,
    backdropTint: Color? = null,
    overArtwork: Boolean = false,
    shadowElevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    feel: GlassFeel = GlassFeel.Tap,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalOneCraftHaptics.current
    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.glassPressScale(pressedScale = 0.94f, feelOnPress = null)
                } else {
                    Modifier
                }
            )
            .oneCraftGlassSurface(
                shape = CircleShape,
                elevated = true,
                backdropTint = backdropTint,
                overArtwork = overArtwork,
                shadowElevation = shadowElevation
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.play(feel)
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun OneCraftGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backdropTint: Color? = null,
    overArtwork: Boolean = false,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalOneCraftHaptics.current
    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.glassPressScale(pressedScale = 0.97f, feelOnPress = null)
                } else {
                    Modifier
                }
            )
            .oneCraftGlassSurface(
                shape = shape,
                elevated = true,
                backdropTint = backdropTint,
                overArtwork = overArtwork,
                shadowElevation = shadowElevation
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.play(GlassFeel.Tap)
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
