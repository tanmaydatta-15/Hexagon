/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Spring-physics motion specifications for Calm, Balanced, Bouncy, and Jelly presets.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.glass

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.tanmaydatta.onecraft.data.local.SpringMotionPref

/**
 * Central spring-physics motion factory for OneCraft's Liquid Glass chrome.
 * Automatically degrades cleanly to crisp critically damped or snap motion when Reduce Animation is enabled.
 */
object OneCraftGlassMotion {

    fun <T> springFor(
        preset: SpringMotionPref,
        reduceAnimation: Boolean = false,
        stiffnessMultiplier: Float = 1f,
        visibilityThreshold: T? = null
    ): FiniteAnimationSpec<T> {
        if (reduceAnimation) return snap()
        return spring(
            dampingRatio = preset.dampingRatio,
            stiffness = (preset.stiffness * stiffnessMultiplier).coerceIn(140f, 1600f),
            visibilityThreshold = visibilityThreshold
        )
    }

    @Composable
    fun floatSpring(stiffnessMultiplier: Float = 1f): FiniteAnimationSpec<Float> {
        val cfg = LocalGlassConfig.current
        return springFor(
            preset = cfg.springPreset,
            reduceAnimation = cfg.reduceAnimation,
            stiffnessMultiplier = stiffnessMultiplier,
            visibilityThreshold = 0.001f
        )
    }

    @Composable
    fun dpSpring(stiffnessMultiplier: Float = 1f): FiniteAnimationSpec<Dp> {
        val cfg = LocalGlassConfig.current
        return springFor(
            preset = cfg.springPreset,
            reduceAnimation = cfg.reduceAnimation,
            stiffnessMultiplier = stiffnessMultiplier
        )
    }

    @Composable
    fun offsetSpring(stiffnessMultiplier: Float = 1f): FiniteAnimationSpec<IntOffset> {
        val cfg = LocalGlassConfig.current
        return springFor(
            preset = cfg.springPreset,
            reduceAnimation = cfg.reduceAnimation,
            stiffnessMultiplier = stiffnessMultiplier
        )
    }

    fun rawFloatSpring(preset: SpringMotionPref, stiffnessMultiplier: Float = 1f): SpringSpec<Float> =
        spring(
            dampingRatio = preset.dampingRatio,
            stiffness = (preset.stiffness * stiffnessMultiplier).coerceIn(140f, 1600f),
            visibilityThreshold = 0.001f
        )
}
