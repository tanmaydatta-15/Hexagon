/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Reusable Liquid Glass surfaces, pills, and cards adapting across AMOLED Off, Frosted, Crystal, and Clear modes.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.glass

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmaydatta.hexagon.data.local.GlassModePref

/**
 * Applies the active Hexagon Liquid Glass material (Pure AMOLED Off, Frosted, Crystal, or Clear)
 * with specular border rim lighting and optional Crystal inner rim sheen.
 */
fun Modifier.hexagonGlassSurface(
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

@Composable
fun HexagonGlassPill(
    modifier: Modifier = Modifier,
    backdropTint: Color? = null,
    overArtwork: Boolean = false,
    shadowElevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    feel: GlassFeel = GlassFeel.Tap,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHexagonHaptics.current
    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.glassPressScale(pressedScale = 0.94f, feelOnPress = null)
                } else {
                    Modifier
                }
            )
            .hexagonGlassSurface(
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
fun HexagonGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backdropTint: Color? = null,
    overArtwork: Boolean = false,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHexagonHaptics.current
    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.glassPressScale(pressedScale = 0.97f, feelOnPress = null)
                } else {
                    Modifier
                }
            )
            .hexagonGlassSurface(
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
