/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * BitChord-matched Light & Pure AMOLED Dark theme system with Liquid Glass & Reduce Blur support.
 * Adapted with GPL-3.0 inspiration from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tanmaydatta.hexagon.data.local.GlassModePref
import com.tanmaydatta.hexagon.data.local.SpringMotionPref
import com.tanmaydatta.hexagon.ui.glass.GlassConfig
import com.tanmaydatta.hexagon.ui.glass.ProvideHexagonGlassSystem

val LocalReduceDynamicBlur = compositionLocalOf { false }
val LocalReduceAnimation = compositionLocalOf { false }
val LocalDisableBlendEffects = compositionLocalOf { false }
val LocalLiquidGlass = compositionLocalOf { true }
val LocalShowTotalDuration = compositionLocalOf { false }

private val HexagonShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val HexagonDarkColorScheme = darkColorScheme(
    primary = HexagonPrimary,
    onPrimary = HexagonOnPrimary,
    primaryContainer = HexagonPrimaryContainer,
    onPrimaryContainer = HexagonOnPrimaryContainer,
    secondary = HexagonSecondary,
    onSecondary = HexagonOnSecondary,
    secondaryContainer = HexagonSecondaryContainer,
    onSecondaryContainer = HexagonOnSecondaryContainer,
    tertiary = HexagonTertiary,
    onTertiary = HexagonOnTertiary,
    tertiaryContainer = HexagonTertiaryContainer,
    onTertiaryContainer = HexagonOnTertiaryContainer,
    error = HexagonError,
    onError = HexagonOnError,
    errorContainer = HexagonErrorContainer,
    onErrorContainer = HexagonOnErrorContainer,
    background = HexagonBackground,
    onBackground = HexagonOnBackground,
    surface = HexagonSurface,
    onSurface = HexagonOnSurface,
    surfaceVariant = HexagonSurfaceVariant,
    onSurfaceVariant = HexagonOnSurfaceVariant,
    surfaceDim = HexagonSurfaceDim,
    surfaceBright = HexagonSurfaceBright,
    surfaceContainerLowest = HexagonSurfaceContainerLowest,
    surfaceContainerLow = HexagonSurfaceContainerLow,
    surfaceContainer = HexagonSurfaceContainer,
    surfaceContainerHigh = HexagonSurfaceContainerHigh,
    surfaceContainerHighest = HexagonSurfaceContainerHighest,
    outline = HexagonOutline,
    outlineVariant = HexagonOutlineVariant,
    inverseSurface = HexagonInverseSurface,
    inverseOnSurface = HexagonInverseOnSurface,
    inversePrimary = HexagonInversePrimary
)

private val HexagonLightColorScheme = lightColorScheme(
    primary = HexagonLightPrimary,
    onPrimary = HexagonLightOnPrimary,
    primaryContainer = HexagonLightPrimaryContainer,
    onPrimaryContainer = HexagonLightOnPrimaryContainer,
    secondary = HexagonLightSecondary,
    onSecondary = HexagonLightOnSecondary,
    secondaryContainer = HexagonLightSecondaryContainer,
    onSecondaryContainer = HexagonLightOnSecondaryContainer,
    tertiary = HexagonLightTertiary,
    onTertiary = HexagonLightOnTertiary,
    tertiaryContainer = HexagonLightTertiaryContainer,
    onTertiaryContainer = HexagonLightOnTertiaryContainer,
    error = HexagonLightError,
    onError = HexagonLightOnError,
    errorContainer = HexagonLightErrorContainer,
    onErrorContainer = HexagonLightOnErrorContainer,
    background = HexagonLightBackground,
    onBackground = HexagonLightOnBackground,
    surface = HexagonLightSurface,
    onSurface = HexagonLightOnSurface,
    surfaceVariant = HexagonLightSurfaceVariant,
    onSurfaceVariant = HexagonLightOnSurfaceVariant,
    surfaceDim = HexagonLightSurfaceDim,
    surfaceBright = HexagonLightSurfaceBright,
    surfaceContainerLowest = HexagonLightSurfaceContainerLowest,
    surfaceContainerLow = HexagonLightSurfaceContainerLow,
    surfaceContainer = HexagonLightSurfaceContainer,
    surfaceContainerHigh = HexagonLightSurfaceContainerHigh,
    surfaceContainerHighest = HexagonLightSurfaceContainerHighest,
    outline = HexagonLightOutline,
    outlineVariant = HexagonLightOutlineVariant,
    inverseSurface = HexagonLightInverseSurface,
    inverseOnSurface = HexagonLightInverseOnSurface,
    inversePrimary = HexagonLightInversePrimary
)

fun ColorScheme.isLightScheme(): Boolean = background.luminance() > 0.5f

/**
 * Translucent glass capsule fill matching BitChord's frosted floating navigation bar & mini-player.
 */
fun ColorScheme.glassSurfaceColor(alpha: Float = 0.88f, reduceBlur: Boolean = false): Color {
    val isLight = isLightScheme()
    val effectiveAlpha = if (reduceBlur) 0.98f else alpha
    return if (isLight) {
        Color.White.copy(alpha = (effectiveAlpha + 0.06f).coerceAtMost(0.99f))
    } else {
        Color(0xFF1C1C1E).copy(alpha = effectiveAlpha)
    }
}

/**
 * Crisp 0.5.dp–1.dp hairline border for grouped cards & floating glass capsules.
 */
fun ColorScheme.glassBorderColor(): Color {
    return if (isLightScheme()) HexagonGlassBorderLight else HexagonGlassBorderDark
}

fun ColorScheme.hexagonDividerColor(): Color {
    return if (isLightScheme()) HexagonDividerLight else HexagonDividerDark
}

fun ColorScheme.hexagonBackPillColor(): Color {
    return if (isLightScheme()) HexagonBackPillLight else HexagonBackPillDark
}

fun ColorScheme.hexagonNavActiveColor(): Color {
    return if (isLightScheme()) HexagonNavActiveLight else HexagonNavActiveDark
}

fun ColorScheme.hexagonSwitchOnColor(): Color {
    return if (isLightScheme()) HexagonGreenLight else HexagonGreenDark
}

fun ColorScheme.hexagonSwitchOffColor(): Color {
    return if (isLightScheme()) HexagonSwitchOffLight else HexagonSwitchOffDark
}

@Composable
fun HexagonTheme(
    darkTheme: Boolean = false,
    pureBlackAmoled: Boolean = true,
    dynamicColor: Boolean = false,
    reduceDynamicBlur: Boolean = false,
    reduceAnimation: Boolean = false,
    disableBlendEffects: Boolean = false,
    liquidGlass: Boolean = true,
    glassMode: GlassModePref = if (liquidGlass) GlassModePref.FROSTED else GlassModePref.AMOLED_OFF,
    springMotion: SpringMotionPref = SpringMotionPref.BALANCED,
    adaptiveGlassLuminance: Boolean = true,
    glassHapticsEnabled: Boolean = true,
    showTotalDuration: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (darkTheme && pureBlackAmoled) {
                base.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF1C1C1E),
                    surfaceContainer = Color(0xFF1C1C1E),
                    outlineVariant = Color(0xFF2C2C2E)
                )
            } else {
                base
            }
        }
        darkTheme -> HexagonDarkColorScheme
        else -> HexagonLightColorScheme
    }

    val effectiveGlassMode = if (!liquidGlass) GlassModePref.AMOLED_OFF else glassMode
    val glassConfig = GlassConfig(
        mode = effectiveGlassMode,
        springPreset = springMotion,
        adaptiveLuminance = adaptiveGlassLuminance,
        hapticsEnabled = glassHapticsEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        reduceAnimation = reduceAnimation
    )

    CompositionLocalProvider(
        LocalReduceDynamicBlur provides reduceDynamicBlur,
        LocalReduceAnimation provides reduceAnimation,
        LocalDisableBlendEffects provides disableBlendEffects,
        LocalLiquidGlass provides (effectiveGlassMode != GlassModePref.AMOLED_OFF),
        LocalShowTotalDuration provides showTotalDuration
    ) {
        ProvideHexagonGlassSystem(config = glassConfig) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = HexagonTypography,
                shapes = HexagonShapes,
                content = content
            )
        }
    }
}
