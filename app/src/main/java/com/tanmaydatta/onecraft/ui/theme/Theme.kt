/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * BitChord-matched Light & Pure AMOLED Dark theme system with Liquid Glass & Reduce Blur support.
 * Adapted with GPL-3.0 inspiration from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.theme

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
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.data.local.SpringMotionPref
import com.tanmaydatta.onecraft.ui.glass.GlassConfig
import com.tanmaydatta.onecraft.ui.glass.ProvideOneCraftGlassSystem

val LocalReduceDynamicBlur = compositionLocalOf { false }
val LocalReduceAnimation = compositionLocalOf { false }
val LocalDisableBlendEffects = compositionLocalOf { false }
val LocalLiquidGlass = compositionLocalOf { true }
val LocalShowTotalDuration = compositionLocalOf { false }

private val OneCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val OneCraftDarkColorScheme = darkColorScheme(
    primary = OneCraftPrimary,
    onPrimary = OneCraftOnPrimary,
    primaryContainer = OneCraftPrimaryContainer,
    onPrimaryContainer = OneCraftOnPrimaryContainer,
    secondary = OneCraftSecondary,
    onSecondary = OneCraftOnSecondary,
    secondaryContainer = OneCraftSecondaryContainer,
    onSecondaryContainer = OneCraftOnSecondaryContainer,
    tertiary = OneCraftTertiary,
    onTertiary = OneCraftOnTertiary,
    tertiaryContainer = OneCraftTertiaryContainer,
    onTertiaryContainer = OneCraftOnTertiaryContainer,
    error = OneCraftError,
    onError = OneCraftOnError,
    errorContainer = OneCraftErrorContainer,
    onErrorContainer = OneCraftOnErrorContainer,
    background = OneCraftBackground,
    onBackground = OneCraftOnBackground,
    surface = OneCraftSurface,
    onSurface = OneCraftOnSurface,
    surfaceVariant = OneCraftSurfaceVariant,
    onSurfaceVariant = OneCraftOnSurfaceVariant,
    surfaceDim = OneCraftSurfaceDim,
    surfaceBright = OneCraftSurfaceBright,
    surfaceContainerLowest = OneCraftSurfaceContainerLowest,
    surfaceContainerLow = OneCraftSurfaceContainerLow,
    surfaceContainer = OneCraftSurfaceContainer,
    surfaceContainerHigh = OneCraftSurfaceContainerHigh,
    surfaceContainerHighest = OneCraftSurfaceContainerHighest,
    outline = OneCraftOutline,
    outlineVariant = OneCraftOutlineVariant,
    inverseSurface = OneCraftInverseSurface,
    inverseOnSurface = OneCraftInverseOnSurface,
    inversePrimary = OneCraftInversePrimary
)

private val OneCraftLightColorScheme = lightColorScheme(
    primary = OneCraftLightPrimary,
    onPrimary = OneCraftLightOnPrimary,
    primaryContainer = OneCraftLightPrimaryContainer,
    onPrimaryContainer = OneCraftLightOnPrimaryContainer,
    secondary = OneCraftLightSecondary,
    onSecondary = OneCraftLightOnSecondary,
    secondaryContainer = OneCraftLightSecondaryContainer,
    onSecondaryContainer = OneCraftLightOnSecondaryContainer,
    tertiary = OneCraftLightTertiary,
    onTertiary = OneCraftLightOnTertiary,
    tertiaryContainer = OneCraftLightTertiaryContainer,
    onTertiaryContainer = OneCraftLightOnTertiaryContainer,
    error = OneCraftLightError,
    onError = OneCraftLightOnError,
    errorContainer = OneCraftLightErrorContainer,
    onErrorContainer = OneCraftLightOnErrorContainer,
    background = OneCraftLightBackground,
    onBackground = OneCraftLightOnBackground,
    surface = OneCraftLightSurface,
    onSurface = OneCraftLightOnSurface,
    surfaceVariant = OneCraftLightSurfaceVariant,
    onSurfaceVariant = OneCraftLightOnSurfaceVariant,
    surfaceDim = OneCraftLightSurfaceDim,
    surfaceBright = OneCraftLightSurfaceBright,
    surfaceContainerLowest = OneCraftLightSurfaceContainerLowest,
    surfaceContainerLow = OneCraftLightSurfaceContainerLow,
    surfaceContainer = OneCraftLightSurfaceContainer,
    surfaceContainerHigh = OneCraftLightSurfaceContainerHigh,
    surfaceContainerHighest = OneCraftLightSurfaceContainerHighest,
    outline = OneCraftLightOutline,
    outlineVariant = OneCraftLightOutlineVariant,
    inverseSurface = OneCraftLightInverseSurface,
    inverseOnSurface = OneCraftLightInverseOnSurface,
    inversePrimary = OneCraftLightInversePrimary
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
    return if (isLightScheme()) OneCraftGlassBorderLight else OneCraftGlassBorderDark
}

fun ColorScheme.oneCraftDividerColor(): Color {
    return if (isLightScheme()) OneCraftDividerLight else OneCraftDividerDark
}

fun ColorScheme.oneCraftBackPillColor(): Color {
    return if (isLightScheme()) OneCraftBackPillLight else OneCraftBackPillDark
}

fun ColorScheme.oneCraftNavActiveColor(): Color {
    return if (isLightScheme()) OneCraftNavActiveLight else OneCraftNavActiveDark
}

fun ColorScheme.oneCraftSwitchOnColor(): Color {
    return if (isLightScheme()) OneCraftGreenLight else OneCraftGreenDark
}

fun ColorScheme.oneCraftSwitchOffColor(): Color {
    return if (isLightScheme()) OneCraftSwitchOffLight else OneCraftSwitchOffDark
}

@Composable
fun OneCraftTheme(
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
        darkTheme -> OneCraftDarkColorScheme
        else -> OneCraftLightColorScheme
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
        ProvideOneCraftGlassSystem(config = glassConfig) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = OneCraftTypography,
                shapes = OneCraftShapes,
                content = content
            )
        }
    }
}
