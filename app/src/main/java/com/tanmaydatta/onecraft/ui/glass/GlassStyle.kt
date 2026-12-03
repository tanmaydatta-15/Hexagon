/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Liquid Glass style tokens, surface alpha profiles, and luminance-adaptive ink helpers.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.glass

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.data.local.SpringMotionPref
import com.tanmaydatta.onecraft.ui.theme.isLightScheme

@Immutable
data class GlassConfig(
    val mode: GlassModePref = GlassModePref.FROSTED,
    val springPreset: SpringMotionPref = SpringMotionPref.BALANCED,
    val adaptiveLuminance: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceDynamicBlur: Boolean = false,
    val reduceAnimation: Boolean = false
) {
    val effectiveMode: GlassModePref
        get() = if (reduceDynamicBlur && mode != GlassModePref.AMOLED_OFF) {
            GlassModePref.AMOLED_OFF
        } else {
            mode
        }

    val isGlassActive: Boolean
        get() = effectiveMode != GlassModePref.AMOLED_OFF
}

val LocalGlassConfig = compositionLocalOf { GlassConfig() }

@Immutable
data class GlassSurfaceTokens(
    val fillBrush: Brush,
    val solidFill: Color,
    val borderBrush: Brush,
    val innerRimColor: Color,
    val borderWidth: Dp,
    val blurRadius: Dp,
    val preferredInk: Color,
    val preferredSecondaryInk: Color
)

/**
 * Computes luminance-adaptive ink colors so text/icons stay crisp on bright or dark glass backdrops.
 */
object AdaptiveInk {
    fun resolve(
        backdropColor: Color?,
        isLightTheme: Boolean,
        adaptiveEnabled: Boolean
    ): Pair<Color, Color> {
        if (!adaptiveEnabled || backdropColor == null) {
            return if (isLightTheme) {
                Color(0xFF0A0A0D) to Color(0xFF636368)
            } else {
                Color(0xFFFFFFFF) to Color(0xFFAEAEB2)
            }
        }
        val lum = backdropColor.luminance()
        return if (lum > 0.52f) {
            Color(0xFF0A0A0D) to Color(0xFF424248)
        } else {
            Color(0xFFFFFFFF) to Color(0xFFD6D6DC)
        }
    }
}

@Composable
fun rememberGlassSurfaceTokens(
    config: GlassConfig = LocalGlassConfig.current,
    elevated: Boolean = true,
    backdropTint: Color? = null,
    overArtwork: Boolean = false
): GlassSurfaceTokens {
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.isLightScheme()
    val effectiveMode = config.effectiveMode

    val (primaryInk, secondaryInk) = AdaptiveInk.resolve(
        backdropColor = backdropTint,
        isLightTheme = isLight,
        adaptiveEnabled = config.adaptiveLuminance && (effectiveMode == GlassModePref.CRYSTAL || effectiveMode == GlassModePref.CLEAR || overArtwork)
    )

    return when (effectiveMode) {
        GlassModePref.AMOLED_OFF -> {
            val solid = when {
                overArtwork -> Color(0xFF141418).copy(alpha = 0.94f)
                isLight && elevated -> Color.White
                isLight -> Color(0xFFF5F5F7)
                elevated -> Color(0xFF1C1C1E)
                else -> Color.Black
            }
            val border = if (isLight) Color(0x14000000) else Color(0xFF2C2C2E)
            GlassSurfaceTokens(
                fillBrush = Brush.verticalGradient(listOf(solid, solid)),
                solidFill = solid,
                borderBrush = Brush.verticalGradient(listOf(border, border)),
                innerRimColor = Color.Transparent,
                borderWidth = 0.5.dp,
                blurRadius = 0.dp,
                preferredInk = if (overArtwork) Color.White else colorScheme.onSurface,
                preferredSecondaryInk = if (overArtwork) Color.White.copy(alpha = 0.72f) else colorScheme.onSurfaceVariant
            )
        }

        GlassModePref.FROSTED -> {
            val baseAlpha = if (overArtwork) 0.74f else GlassModePref.FROSTED.surfaceAlpha
            val base = when {
                overArtwork -> (backdropTint ?: Color(0xFF181A20)).copy(alpha = baseAlpha)
                isLight -> Color.White.copy(alpha = (baseAlpha + 0.08f).coerceAtMost(0.92f))
                else -> Color(0xFF1C1C1F).copy(alpha = baseAlpha)
            }
            val bottom = when {
                overArtwork -> (backdropTint ?: Color(0xFF101217)).copy(alpha = (baseAlpha + 0.06f).coerceAtMost(0.88f))
                isLight -> Color(0xFFF2F2F7).copy(alpha = (baseAlpha + 0.04f).coerceAtMost(0.88f))
                else -> Color(0xFF131316).copy(alpha = (baseAlpha + 0.06f).coerceAtMost(0.88f))
            }
            val topBorder = if (isLight && !overArtwork) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.24f)
            val bottomBorder = if (isLight && !overArtwork) Color.Black.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.06f)
            GlassSurfaceTokens(
                fillBrush = Brush.verticalGradient(listOf(base, bottom)),
                solidFill = base,
                borderBrush = Brush.verticalGradient(listOf(topBorder, bottomBorder)),
                innerRimColor = if (isLight && !overArtwork) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.07f),
                borderWidth = 0.65.dp,
                blurRadius = 18.dp,
                preferredInk = primaryInk,
                preferredSecondaryInk = secondaryInk
            )
        }

        GlassModePref.CRYSTAL -> {
            val baseAlpha = GlassModePref.CRYSTAL.surfaceAlpha
            val tint = backdropTint
            val top = when {
                tint != null -> tint.copy(alpha = baseAlpha)
                overArtwork -> Color(0xFF1E222A).copy(alpha = baseAlpha)
                isLight -> Color.White.copy(alpha = baseAlpha + 0.14f)
                else -> Color(0xFF23252B).copy(alpha = baseAlpha)
            }
            val bottom = when {
                tint != null -> tint.copy(alpha = (baseAlpha - 0.10f).coerceAtLeast(0.40f))
                overArtwork -> Color(0xFF12151C).copy(alpha = baseAlpha)
                isLight -> Color(0xFFEBEBF0).copy(alpha = baseAlpha + 0.08f)
                else -> Color(0xFF14161A).copy(alpha = baseAlpha)
            }
            val rimTop = if (isLight && !overArtwork) Color.White.copy(alpha = 0.98f) else Color.White.copy(alpha = 0.42f)
            val rimMid = Color(0xFF30D158).copy(alpha = if (isLight) 0.14f else 0.20f)
            val rimBottom = if (isLight && !overArtwork) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f)
            GlassSurfaceTokens(
                fillBrush = Brush.verticalGradient(listOf(top, bottom)),
                solidFill = top,
                borderBrush = Brush.verticalGradient(listOf(rimTop, rimMid, rimBottom)),
                innerRimColor = if (isLight && !overArtwork) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                borderWidth = 1.dp,
                blurRadius = 24.dp,
                preferredInk = primaryInk,
                preferredSecondaryInk = secondaryInk
            )
        }

        GlassModePref.CLEAR -> {
            val baseAlpha = GlassModePref.CLEAR.surfaceAlpha
            val top = when {
                backdropTint != null -> backdropTint.copy(alpha = baseAlpha)
                overArtwork -> Color.Black.copy(alpha = baseAlpha)
                isLight -> Color.White.copy(alpha = baseAlpha + 0.14f)
                else -> Color(0xFF1C1C20).copy(alpha = baseAlpha)
            }
            val bottom = when {
                backdropTint != null -> backdropTint.copy(alpha = (baseAlpha - 0.08f).coerceAtLeast(0.28f))
                overArtwork -> Color.Black.copy(alpha = (baseAlpha - 0.08f).coerceAtLeast(0.30f))
                isLight -> Color.White.copy(alpha = baseAlpha + 0.06f)
                else -> Color(0xFF101014).copy(alpha = baseAlpha)
            }
            val borderTop = if (isLight && !overArtwork) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.30f)
            val borderBottom = if (isLight && !overArtwork) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)
            GlassSurfaceTokens(
                fillBrush = Brush.verticalGradient(listOf(top, bottom)),
                solidFill = top,
                borderBrush = Brush.verticalGradient(listOf(borderTop, borderBottom)),
                innerRimColor = Color.White.copy(alpha = if (isLight && !overArtwork) 0.42f else 0.10f),
                borderWidth = 0.8.dp,
                blurRadius = 10.dp,
                preferredInk = primaryInk,
                preferredSecondaryInk = secondaryInk
            )
        }
    }
}
