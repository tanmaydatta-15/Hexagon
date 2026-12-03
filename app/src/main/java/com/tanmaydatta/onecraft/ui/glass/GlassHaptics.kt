/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Tactile haptic feedback vocabulary synchronized with spring-physics press and dock gestures.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.glass

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

enum class GlassFeel {
    Tap,
    Tick,
    ToggleOn,
    ToggleOff,
    Rise,
    Fall,
    Detent,
    Confirm,
    Bloom
}

@Stable
class OneCraftHaptics internal constructor(
    private val view: View?,
    private val vibrator: Vibrator?,
    private val fallback: HapticFeedback?,
    private val enabledProvider: () -> Boolean
) {
    private var lastFiredMs: Long = 0L

    fun play(feel: GlassFeel) {
        if (!enabledProvider()) return
        val now = SystemClock.uptimeMillis()
        val minGapMs = when (feel) {
            GlassFeel.Tick, GlassFeel.Detent -> 18L
            else -> 28L
        }
        if (now - lastFiredMs < minGapMs) return
        lastFiredMs = now

        if (playCompositionIfSupported(feel)) return
        playViewFallback(feel)
    }

    suspend fun cascade(count: Int, feel: GlassFeel = GlassFeel.Tick, stepDelayMs: Long = 26L) {
        if (!enabledProvider() || count <= 0) return
        repeat(count.coerceAtMost(6)) { index ->
            if (index > 0) delay(stepDelayMs)
            lastFiredMs = 0L
            play(feel)
        }
    }

    private fun playCompositionIfSupported(feel: GlassFeel): Boolean {
        val vib = vibrator ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !vib.hasVibrator()) return false
        return runCatching {
            val comp = VibrationEffect.startComposition()
            when (feel) {
                GlassFeel.Tap -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f)
                GlassFeel.Tick -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f)
                GlassFeel.Detent -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.60f)
                GlassFeel.ToggleOn -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 22)
                }
                GlassFeel.ToggleOff -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.52f)
                }
                GlassFeel.Rise -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.72f)
                }
                GlassFeel.Fall -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.65f)
                }
                GlassFeel.Confirm -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f)
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.78f, 32)
                }
                GlassFeel.Bloom -> {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.68f)
                }
            }
            vib.vibrate(comp.compose())
            true
        }.getOrDefault(false)
    }

    private fun playViewFallback(feel: GlassFeel) {
        val v = view
        if (v != null) {
            val constant = when (feel) {
                GlassFeel.Tap, GlassFeel.ToggleOn, GlassFeel.Rise -> HapticFeedbackConstants.CONTEXT_CLICK
                GlassFeel.Tick, GlassFeel.Detent, GlassFeel.ToggleOff, GlassFeel.Fall -> HapticFeedbackConstants.CLOCK_TICK
                GlassFeel.Confirm, GlassFeel.Bloom -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                }
            }
            if (v.performHapticFeedback(constant)) return
        }
        fallback?.performHapticFeedback(
            when (feel) {
                GlassFeel.Confirm, GlassFeel.Bloom -> HapticFeedbackType.LongPress
                else -> HapticFeedbackType.TextHandleMove
            }
        )
    }

    companion object {
        val NoOp = OneCraftHaptics(null, null, null) { false }
    }
}

val LocalOneCraftHaptics = compositionLocalOf { OneCraftHaptics.NoOp }

@Composable
fun ProvideOneCraftGlassSystem(
    config: GlassConfig,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val composeHaptic = LocalHapticFeedback.current
    val vibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }
    val haptics = remember(view, vibrator, composeHaptic, config.hapticsEnabled) {
        OneCraftHaptics(
            view = view,
            vibrator = vibrator,
            fallback = composeHaptic,
            enabledProvider = { config.hapticsEnabled }
        )
    }

    CompositionLocalProvider(
        LocalGlassConfig provides config,
        LocalOneCraftHaptics provides haptics,
        content = content
    )
}
