/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Shared BitChord-matched controls: green pill switch, 38dp circular back button,
 * sub-screen 32sp headers, segmented pill bar, thick pill slider, and 3-arc vector wave emblem.
 * Adapted with GPL-3.0 inspiration from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.hexagon.ui.theme.LocalReduceAnimation
import com.tanmaydatta.hexagon.ui.theme.hexagonBackPillColor
import com.tanmaydatta.hexagon.ui.theme.hexagonSwitchOffColor
import com.tanmaydatta.hexagon.ui.theme.hexagonSwitchOnColor
import com.tanmaydatta.hexagon.ui.theme.isLightScheme

/**
 * Exact BitChord emerald-green toggle switch (#34C759 Light / #30D158 Dark, crisp white thumb).
 */
@Composable
fun HexagonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val reduceAnim = LocalReduceAnimation.current
    val trackOn = MaterialTheme.colorScheme.hexagonSwitchOnColor()
    val trackOff = MaterialTheme.colorScheme.hexagonSwitchOffColor()
    val trackColor by animateColorAsState(
        targetValue = if (checked) trackOn else trackOff,
        animationSpec = tween(durationMillis = if (reduceAnim) 0 else 180),
        label = "hexagon_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (reduceAnim) {
            tween(0)
        } else {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        },
        label = "hexagon_switch_thumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(if (enabled) trackColor else trackColor.copy(alpha = 0.45f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Exact 38.dp circular back button (#E5E5EA Light / #1C1C1E Dark) with crisp `<` chevron.
 */
@Composable
fun HexagonBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.hexagonBackPillColor(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * BitChord sub-screen header: top-left 38.dp circular `<` back button + large bold 32.sp ExtraBold header below.
 */
@Composable
fun HexagonSubScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backTestTag: String = "subscreen_back_btn",
    trailingTopContent: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HexagonBackButton(
                onClick = onBack,
                modifier = Modifier.testTag(backTestTag)
            )
            if (trailingTopContent != null) {
                trailingTopContent()
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ribbon Hexagon / H Wave brand emblem:
 * soft-cornered hexagonal silhouette containing thick rounded-cap curved H ribbon strokes
 * in monochrome black/white with luminous emerald (#30D158) flowing wave crossbar.
 */
@Composable
fun HexagonBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = MaterialTheme.colorScheme.onBackground
) {
    val accentGreen = MaterialTheme.colorScheme.hexagonSwitchOnColor()
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val dim = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val radius = dim * 0.44f
        val cornerRound = 0.21f
        val hexStroke = (dim * 0.082f).coerceAtLeast(1.9f)
        val ribbonStroke = (dim * 0.115f).coerceAtLeast(2.4f)

        val pts = Array(6) { i ->
            val rad = Math.toRadians((60.0 * i) - 90.0)
            Offset(
                cx + (radius * kotlin.math.cos(rad)).toFloat(),
                cy + (radius * kotlin.math.sin(rad)).toFloat()
            )
        }
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val prev = pts[(i + 5) % 6]
                val curr = pts[i]
                val next = pts[(i + 1) % 6]
                val beforeX = curr.x + (prev.x - curr.x) * cornerRound
                val beforeY = curr.y + (prev.y - curr.y) * cornerRound
                val afterX = curr.x + (next.x - curr.x) * cornerRound
                val afterY = curr.y + (next.y - curr.y) * cornerRound
                if (i == 0) moveTo(beforeX, beforeY) else lineTo(beforeX, beforeY)
                quadraticTo(curr.x, curr.y, afterX, afterY)
            }
            close()
        }
        drawPath(
            path = hexPath,
            color = tint,
            style = Stroke(
                width = hexStroke,
                cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )

        val legDx = radius * 0.36f
        val legDy = radius * 0.46f
        val curveOut = radius * 0.09f

        // Left curved rounded-cap ribbon stroke of H
        val leftLeg = Path().apply {
            moveTo(cx - legDx, cy - legDy)
            cubicTo(
                cx - legDx - curveOut, cy - legDy * 0.32f,
                cx - legDx - curveOut, cy + legDy * 0.32f,
                cx - legDx, cy + legDy
            )
        }
        drawPath(
            path = leftLeg,
            color = tint,
            style = Stroke(width = ribbonStroke, cap = StrokeCap.Round)
        )

        // Right curved rounded-cap ribbon stroke of H
        val rightLeg = Path().apply {
            moveTo(cx + legDx, cy - legDy)
            cubicTo(
                cx + legDx + curveOut, cy - legDy * 0.32f,
                cx + legDx + curveOut, cy + legDy * 0.32f,
                cx + legDx, cy + legDy
            )
        }
        drawPath(
            path = rightLeg,
            color = tint,
            style = Stroke(width = ribbonStroke, cap = StrokeCap.Round)
        )

        // Signature emerald (#30D158) flowing ribbon wave crossbar
        val waveCross = Path().apply {
            moveTo(cx - legDx * 1.02f, cy + radius * 0.11f)
            cubicTo(
                cx - legDx * 0.45f, cy - radius * 0.14f,
                cx + legDx * 0.12f, cy + radius * 0.06f,
                cx + legDx * 1.02f, cy - radius * 0.13f
            )
        }
        drawPath(
            path = waveCross,
            color = accentGreen,
            style = Stroke(width = ribbonStroke * 1.06f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Exact BitChord rounded pill segmented control (e.g., System / Light / Dark, Dynamic / Manual, 16-bit PCM / 32-bit float).
 */
@Composable
fun <T> HexagonSegmentedPill(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    darkActivePill: Boolean = false,
    testTagPrefix: String = "seg_pill"
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val containerColor = if (isLight) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)
    val activeBg = when {
        darkActivePill && isLight -> Color(0xFF000000)
        darkActivePill && !isLight -> Color(0xFFFFFFFF)
        isLight -> Color(0xFFFFFFFF)
        else -> Color(0xFF636366)
    }
    val activeText = when {
        darkActivePill && isLight -> Color(0xFFFFFFFF)
        darkActivePill && !isLight -> Color(0xFF000000)
        isLight -> Color(0xFF000000)
        else -> Color(0xFFFFFFFF)
    }
    val inactiveText = if (isLight) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)

    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, option ->
                val selected = option == selectedOption
                Surface(
                    shape = CircleShape,
                    color = if (selected) activeBg else Color.Transparent,
                    shadowElevation = if (selected && isLight && !darkActivePill) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onSelect(option) }
                        .testTag("${testTagPrefix}_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelProvider(option),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) activeText else inactiveText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HexagonSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    darkActivePill: Boolean = false,
    testTagPrefix: String = "seg_pill"
) {
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    HexagonSegmentedPill(
        options = options.indices.toList(),
        selectedOption = safeIndex,
        labelProvider = { idx -> options.getOrElse(idx) { "" } },
        onSelect = onSelect,
        modifier = modifier,
        darkActivePill = darkActivePill,
        testTagPrefix = testTagPrefix
    )
}

/**
 * Exact BitChord thick pill horizontal slider with vertical bar handle (Pages 16, 19, 22).
 */
@Composable
fun HexagonThickSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val clamped = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val trackBg = if (isLight) Color(0xFFE5E5EA) else Color(0xFF2C2C2E)
    val fillColor = (if (isLight) Color(0xFF000000) else Color(0xFFFFFFFF)).copy(alpha = if (enabled) 1f else 0.45f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barH = 11.dp.toPx()
            val barY = (size.height - barH) / 2f
            val corner = CornerRadius(barH / 2f, barH / 2f)
            val thumbX = (clamped * (size.width - 8.dp.toPx())).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())

            // Full track
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, barY),
                size = Size(size.width, barH),
                cornerRadius = corner
            )
            // Filled track
            if (thumbX > 6.dp.toPx()) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(0f, barY),
                    size = Size((thumbX - 4.dp.toPx()).coerceAtLeast(0f), barH),
                    cornerRadius = corner
                )
            }
            // Crisp vertical bar handle (matching Pages 16, 19, 22)
            val handleW = 3.5.dp.toPx()
            val handleH = 26.dp.toPx()
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(thumbX - handleW / 2f, (size.height - handleH) / 2f),
                size = Size(handleW, handleH),
                cornerRadius = CornerRadius(handleW / 2f, handleW / 2f)
            )
        }
    }
}
