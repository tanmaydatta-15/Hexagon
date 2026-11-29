package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val EchoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
    surfaceContainerLow = Color(0xFF140D0B),
    surfaceContainer = Color(0xFF1C1310),
    surfaceContainerHigh = Color(0xFF261B17),
    surfaceContainerHighest = Color(0xFF322420)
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

@Composable
fun EchoMusicTheme(
    darkTheme: Boolean = false,
    pureBlackAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (darkTheme && pureBlackAmoled) {
                base.copy(background = Color.Black, surface = Color.Black)
            } else {
                base
            }
        }
        darkTheme && pureBlackAmoled -> EchoAmoledColorScheme
        darkTheme -> EchoDarkColorScheme
        else -> EchoLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EchoTypography,
        shapes = EchoShapes,
        content = content
    )
}
