/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Squishy spring-physics press modifier synchronized with GlassMotion and GlassHaptics.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Adds tactile squishy spring-scale feedback on press/release synchronized with the active
 * [com.tanmaydatta.onecraft.data.local.SpringMotionPref] and [LocalOneCraftHaptics].
 */
fun Modifier.glassPressScale(
    pressedScale: Float = 0.95f,
    enabled: Boolean = true,
    feelOnPress: GlassFeel? = GlassFeel.Tick
): Modifier = composed {
    if (!enabled) return@composed this
    val config = LocalGlassConfig.current
    val haptics = LocalOneCraftHaptics.current
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = OneCraftGlassMotion.floatSpring(stiffnessMultiplier = 1.15f),
        label = "glass_press_scale"
    )

    this
        .pointerInput(enabled, config.hapticsEnabled) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (feelOnPress != null) {
                        haptics.play(feelOnPress)
                    }
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
