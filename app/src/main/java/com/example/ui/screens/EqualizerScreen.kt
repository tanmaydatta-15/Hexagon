/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Dynamic 2D Tone Pad & segmented Equalizer UI inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.playback.EqualizerPreset
import com.example.playback.EqualizerSpec
import com.example.playback.EqualizerState
import com.example.ui.components.BitChordGlassIconPill
import com.example.ui.theme.LocalReduceDynamicBlur
import com.example.ui.theme.TabularMonoTextStyle
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassSurfaceColor
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

private enum class EqualizerViewMode(val label: String) {
    DYNAMIC("Dynamic"),
    MANUAL("Manual")
}

/**
 * Maps 2D Tone Pad coordinates:
 * - x in [0f..1f]: 0 = Warm (low-end lift, gentle treble roll-off), 1 = Bright (air & sparkle lift)
 * - y in [0f..1f]: 0 = Vocal / Mid Focus (1kHz–4kHz presence), 1 = Scooped / V-Shape (bass + treble energy)
 * smoothly into a 10-band graphic EQ curve (31 Hz .. 16 kHz, ±9 dB musical range).
 */
private fun tonePadToTenBands(x: Float, y: Float): List<Float> {
    val nx = ((x.coerceIn(0f, 1f)) - 0.5f) * 2f // -1 (Warm) .. +1 (Bright)
    val ny = ((0.5f - y.coerceIn(0f, 1f))) * 2f // +1 (Top = Vocal/Mid Focus) .. -1 (Bottom = V-Shape/Deep)
    return List(EqualizerSpec.BAND_COUNT) { idx ->
        val pos = idx.toFloat() / (EqualizerSpec.BAND_COUNT - 1).toFloat() // 0..1 across spectrum
        val tilt = (pos - 0.5f) * 2f // -1 at 31Hz .. +1 at 16kHz
        val tiltDb = nx * tilt * 7.5f

        val midDist = (pos - 0.5f) * 2.2f
        val midBell = exp(-(midDist * midDist)).toFloat()
        val contourDb = ny * ((midBell * 2f) - 1f) * 6.5f

        val raw = (tiltDb + contourDb).coerceIn(EqualizerSpec.MIN_DB, EqualizerSpec.MAX_DB)
        (raw * 2f).roundToInt() / 2f
    }
}

private fun estimateTonePadCoords(bands: List<Float>): Pair<Float, Float> {
    val norm = EqualizerSpec.normalizeBands(bands)
    val lowAvg = (norm[0] + norm[1] + norm[2]) / 3f
    val midAvg = (norm[4] + norm[5] + norm[6]) / 3f
    val highAvg = (norm[7] + norm[8] + norm[9]) / 3f
    val tilt = ((highAvg - lowAvg) / 15f).coerceIn(-1f, 1f)
    val midContour = ((midAvg - (lowAvg + highAvg) * 0.5f) / 13f).coerceIn(-1f, 1f)
    val x = (tilt * 0.5f + 0.5f).coerceIn(0f, 1f)
    val y = (0.5f - midContour * 0.5f).coerceIn(0f, 1f)
    return x to y
}

@Composable
fun EqualizerScreen(
    state: EqualizerState,
    onToggleMaster: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onChangeBandDb: (bandIndex: Int, db: Float) -> Unit,
    onApplyTonePadBands: (List<Float>) -> Unit,
    onToggleBassBoost: (Boolean) -> Unit,
    onChangeBassBoostStrength: (Int) -> Unit,
    onToggleVirtualizer: (Boolean) -> Unit,
    onChangeVirtualizerStrength: (Int) -> Unit,
    onResetFlat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var viewMode by rememberSaveable { mutableStateOf(EqualizerViewMode.DYNAMIC) }
    val reduceBlur = LocalReduceDynamicBlur.current

    val initialCoords = remember(state.preset) { estimateTonePadCoords(state.bandLevelsDb) }
    var padX by rememberSaveable { mutableFloatStateOf(initialCoords.first) }
    var padY by rememberSaveable { mutableFloatStateOf(initialCoords.second) }

    LaunchedEffect(state.preset) {
        if (state.preset != EqualizerPreset.CUSTOM) {
            val (ex, ey) = estimateTonePadCoords(state.bandLevelsDb)
            padX = ex
            padY = ey
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top App Bar with Circular Back button and Master On/Off Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitChordGlassIconPill(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("equalizer_back_btn")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (state.enabled) "10-Band DSP • ${state.preset.label}" else "Bypassed (Off)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        padX = 0.5f
                        padY = 0.5f
                        onResetFlat()
                    },
                    modifier = Modifier.testTag("equalizer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Flat")
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onToggleMaster,
                    modifier = Modifier.testTag("equalizer_master_switch")
                )
            }

            // Dynamic / Manual Segmented Pill Switcher
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.glassSurfaceColor(0.80f, reduceBlur),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqualizerViewMode.entries.forEach { mode ->
                        val selected = viewMode == mode
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { viewMode = mode }
                                .testTag("eq_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (mode == EqualizerViewMode.DYNAMIC) {
                                        Icons.Rounded.TouchApp
                                    } else {
                                        Icons.Rounded.GraphicEq
                                    },
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedContent(
                    targetState = viewMode,
                    label = "eq_mode_transition"
                ) { mode ->
                    if (mode == EqualizerViewMode.DYNAMIC) {
                        TwoDTonePadCard(
                            padX = padX,
                            padY = padY,
                            enabled = state.enabled,
                            onPadChanged = { nx, ny ->
                                padX = nx
                                padY = ny
                                onApplyTonePadBands(tonePadToTenBands(nx, ny))
                            }
                        )
                    } else {
                        TenBandGraphicEqCard(
                            state = state,
                            onChangeBandDb = onChangeBandDb
                        )
                    }
                }

                // Horizontally Scrollable Preset Filter Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqualizerPreset.entries.forEach { preset ->
                            val selected = state.preset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                label = {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                }

                // Bass Boost Effect Card
                AudioEffectSliderCard(
                    icon = Icons.Rounded.Speaker,
                    title = "Bass Boost",
                    subtitle = "Lifts the bottom two octaves without touching the rest of the curve",
                    enabled = state.enabled && state.bassBoostEnabled,
                    masterEnabled = state.enabled,
                    strength = state.bassBoostStrength,
                    onToggle = onToggleBassBoost,
                    onStrengthChange = onChangeBassBoostStrength,
                    switchTestTag = "eq_bass_boost_switch",
                    sliderTestTag = "eq_bass_boost_slider"
                )

                // Surround Sound (Virtualizer) Effect Card
                AudioEffectSliderCard(
                    icon = Icons.Rounded.SurroundSound,
                    title = "Surround Sound",
                    subtitle = "Widens the stereo image to simulate spatial depth",
                    enabled = state.enabled && state.virtualizerEnabled,
                    masterEnabled = state.enabled,
                    strength = state.virtualizerStrength,
                    onToggle = onToggleVirtualizer,
                    onStrengthChange = onChangeVirtualizerStrength,
                    switchTestTag = "eq_virtualizer_switch",
                    sliderTestTag = "eq_virtualizer_slider"
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun TwoDTonePadCard(
    padX: Float,
    padY: Float,
    enabled: Boolean,
    onPadChanged: (Float, Float) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh

    val warmthLabel = when {
        padX < 0.35f -> "Warm"
        padX > 0.65f -> "Bright"
        else -> "Balanced"
    }
    val focusLabel = when {
        padY < 0.35f -> "Vocal Focus"
        padY > 0.65f -> "Deep V-Curve"
        else -> "Neutral Mids"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.58f)
            .testTag("equalizer_tone_pad_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "2D Tone Pad",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$warmthLabel • $focusLabel",
                    style = TabularMonoTextStyle,
                    color = primaryColor
                )
            }

            Text(
                text = "Vocal / Mid Focus",
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onPadChanged(nx, ny)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onPadChanged(nx, ny)
                        }
                    }
                    .testTag("eq_tone_pad_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padPx = 14.dp.toPx()
                    val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padPx * 2f).coerceAtLeast(1f)
                    val thumbCenter = Offset(
                        x = padPx + padX.coerceIn(0f, 1f) * usableW,
                        y = padPx + padY.coerceIn(0f, 1f) * usableH
                    )

                    // Subtle base surface
                    drawRoundRect(
                        color = surfaceHigh.copy(alpha = 0.65f),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    )

                    // Ambient radial glow under thumb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (enabled) 0.34f else 0.14f),
                                Color.Transparent
                            ),
                            center = thumbCenter,
                            radius = size.minDimension * 0.45f
                        ),
                        radius = size.minDimension * 0.45f,
                        center = thumbCenter
                    )

                    // Center crosshair axes
                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.22f),
                        start = Offset(size.width / 2f, padPx),
                        end = Offset(size.width / 2f, size.height - padPx),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.22f),
                        start = Offset(padPx, size.height / 2f),
                        end = Offset(size.width - padPx, size.height / 2f),
                        strokeWidth = 1.dp.toPx()
                    )

                    // 11 x 9 Dotted Matrix Grid
                    val cols = 11
                    val rows = 9
                    for (r in 0 until rows) {
                        val cy = padPx + (r.toFloat() / (rows - 1)) * usableH
                        for (c in 0 until cols) {
                            val cx = padPx + (c.toFloat() / (cols - 1)) * usableW
                            val dist = kotlin.math.hypot(cx - thumbCenter.x, cy - thumbCenter.y)
                            val proximity = (1f - (dist / (size.minDimension * 0.35f))).coerceIn(0f, 1f)
                            val dotColor = if (proximity > 0.1f && enabled) {
                                primaryColor.copy(alpha = 0.28f + proximity * 0.68f)
                            } else {
                                onSurfaceVariant.copy(alpha = 0.24f)
                            }
                            drawCircle(
                                color = dotColor,
                                radius = (1.6f + proximity * 1.4f).dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    // Draggable Tactile Thumb
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.25f),
                        radius = 18.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 11.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = thumbCenter
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Warm", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                Text("Scooped / V-Shape", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                Text("Bright", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TenBandGraphicEqCard(
    state: EqualizerState,
    onChangeBandDb: (Int, Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.glassBorderColor()
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (state.enabled) 1f else 0.52f)
            .testTag("equalizer_bands_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "10-Band Graphic EQ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "±12 dB",
                    style = TabularMonoTextStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left dB scale guide
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(top = 14.dp, bottom = 44.dp, end = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text("+12", style = TabularMonoTextStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("0", style = TabularMonoTextStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("-12", style = TabularMonoTextStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 10 vertical frequency bands
                val bands = EqualizerSpec.normalizeBands(state.bandLevelsDb)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EqualizerSpec.BAND_LABELS.forEachIndexed { index, freqLabel ->
                        val bandDb = bands[index]
                        VerticalEqBandColumn(
                            freqLabel = freqLabel,
                            dbValue = bandDb,
                            enabled = state.enabled,
                            onValueChange = { newDb ->
                                onChangeBandDb(index, newDb)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("eq_band_$index")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEqBandColumn(
    freqLabel: String,
    dbValue: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedDb by animateFloatAsState(
        targetValue = dbValue,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.8f),
        label = "eq_band_$freqLabel"
    )
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    val thumbColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = freqLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val fraction = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val db = EqualizerSpec.MIN_DB + fraction * (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)
                        val stepped = (db * 2f).roundToInt() / 2f
                        onValueChange(EqualizerSpec.clampDb(stepped))
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fraction = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val db = EqualizerSpec.MIN_DB + fraction * (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)
                        val stepped = (db * 2f).roundToInt() / 2f
                        onValueChange(EqualizerSpec.clampDb(stepped))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val padY = 10.dp.toPx()
                val usableHeight = (size.height - padY * 2f).coerceAtLeast(1f)
                val topY = padY
                val bottomY = size.height - padY
                val zeroY = topY + usableHeight / 2f

                val normalized = ((animatedDb - EqualizerSpec.MIN_DB) /
                    (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)).coerceIn(0f, 1f)
                val thumbY = bottomY - normalized * usableHeight

                drawLine(
                    color = zeroLineColor.copy(alpha = 0.6f),
                    start = Offset(cx - 7.dp.toPx(), zeroY),
                    end = Offset(cx + 7.dp.toPx(), zeroY),
                    strokeWidth = 1.dp.toPx()
                )

                val trackWidth = 4.dp.toPx()
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(cx - trackWidth / 2f, topY),
                    size = Size(trackWidth, usableHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                )

                val fillTop = minOf(zeroY, thumbY)
                val fillHeight = abs(thumbY - zeroY)
                if (fillHeight > 0.5f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(cx, fillTop),
                        end = Offset(cx, fillTop + fillHeight),
                        strokeWidth = trackWidth,
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    color = thumbColor,
                    radius = 7.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val formattedDb = when {
            animatedDb > 0.05f -> "+${animatedDb.roundToInt()}"
            animatedDb < -0.05f -> "${animatedDb.roundToInt()}"
            else -> "0"
        }
        Text(
            text = "${formattedDb}dB",
            style = TabularMonoTextStyle.copy(fontSize = 9.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (enabled && abs(animatedDb) > 0.1f) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AudioEffectSliderCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    masterEnabled: Boolean,
    strength: Int,
    onToggle: (Boolean) -> Unit,
    onStrengthChange: (Int) -> Unit,
    switchTestTag: String,
    sliderTestTag: String
) {
    val percent = ((strength.coerceIn(0, 1000) / 1000f) * 100f).roundToInt()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.glassBorderColor()
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (masterEnabled) 1f else 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (enabled) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = enabled,
                    enabled = masterEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag(switchTestTag)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Slider(
                    value = strength.coerceIn(0, 1000).toFloat(),
                    onValueChange = { onStrengthChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(sliderTestTag)
                )
                Text(
                    text = "$percent%",
                    style = TabularMonoTextStyle.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}
