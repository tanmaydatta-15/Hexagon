/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Dynamic 13x9 dotted Tone Matrix, 7-band Manual EQ, Balance & System EQ UI inspired by
 * BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.playback.EqualizerPreset
import com.tanmaydatta.onecraft.playback.EqualizerSpec
import com.tanmaydatta.onecraft.playback.EqualizerState
import com.tanmaydatta.onecraft.ui.components.OneCraftSegmentedPill
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.components.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.components.OneCraftThickSlider
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class EqualizerViewMode(val label: String) {
    DYNAMIC("Dynamic"),
    MANUAL("Manual")
}

private enum class ToneScope(val label: String, val subtitle: String, val qScale: Float) {
    BROAD("Broad", "Gentle musical tilt across the full spectrum", 1.8f),
    FOCUSED("Focused", "Targeted presence curve with tighter Q", 3.0f)
}

private data class SevenBandSlot(
    val label: String,
    val tenBandIndices: List<Int>
)

private val SEVEN_BAND_SLOTS = listOf(
    SevenBandSlot("60", listOf(0, 1)),
    SevenBandSlot("150", listOf(2)),
    SevenBandSlot("400", listOf(3, 4)),
    SevenBandSlot("1k", listOf(5)),
    SevenBandSlot("2.5k", listOf(6, 7)),
    SevenBandSlot("6k", listOf(8)),
    SevenBandSlot("14k", listOf(9))
)

/**
 * Maps 2D Tone Matrix coordinates into a 10-band EQ curve (31 Hz .. 16 kHz).
 * x in [0..1]: Warm (-1) .. Bright (+1)
 * y in [0..1]: Vocal Focus (+1, top) .. Deep V-Shape (-1, bottom)
 */
private fun tonePadToTenBands(x: Float, y: Float, scope: ToneScope): List<Float> {
    val nx = ((x.coerceIn(0f, 1f)) - 0.5f) * 2f
    val ny = (0.5f - y.coerceIn(0f, 1f)) * 2f
    return List(EqualizerSpec.BAND_COUNT) { idx ->
        val pos = idx.toFloat() / (EqualizerSpec.BAND_COUNT - 1).toFloat()
        val tilt = (pos - 0.5f) * 2f
        val tiltDb = nx * tilt * 7.5f

        val midDist = (pos - 0.5f) * scope.qScale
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
    balance: Float = 0f,
    onToggleMaster: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onChangeBandDb: (bandIndex: Int, db: Float) -> Unit,
    onApplyTonePadBands: (List<Float>) -> Unit,
    onChangeBalance: (Float) -> Unit = {},
    onToggleBassBoost: (Boolean) -> Unit,
    onChangeBassBoostStrength: (Int) -> Unit,
    onToggleVirtualizer: (Boolean) -> Unit,
    onChangeVirtualizerStrength: (Int) -> Unit,
    onResetFlat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var viewMode by rememberSaveable { mutableStateOf(EqualizerViewMode.DYNAMIC) }
    var toneScope by rememberSaveable { mutableStateOf(ToneScope.BROAD) }
    var showPresetPicker by remember { mutableStateOf(false) }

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
                .verticalScroll(rememberScrollState())
        ) {
            // Exact BitChord Sub-Screen Header: Top-left 38dp `<` button + 32sp ExtraBold "Equalizer"
            OneCraftSubScreenHeader(
                title = "Equalizer",
                onBack = onBack,
                backTestTag = "equalizer_back_btn"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Master Equalizer Card + Caption (Pages 13–15)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMaster(!state.enabled) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Equalizer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OneCraftSwitch(
                                checked = state.enabled,
                                onCheckedChange = onToggleMaster,
                                modifier = Modifier.testTag("equalizer_master_switch")
                            )
                        }
                    }

                    Text(
                        text = "Shapes the sound inside OneCraft, before it reaches the system.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // Dynamic / Manual Segmented Pill Switcher (Pages 13–15)
                OneCraftSegmentedPill(
                    options = EqualizerViewMode.entries.map { it.label },
                    selectedIndex = if (viewMode == EqualizerViewMode.DYNAMIC) 0 else 1,
                    onSelect = { idx ->
                        viewMode = if (idx == 0) EqualizerViewMode.DYNAMIC else EqualizerViewMode.MANUAL
                    },
                    testTagPrefix = "eq_mode"
                )

                // Animated Dynamic Tone Matrix OR Manual 7-Band EQ
                AnimatedContent(
                    targetState = viewMode,
                    label = "eq_mode_transition"
                ) { mode ->
                    if (mode == EqualizerViewMode.DYNAMIC) {
                        OneCraftDynamicToneSection(
                            padX = padX,
                            padY = padY,
                            scope = toneScope,
                            enabled = state.enabled,
                            onPadChanged = { nx, ny ->
                                padX = nx
                                padY = ny
                                onApplyTonePadBands(tonePadToTenBands(nx, ny, toneScope))
                            },
                            onSelectScope = { newScope ->
                                toneScope = newScope
                                onApplyTonePadBands(tonePadToTenBands(padX, padY, newScope))
                            }
                        )
                    } else {
                        OneCraftManualBandsSection(
                            state = state,
                            onOpenPresetPicker = { showPresetPicker = true },
                            onChangeSevenBand = { slot, db ->
                                slot.tenBandIndices.forEach { tenIdx ->
                                    onChangeBandDb(tenIdx, db)
                                }
                            },
                            onResetAllBands = {
                                padX = 0.5f
                                padY = 0.5f
                                onResetFlat()
                            }
                        )
                    }
                }

                // BALANCE Card (L — 0.00 — R) (Pages 13–15)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EqSectionLabel("BALANCE")
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (state.enabled) 1f else 0.55f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "L",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.2f", balance).replace("+0.00", "0.00"),
                                    style = TabularMonoTextStyle.copy(fontSize = 14.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onChangeBalance(0f) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                                Text(
                                    text = "R",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OneCraftThickSlider(
                                value = balance.coerceIn(-1f, 1f),
                                onValueChange = { raw ->
                                    val snapped = if (abs(raw) < 0.05f) 0f else (raw * 20f).roundToInt() / 20f
                                    onChangeBalance(snapped)
                                },
                                valueRange = -1f..1f,
                                enabled = state.enabled,
                                modifier = Modifier.testTag("eq_balance_slider")
                            )
                        }
                    }
                }

                // System Equalizer Intent Row (Pages 13–15)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            runCatching {
                                val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }
                        .testTag("eq_system_equalizer_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System equalizer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Open Android audio effects panel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Audio Effects Group (Bass Boost + Surround Sound preserved cleanly)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EqSectionLabel("AUDIO EFFECTS")
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (state.enabled) 1f else 0.55f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            MonochromeEffectRow(
                                icon = Icons.Rounded.Speaker,
                                title = "Bass Boost",
                                subtitle = "Lifts sub-bass warmth cleanly",
                                checked = state.enabled && state.bassBoostEnabled,
                                masterEnabled = state.enabled,
                                strength = state.bassBoostStrength,
                                onToggle = onToggleBassBoost,
                                onStrengthChange = onChangeBassBoostStrength,
                                switchTestTag = "eq_bass_boost_switch",
                                sliderTestTag = "eq_bass_boost_slider"
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.oneCraftDividerColor(),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            MonochromeEffectRow(
                                icon = Icons.Rounded.SurroundSound,
                                title = "Surround Sound",
                                subtitle = "Expands stereo soundstage width",
                                checked = state.enabled && state.virtualizerEnabled,
                                masterEnabled = state.enabled,
                                strength = state.virtualizerStrength,
                                onToggle = onToggleVirtualizer,
                                onStrengthChange = onChangeVirtualizerStrength,
                                switchTestTag = "eq_virtualizer_switch",
                                sliderTestTag = "eq_virtualizer_slider"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (showPresetPicker) {
        AlertDialog(
            onDismissRequest = { showPresetPicker = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(
                    text = "Preset",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    EqualizerPreset.entries.forEachIndexed { idx, preset ->
                        val selected = state.preset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showPresetPicker = false
                                    onSelectPreset(preset)
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("eq_preset_${preset.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (idx < EqualizerPreset.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.oneCraftDividerColor()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresetPicker = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun EqSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
    )
}

@Composable
private fun OneCraftDynamicToneSection(
    padX: Float,
    padY: Float,
    scope: ToneScope,
    enabled: Boolean,
    onPadChanged: (Float, Float) -> Unit,
    onSelectScope: (ToneScope) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val view = LocalView.current
    val thumbFill = if (isLight) Color(0xFF000000) else Color(0xFFFFFFFF)
    val thumbInner = if (isLight) Color(0xFFFFFFFF) else Color(0xFF000000)
    val dotBase = MaterialTheme.colorScheme.onSurfaceVariant
    val dotActive = MaterialTheme.colorScheme.onSurface

    var lastCellCol by remember { mutableIntStateOf((padX * 12f).roundToInt().coerceIn(0, 12)) }
    var lastCellRow by remember { mutableIntStateOf((padY * 8f).roundToInt().coerceIn(0, 8)) }

    val xReadout = (((padX - 0.5f) * 12f).roundToInt()).coerceIn(-6, 6)
    val yReadout = (((0.5f - padY) * 12f).roundToInt()).coerceIn(-6, 6)
    val xText = if (xReadout > 0) "+$xReadout" else "$xReadout"
    val yText = if (yReadout > 0) "+$yReadout" else "$yReadout"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EqSectionLabel("TONE")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.55f)
                .testTag("equalizer_tone_pad_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 13 x 9 Dotted Matrix Canvas with crisp cell-boundary tactile haptics
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                        .aspectRatio(1.42f)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(enabled) {
                            if (!enabled) return@pointerInput
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val col = (nx * 12f).roundToInt().coerceIn(0, 12)
                                val row = (ny * 8f).roundToInt().coerceIn(0, 8)
                                lastCellCol = col
                                lastCellRow = row
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onPadChanged(nx, ny)
                            }
                        }
                        .pointerInput(enabled) {
                            if (!enabled) return@pointerInput
                            detectDragGestures { change, _ ->
                                change.consume()
                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val col = (nx * 12f).roundToInt().coerceIn(0, 12)
                                val row = (ny * 8f).roundToInt().coerceIn(0, 8)
                                if (col != lastCellCol || row != lastCellRow) {
                                    lastCellCol = col
                                    lastCellRow = row
                                    val tickType = if (col == 6 && row == 4) {
                                        HapticFeedbackConstants.CONTEXT_CLICK
                                    } else {
                                        HapticFeedbackConstants.CLOCK_TICK
                                    }
                                    view.performHapticFeedback(tickType)
                                }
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

                        // Exact 13 x 9 Dotted Matrix (BitChord Pages 13–14)
                        val cols = 13
                        val rows = 9
                        for (r in 0 until rows) {
                            val cy = padPx + (r.toFloat() / (rows - 1)) * usableH
                            for (c in 0 until cols) {
                                val cx = padPx + (c.toFloat() / (cols - 1)) * usableW
                                val dist = hypot(cx - thumbCenter.x, cy - thumbCenter.y)
                                val proximity = (1f - (dist / (size.minDimension * 0.30f))).coerceIn(0f, 1f)
                                val isCenterDot = r == 4 && c == 6
                                val dotColor = when {
                                    proximity > 0.08f && enabled -> dotActive.copy(alpha = 0.28f + proximity * 0.62f)
                                    isCenterDot -> dotActive.copy(alpha = 0.42f)
                                    else -> dotBase.copy(alpha = 0.28f)
                                }
                                drawCircle(
                                    color = dotColor,
                                    radius = (1.7f + proximity * 1.1f).dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                        }

                        // Crisp Monochrome Circle Thumb
                        drawCircle(
                            color = thumbFill.copy(alpha = 0.14f),
                            radius = 18.dp.toPx(),
                            center = thumbCenter
                        )
                        drawCircle(
                            color = thumbFill,
                            radius = 11.dp.toPx(),
                            center = thumbCenter
                        )
                        drawCircle(
                            color = thumbInner,
                            radius = 3.5.dp.toPx(),
                            center = thumbCenter
                        )
                    }
                }

                // Live Numeric Readouts Row (+X / +Y)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (xReadout < 0) "Warmth" else "Brightness",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = xText,
                            style = TabularMonoTextStyle.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (yReadout >= 0) "Presence" else "Bass Depth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = yText,
                            style = TabularMonoTextStyle.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.oneCraftDividerColor()
                )

                // Broad / Focused Checkmark Rows (Pages 13–14)
                ToneScope.entries.forEachIndexed { idx, item ->
                    val selected = scope == item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = enabled) { onSelectScope(item) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("eq_tone_scope_${item.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (idx < ToneScope.entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.oneCraftDividerColor(),
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = "Drag the dot horizontally for warmth or air, and vertically for vocal presence or bass punch.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun OneCraftManualBandsSection(
    state: EqualizerState,
    onOpenPresetPicker: () -> Unit,
    onChangeSevenBand: (SevenBandSlot, Float) -> Unit,
    onResetAllBands: () -> Unit
) {
    val normBands = remember(state.bandLevelsDb) { EqualizerSpec.normalizeBands(state.bandLevelsDb) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Preset Selector Card (Page 15)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (state.enabled) 1f else 0.55f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = state.enabled, onClick = onOpenPresetPicker)
                .testTag("eq_preset_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Preset",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = state.preset.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // BANDS Card with 7 Clean Vertical Sliders + Reset All Bands (Page 15)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EqSectionLabel("BANDS")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (state.enabled) 1f else 0.55f)
                    .testTag("equalizer_bands_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SEVEN_BAND_SLOTS.forEachIndexed { idx, slot ->
                            val avgDb = slot.tenBandIndices.map { normBands[it] }.average().toFloat()
                            OneCraftVerticalBandSlider(
                                freqLabel = slot.label,
                                dbValue = avgDb,
                                enabled = state.enabled,
                                onValueChange = { newDb -> onChangeSevenBand(slot, newDb) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("eq_band_$idx")
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.oneCraftDividerColor()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.enabled, onClick = onResetAllBands)
                            .padding(vertical = 15.dp)
                            .testTag("equalizer_reset_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset all bands",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneCraftVerticalBandSlider(
    freqLabel: String,
    dbValue: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val view = LocalView.current
    var lastSteppedDb by remember { mutableFloatStateOf(dbValue) }
    val animatedDb by animateFloatAsState(
        targetValue = dbValue,
        animationSpec = spring(stiffness = 440f, dampingRatio = 0.82f),
        label = "eq_band_$freqLabel"
    )
    val activeFill = if (isLight) Color(0xFF000000) else Color(0xFFFFFFFF)
    val trackColor = if (isLight) Color(0xFFE5E5EA) else Color(0xFF2C2C2E)
    val thumbFill = if (isLight) Color(0xFF000000) else Color(0xFFFFFFFF)
    val thumbCore = if (isLight) Color(0xFFFFFFFF) else Color(0xFF000000)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val dbLabel = when {
            animatedDb > 0.25f -> "+${animatedDb.roundToInt()}"
            animatedDb < -0.25f -> "${animatedDb.roundToInt()}"
            else -> "0"
        }
        Text(
            text = dbLabel,
            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Medium,
            color = if (abs(animatedDb) > 0.25f) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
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
                        val rawStepped = (db * 2f).roundToInt() / 2f
                        val snapped = if (abs(rawStepped) <= 0.5f) 0f else EqualizerSpec.clampDb(rawStepped)
                        lastSteppedDb = snapped
                        view.performHapticFeedback(
                            if (snapped == 0f) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
                        )
                        onValueChange(snapped)
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fraction = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val db = EqualizerSpec.MIN_DB + fraction * (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)
                        val rawStepped = (db * 2f).roundToInt() / 2f
                        val snapped = if (abs(rawStepped) <= 0.45f) 0f else EqualizerSpec.clampDb(rawStepped)
                        if (snapped != lastSteppedDb) {
                            val crossedZero = (lastSteppedDb < 0f && snapped >= 0f) || (lastSteppedDb > 0f && snapped <= 0f)
                            if (snapped == 0f || crossedZero) {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            }
                            lastSteppedDb = snapped
                        }
                        onValueChange(snapped)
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

                val trackWidth = 6.dp.toPx()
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
                        color = activeFill,
                        start = Offset(cx, fillTop),
                        end = Offset(cx, fillTop + fillHeight),
                        strokeWidth = trackWidth,
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    color = thumbFill,
                    radius = 7.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = thumbCore,
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MonochromeEffectRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    masterEnabled: Boolean,
    strength: Int,
    onToggle: (Boolean) -> Unit,
    onStrengthChange: (Int) -> Unit,
    switchTestTag: String,
    sliderTestTag: String
) {
    val percent = ((strength.coerceIn(0, 1000) / 1000f) * 100f).roundToInt()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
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
            OneCraftSwitch(
                checked = checked,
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
            OneCraftThickSlider(
                value = strength.coerceIn(0, 1000).toFloat(),
                onValueChange = { onStrengthChange(it.roundToInt()) },
                valueRange = 0f..1000f,
                enabled = checked,
                modifier = Modifier
                    .weight(1f)
                    .testTag(sliderTestTag)
            )
            Text(
                text = "$percent%",
                style = TabularMonoTextStyle.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(38.dp),
                textAlign = TextAlign.End
            )
        }
    }
}
