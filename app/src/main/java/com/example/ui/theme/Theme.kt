/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * UI glass surface & dynamic theme architecture adapted with GPL-3.0 inspiration from BitChord (kushagrasinghx/BitChord).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.theme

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

/**
 * When true (Reduce Dynamic Blur / High Performance Mode), glass surfaces fall back cleanly
 * to high-opacity translucent fills and expensive RenderEffect blur passes are disabled.
 */
val LocalReduceDynamicBlur = compositionLocalOf { false }

private val EchoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val EchoDarkColorScheme = darkColorScheme(
    primary = EchoPrimary,
    onPrimary = EchoOnPrimary,
    primaryContainer = EchoPrimaryContainer,
    onPrimaryContainer = EchoOnPrimaryContainer,
    secondary = EchoSecondary,
    onSecondary = EchoOnSecondary,
    secondaryContainer = EchoSecondaryContainer,
    onSecondaryContainer = EchoOnSecondaryContainer,
    tertiary = EchoTertiary,
    onTertiary = EchoOnTertiary,
    tertiaryContainer = EchoTertiaryContainer,
    onTertiaryContainer = EchoOnTertiaryContainer,
    error = EchoError,
    onError = EchoOnError,
    errorContainer = EchoErrorContainer,
    onErrorContainer = EchoOnErrorContainer,
    background = EchoBackground,
    onBackground = EchoOnBackground,
    surface = EchoSurface,
    onSurface = EchoOnSurface,
    surfaceVariant = EchoSurfaceVariant,
    onSurfaceVariant = EchoOnSurfaceVariant,
    surfaceDim = EchoSurfaceDim,
    surfaceBright = EchoSurfaceBright,
    surfaceContainerLowest = EchoSurfaceContainerLowest,
    surfaceContainerLow = EchoSurfaceContainerLow,
    surfaceContainer = EchoSurfaceContainer,
    surfaceContainerHigh = EchoSurfaceContainerHigh,
    surfaceContainerHighest = EchoSurfaceContainerHighest,
    outline = EchoOutline,
    outlineVariant = EchoOutlineVariant,
    inverseSurface = EchoInverseSurface,
    inverseOnSurface = EchoInverseOnSurface,
    inversePrimary = EchoInversePrimary
)

private val EchoAmoledColorScheme = EchoDarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0C10),
    surfaceContainer = Color(0xFF131318),
    surfaceContainerHigh = Color(0xFF1B1B22),
    surfaceContainerHighest = Color(0xFF24242E)
)

private val EchoLightColorScheme = lightColorScheme(
    primary = EchoLightPrimary,
    onPrimary = EchoLightOnPrimary,
    primaryContainer = EchoLightPrimaryContainer,
    onPrimaryContainer = EchoLightOnPrimaryContainer,
    secondary = EchoLightSecondary,
    onSecondary = EchoLightOnSecondary,
    secondaryContainer = EchoLightSecondaryContainer,
    onSecondaryContainer = EchoLightOnSecondaryContainer,
    tertiary = EchoLightTertiary,
    onTertiary = EchoLightOnTertiary,
    tertiaryContainer = EchoLightTertiaryContainer,
    onTertiaryContainer = EchoLightOnTertiaryContainer,
    error = EchoLightError,
    onError = EchoLightOnError,
    errorContainer = EchoLightErrorContainer,
    onErrorContainer = EchoLightOnErrorContainer,
    background = EchoLightBackground,
    onBackground = EchoLightOnBackground,
    surface = EchoLightSurface,
    onSurface = EchoLightOnSurface,
    surfaceVariant = EchoLightSurfaceVariant,
    onSurfaceVariant = EchoLightOnSurfaceVariant,
    surfaceDim = EchoLightSurfaceDim,
    surfaceBright = EchoLightSurfaceBright,
    surfaceContainerLowest = EchoLightSurfaceContainerLowest,
    surfaceContainerLow = EchoLightSurfaceContainerLow,
    surfaceContainer = EchoLightSurfaceContainer,
    surfaceContainerHigh = EchoLightSurfaceContainerHigh,
    surfaceContainerHighest = EchoLightSurfaceContainerHighest,
    outline = EchoLightOutline,
    outlineVariant = EchoLightOutlineVariant,
    inverseSurface = EchoLightInverseSurface,
    inverseOnSurface = EchoLightInverseOnSurface,
    inversePrimary = EchoLightInversePrimary
)

/**
 * Liquid-glass translucent surface fill adapting to Light, Dark, Pure Black AMOLED,
 * and Reduce Dynamic Blur / High Performance Mode.
 */
fun ColorScheme.glassSurfaceColor(alpha: Float = 0.78f, reduceBlur: Boolean = false): Color {
    val isLight = background.luminance() > 0.5f
    val effectiveAlpha = if (reduceBlur) (alpha + 0.16f).coerceAtMost(0.98f) else alpha
    return if (isLight) {
        surfaceContainerLowest.copy(alpha = (effectiveAlpha + 0.14f).coerceAtMost(0.98f))
    } else {
        surfaceContainer.copy(alpha = effectiveAlpha)
    }
}

/**
 * Subtle 1.dp specular hairline border for floating glass components
 * (white 14% alpha in dark/AMOLED; black 8% alpha in light).
 */
fun ColorScheme.glassBorderColor(): Color {
    val isLight = background.luminance() > 0.5f
    return if (isLight) BitChordGlassBorderLight else BitChordGlassBorderDark
}

@Composable
fun EchoMusicTheme(
    darkTheme: Boolean = false,
    pureBlackAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    reduceDynamicBlur: Boolean = false,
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
                    surfaceContainerLowest = Color.Black
                )
            } else {
                base
            }
        }
        darkTheme && pureBlackAmoled -> EchoAmoledColorScheme
        darkTheme -> EchoDarkColorScheme
        else -> EchoLightColorScheme
    }

    CompositionLocalProvider(LocalReduceDynamicBlur provides reduceDynamicBlur) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EchoTypography,
            shapes = EchoShapes,
            content = content
        )
    }
}
