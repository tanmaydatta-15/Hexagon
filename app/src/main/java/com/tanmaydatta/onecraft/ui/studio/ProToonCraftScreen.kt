/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * ProCraft Digital Painting Canvas (multi-layer stack, HSV color picker, undo/redo, PNG/AVIF/SAF export)
 * & ToonCraft 2D Frame-by-Frame Animation Studio (onion skinning, 6-30 FPS playback, MP4 export via bundled FFmpeg).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.converter.NextGenImageCodec
import com.tanmaydatta.onecraft.ui.components.OneCraftSegmentedPill
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private enum class PaintStudioMode(val label: String) {
    PROCRAFT("ProCraft Paint"),
    TOONCRAFT("ToonCraft 2D")
}

private data class BrushStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val alpha: Float,
    val layerId: Int
)

private data class CanvasLayer(
    val id: Int,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f
)

private val paintSwatches = listOf(
    Color(0xFF111111),
    Color(0xFFF6F3EB),
    Color(0xFFB80F24),
    Color(0xFFE11D48),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF2563EB),
    Color(0xFF7C3AED)
)

@Composable
fun ProToonCraftScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(PaintStudioMode.PROCRAFT) }
    var brushColor by remember { mutableStateOf(Color(0xFF111111)) }
    var showHsvPicker by remember { mutableStateOf(false) }
    var hue by remember { mutableFloatStateOf(352f) }
    var saturation by remember { mutableFloatStateOf(0.92f) }
    var valueLightness by remember { mutableFloatStateOf(0.72f) }
    var brushSize by remember { mutableFloatStateOf(10f) }
    var brushOpacity by remember { mutableFloatStateOf(1f) }
    var isEraser by remember { mutableStateOf(false) }
    var isExportingAnim by remember { mutableStateOf(false) }

    // ProCraft multi-layer state (index 0 = top layer)
    val layers = remember {
        mutableStateListOf(
            CanvasLayer(1, "Ink Linework"),
            CanvasLayer(2, "Color Fill")
        )
    }
    var activeLayerId by remember { mutableIntStateOf(1) }

    // ToonCraft frames: each frame holds its own stroke list
    val frames = remember { mutableStateListOf<MutableList<BrushStroke>>(mutableStateListOf()) }
    var activeFrameIdx by remember { mutableIntStateOf(0) }
    var onionSkinEnabled by remember { mutableStateOf(true) }
    var fps by remember { mutableIntStateOf(12) }
    var isPlayingAnim by remember { mutableStateOf(false) }

    val redoStack = remember { mutableStateListOf<BrushStroke>() }
    var inProgressPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1024, 1024)) }

    // SAF Save-As PNG launcher
    val savePngSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { destUri ->
        if (destUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val frameStrokes = frames.getOrElse(activeFrameIdx) { frames.first() }.toList()
                    val bmp = renderCanvasFrame(canvasSize, frameStrokes, layers.toList())
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: error("Unable to open output stream")
                    bmp.recycle()
                }
            }
            onShowMessage(if (res.isSuccess) "Saved PNG via Files" else "SAF save failed: ${res.exceptionOrNull()?.message}")
        }
    }

    // Live ToonCraft animation playback loop
    LaunchedEffect(isPlayingAnim, fps, frames.size) {
        while (isPlayingAnim && frames.size > 1) {
            delay((1000L / fps.coerceIn(6, 30)).coerceAtLeast(33L))
            activeFrameIdx = (activeFrameIdx + 1) % frames.size
        }
    }

    val currentFrameStrokes = frames.getOrElse(activeFrameIdx) { frames.first() }
    val activeLayerIdx = layers.indexOfFirst { it.id == activeLayerId }.coerceAtLeast(0)
    val activeLayer = layers.getOrNull(activeLayerIdx)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("pro_toon_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = if (mode == PaintStudioMode.PROCRAFT) "ProCraft Canvas" else "ToonCraft 2D",
                subtitle = if (mode == PaintStudioMode.PROCRAFT) "Multi-layer Painting • HSV • PNG / AVIF" else "Frame Studio • Onion Skinning • MP4 Export",
                onBack = onBack,
                backTestTag = "pro_toon_back_btn"
            )

            OneCraftSegmentedPill(
                options = PaintStudioMode.entries,
                selectedOption = mode,
                labelProvider = { it.label },
                onSelect = {
                    isPlayingAnim = false
                    mode = it
                },
                darkActivePill = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Drawing Canvas Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF6F3EB))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(activeFrameIdx, activeLayerId, brushColor, brushSize, brushOpacity, isEraser) {
                        detectDragGestures(
                            onDragStart = { start ->
                                inProgressPoints = listOf(start)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                inProgressPoints = inProgressPoints + change.position
                            },
                            onDragEnd = {
                                if (inProgressPoints.size >= 2) {
                                    val drawColor = if (isEraser) Color(0xFFF6F3EB) else brushColor
                                    currentFrameStrokes.add(
                                        BrushStroke(
                                            points = inProgressPoints,
                                            color = drawColor,
                                            widthPx = brushSize * 2.2f,
                                            alpha = if (isEraser) 1f else brushOpacity,
                                            layerId = activeLayerId
                                        )
                                    )
                                    redoStack.clear()
                                }
                                inProgressPoints = emptyList()
                            },
                            onDragCancel = { inProgressPoints = emptyList() }
                        )
                    }
                    .testTag("procraft_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (mode == PaintStudioMode.TOONCRAFT && onionSkinEnabled && !isPlayingAnim) {
                        frames.getOrNull(activeFrameIdx - 1)?.forEach { s ->
                            drawBrushStroke(s.copy(color = Color(0xFFB80F24), alpha = 0.22f))
                        }
                        frames.getOrNull(activeFrameIdx + 1)?.forEach { s ->
                            drawBrushStroke(s.copy(color = Color(0xFF0EA5E9), alpha = 0.18f))
                        }
                    }

                    if (mode == PaintStudioMode.PROCRAFT) {
                        layers.reversed().filter { it.visible }.forEach { layer ->
                            currentFrameStrokes.filter { it.layerId == layer.id }.forEach { s ->
                                drawBrushStroke(s.copy(alpha = s.alpha * layer.opacity))
                            }
                        }
                    } else {
                        currentFrameStrokes.forEach { s -> drawBrushStroke(s) }
                    }

                    if (inProgressPoints.size >= 2) {
                        drawBrushStroke(
                            BrushStroke(
                                points = inProgressPoints,
                                color = if (isEraser) Color(0xFFF6F3EB) else brushColor,
                                widthPx = brushSize * 2.2f,
                                alpha = if (isEraser) 1f else brushOpacity,
                                layerId = activeLayerId
                            )
                        )
                    }
                }
            }

            // Brush Palette, HSV Picker, Undo/Redo, Layers or Frame Timeline
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Swatches + HSV Toggle + Undo/Redo + Eraser
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                                            )
                                        )
                                        .border(
                                            width = if (showHsvPicker) 2.5.dp else 1.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            isEraser = false
                                            showHsvPicker = !showHsvPicker
                                        }
                                )
                            }
                            items(paintSwatches.size) { i ->
                                val c = paintSwatches[i]
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (!isEraser && brushColor == c) 2.5.dp else 1.dp,
                                            color = if (!isEraser && brushColor == c) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            isEraser = false
                                            brushColor = c
                                        }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(selected = isEraser, onClick = { isEraser = !isEraser }, label = { Text("Erase") })
                            IconButton(
                                onClick = {
                                    if (currentFrameStrokes.isNotEmpty()) {
                                        redoStack.add(currentFrameStrokes.removeAt(currentFrameStrokes.lastIndex))
                                    }
                                },
                                enabled = currentFrameStrokes.isNotEmpty()
                            ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo") }
                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        currentFrameStrokes.add(redoStack.removeAt(redoStack.lastIndex))
                                    }
                                },
                                enabled = redoStack.isNotEmpty()
                            ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo") }
                        }
                    }

                    // Expandable HSV Color Mixer
                    if (showHsvPicker) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(brushColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hue ${hue.toInt()}°", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = hue,
                                    onValueChange = {
                                        hue = it
                                        isEraser = false
                                        brushColor = Color.hsv(hue, saturation, valueLightness)
                                    },
                                    valueRange = 0f..359f
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sat ${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = saturation,
                                    onValueChange = {
                                        saturation = it
                                        isEraser = false
                                        brushColor = Color.hsv(hue, saturation, valueLightness)
                                    },
                                    valueRange = 0f..1f
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Val ${(valueLightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = valueLightness,
                                    onValueChange = {
                                        valueLightness = it
                                        isEraser = false
                                        brushColor = Color.hsv(hue, saturation, valueLightness)
                                    },
                                    valueRange = 0.05f..1f
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Size ${brushSize.toInt()}px", style = MaterialTheme.typography.labelSmall)
                            Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 2f..36f)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Brush Opacity ${(brushOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(value = brushOpacity, onValueChange = { brushOpacity = it }, valueRange = 0.1f..1f)
                        }
                    }

                    if (mode == PaintStudioMode.PROCRAFT) {
                        // Layer Stack Bar with Reorder, Delete & Visibility
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(layers) { idx, layer ->
                                FilterChip(
                                    selected = activeLayerId == layer.id,
                                    onClick = { activeLayerId = layer.id },
                                    label = { Text(layer.name) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = "Toggle layer",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    layers[idx] = layer.copy(visible = !layer.visible)
                                                }
                                        )
                                    }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val nextId = (layers.maxOfOrNull { it.id } ?: 0) + 1
                                        layers.add(0, CanvasLayer(nextId, "Layer $nextId"))
                                        activeLayerId = nextId
                                    },
                                    label = { Text("+ Layer") },
                                    leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                )
                            }
                        }

                        // Active Layer Opacity, Reorder Up/Down & Delete
                        if (activeLayer != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${activeLayer.name} ${(activeLayer.opacity * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Slider(
                                    value = activeLayer.opacity,
                                    onValueChange = { op ->
                                        if (activeLayerIdx in layers.indices) {
                                            layers[activeLayerIdx] = activeLayer.copy(opacity = op)
                                        }
                                    },
                                    valueRange = 0.1f..1f,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (activeLayerIdx > 0) {
                                            val item = layers.removeAt(activeLayerIdx)
                                            layers.add(activeLayerIdx - 1, item)
                                        }
                                    },
                                    enabled = activeLayerIdx > 0
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move layer up", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        if (activeLayerIdx < layers.lastIndex) {
                                            val item = layers.removeAt(activeLayerIdx)
                                            layers.add(activeLayerIdx + 1, item)
                                        }
                                    },
                                    enabled = activeLayerIdx < layers.lastIndex
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move layer down", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        if (layers.size > 1 && activeLayerIdx in layers.indices) {
                                            val removed = layers.removeAt(activeLayerIdx)
                                            currentFrameStrokes.removeAll { it.layerId == removed.id }
                                            activeLayerId = layers.first().id
                                        }
                                    },
                                    enabled = layers.size > 1
                                ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", modifier = Modifier.size(18.dp)) }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            val bmp = renderCanvasFrame(canvasSize, currentFrameStrokes.toList(), layers.toList())
                                            val bytes = ByteArrayOutputStream().use {
                                                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                                                it.toByteArray()
                                            }
                                            bmp.recycle()
                                            OneCraftStorageExporter.saveBytesToPictures(
                                                context,
                                                "ProCraft_${System.currentTimeMillis()}.png",
                                                "image/png",
                                                bytes
                                            )
                                        }
                                        onShowMessage(if (res.isSuccess) "Saved PNG to Pictures/OneCraft/" else "Export failed")
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG")
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val bmp = renderCanvasFrame(canvasSize, currentFrameStrokes.toList(), layers.toList())
                                                val bytes = NextGenImageCodec.encodeAvif(bmp, 90)
                                                bmp.recycle()
                                                OneCraftStorageExporter.saveBytesToPictures(
                                                    context,
                                                    "ProCraft_${System.currentTimeMillis()}.avif",
                                                    "image/avif",
                                                    bytes
                                                ).getOrThrow()
                                            }
                                        }
                                        onShowMessage(if (res.isSuccess) "Saved AVIF to Pictures/OneCraft/" else "AVIF export failed")
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) { Text("AVIF") }
                            OutlinedButton(
                                onClick = { savePngSafLauncher.launch("ProCraft_${System.currentTimeMillis()}.png") },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) { Text("Save As") }
                        }
                    } else {
                        // ToonCraft Frame Timeline + Onion Skin + FPS + MP4 Export via bundled FFmpeg
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(onClick = { isPlayingAnim = !isPlayingAnim }) {
                                Icon(if (isPlayingAnim) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play animation")
                            }
                            FilterChip(
                                selected = onionSkinEnabled,
                                onClick = { onionSkinEnabled = !onionSkinEnabled },
                                label = { Text("Onion") }
                            )
                            Text("${fps} fps", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = fps.toFloat(),
                                onValueChange = { fps = it.toInt() },
                                valueRange = 6f..30f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(frames) { idx, _ ->
                                FilterChip(
                                    selected = idx == activeFrameIdx,
                                    onClick = { activeFrameIdx = idx },
                                    label = { Text("F${idx + 1}") }
                                )
                            }
                            item {
                                IconButton(onClick = {
                                    frames.add(mutableStateListOf())
                                    activeFrameIdx = frames.lastIndex
                                }) { Icon(Icons.Rounded.Add, contentDescription = "Add frame") }
                            }
                            item {
                                IconButton(onClick = {
                                    val copy = mutableStateListOf<BrushStroke>().apply { addAll(currentFrameStrokes) }
                                    frames.add(activeFrameIdx + 1, copy)
                                    activeFrameIdx += 1
                                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate frame") }
                            }
                            item {
                                IconButton(
                                    onClick = {
                                        if (frames.size > 1) {
                                            frames.removeAt(activeFrameIdx)
                                            activeFrameIdx = activeFrameIdx.coerceAtMost(frames.lastIndex)
                                        }
                                    },
                                    enabled = frames.size > 1
                                ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete frame") }
                            }
                        }

                        Button(
                            onClick = {
                                if (isExportingAnim) return@Button
                                isExportingAnim = true
                                scope.launch {
                                    val frameSnapshots = frames.map { it.toList() }
                                    val res = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val tmpDir = File(context.cacheDir, "toon_${System.currentTimeMillis()}").apply { mkdirs() }
                                            try {
                                                frameSnapshots.forEachIndexed { idx, strokes ->
                                                    val bmp = renderCanvasFrame(canvasSize, strokes, null)
                                                    File(tmpDir, "frame_%04d.png".format(idx + 1)).outputStream().use {
                                                        bmp.compress(Bitmap.CompressFormat.PNG, 95, it)
                                                    }
                                                    bmp.recycle()
                                                }
                                                val outMp4 = File(tmpDir, "tooncraft_export.mp4")
                                                FfmpegKitEngine.attachContext(context)
                                                val args = listOf(
                                                    "-y",
                                                    "-framerate", fps.toString(),
                                                    "-i", "${tmpDir.absolutePath}/frame_%04d.png",
                                                    "-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2",
                                                    "-c:v", "libx264",
                                                    "-pix_fmt", "yuv420p",
                                                    "-movflags", "+faststart",
                                                    outMp4.absolutePath
                                                )
                                                val expectedMs = ((frameSnapshots.size * 1000L) / fps.coerceAtLeast(1)).coerceAtLeast(1000L)
                                                FfmpegKitEngine.executeRawArgs(
                                                    taskId = "toon_${System.currentTimeMillis()}",
                                                    args = args,
                                                    outputFile = outMp4,
                                                    expectedDurationMs = expectedMs
                                                ).getOrThrow()
                                                OneCraftStorageExporter.saveFileToMovies(
                                                    context,
                                                    outMp4,
                                                    "ToonCraft_${System.currentTimeMillis()}.mp4"
                                                ).getOrThrow()
                                            } finally {
                                                tmpDir.deleteRecursively()
                                            }
                                        }
                                    }
                                    isExportingAnim = false
                                    res.onSuccess {
                                        onShowMessage("Exported ${frameSnapshots.size}-frame MP4 to Movies/OneCraft/")
                                    }.onFailure { err ->
                                        onShowMessage("Animation export failed: ${err.message}")
                                    }
                                }
                            },
                            enabled = !isExportingAnim,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isExportingAnim) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Encoding MP4…")
                            } else {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export ${frames.size} Frames as MP4 (${fps} fps)")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBrushStroke(stroke: BrushStroke) {
    if (stroke.points.size < 2) return
    val path = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
        }
    }
    drawPath(
        path = path,
        color = stroke.color.copy(alpha = stroke.alpha.coerceIn(0f, 1f)),
        style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun renderCanvasFrame(
    size: IntSize,
    strokes: List<BrushStroke>,
    layers: List<CanvasLayer>?
): Bitmap {
    val w = size.width.coerceIn(512, 1920)
    val h = size.height.coerceIn(512, 1920)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(0xFFF6F3EB.toInt())

    val orderedStrokes = if (layers != null) {
        layers.reversed().filter { it.visible }.flatMap { layer ->
            strokes.filter { it.layerId == layer.id }.map { it to layer.opacity }
        }
    } else {
        strokes.map { it to 1f }
    }

    orderedStrokes.forEach { (stroke, layerOpacity) ->
        if (stroke.points.size < 2) return@forEach
        val p = AndroidPath().apply {
            moveTo(stroke.points.first().x, stroke.points.first().y)
            for (i in 1 until stroke.points.size) {
                lineTo(stroke.points[i].x, stroke.points[i].y)
            }
        }
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = stroke.widthPx
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
            color = stroke.color.toArgb()
            alpha = ((stroke.alpha * layerOpacity) * 255f).toInt().coerceIn(0, 255)
        }
        canvas.drawPath(p, paint)
    }
    return bmp
}
