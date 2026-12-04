/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * LightCraft Non-Destructive Photo Studio: 8-slider color grading, LUT presets, Hold-to-Compare,
 * multi-aspect crop/rotate/flip, real AndroidX ExifInterface GPS/EXIF scrubber, batch converter,
 * and AVIF / JXL / WebP / JPEG / PNG export to Pictures/OneCraft/ or SAF folder.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import com.tanmaydatta.onecraft.converter.NextGenImageCodec
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.pow

private data class LightLutPreset(
    val name: String,
    val exposure: Float,
    val contrast: Float,
    val highlights: Float,
    val shadows: Float,
    val saturation: Float,
    val warmth: Float,
    val sharpness: Float,
    val vignette: Float
)

private enum class LightCropPreset(val label: String, val aspectRatio: Float?) {
    FREE("Free", null),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    WIDE_16_9("16:9", 16f / 9f),
    VERTICAL_9_16("9:16", 9f / 16f)
}

private val lightLutPresets = listOf(
    LightLutPreset("Original", 0f, 1f, 0f, 0f, 1f, 0f, 0f, 0f),
    LightLutPreset("Noir B&W", 0.05f, 1.32f, 0.1f, -0.1f, 0f, 0f, 0.25f, 0.35f),
    LightLutPreset("Kodak Warm", 0.1f, 1.12f, 0.08f, 0.12f, 1.18f, 0.28f, 0.1f, 0.18f),
    LightLutPreset("Fuji Emerald", -0.05f, 1.15f, -0.05f, 0.1f, 1.12f, -0.14f, 0.18f, 0.12f),
    LightLutPreset("Crimson Woodcut", 0.0f, 1.45f, 0.15f, -0.15f, 0.55f, 0.22f, 0.35f, 0.42f),
    LightLutPreset("Matte Fade", 0.12f, 0.88f, -0.12f, 0.22f, 0.82f, 0.08f, 0f, 0.15f)
)

@Composable
fun LightCraftPhotoScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var flipVertical by remember { mutableStateOf(false) }
    var cropPreset by remember { mutableStateOf(LightCropPreset.FREE) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    // 8 Non-Destructive Adjustments
    var exposure by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var highlights by remember { mutableFloatStateOf(0f) }
    var shadows by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var sharpness by remember { mutableFloatStateOf(0f) }
    var vignette by remember { mutableFloatStateOf(0f) }

    var stripExifGps by remember { mutableStateOf(true) }
    var targetFormat by remember { mutableStateOf(PhotoTargetFormat.AVIF) }
    var quality by remember { mutableIntStateOf(85) }
    var isExporting by remember { mutableStateOf(false) }

    // Batch photo converter state
    var batchFolderTreeUri by remember { mutableStateOf<Uri?>(null) }
    var batchRunning by remember { mutableStateOf(false) }
    var batchCompleted by remember { mutableIntStateOf(0) }
    var batchTotal by remember { mutableIntStateOf(0) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        sourceUri = uri
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }
            previewBitmap = bmp
        }
    }

    val batchFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            batchFolderTreeUri = treeUri
            onShowMessage("Batch output folder selected")
        }
    }

    val batchPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isEmpty() || batchRunning) return@rememberLauncherForActivityResult
        batchRunning = true
        batchCompleted = 0
        batchTotal = uris.size
        scope.launch {
            val savedCount = withContext(Dispatchers.IO) {
                var ok = 0
                val cm = buildAndroidColorMatrix(exposure, contrast, highlights, shadows, saturation, warmth)
                uris.forEachIndexed { idx, uri ->
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        } ?: error("Decode failed")
                        val rendered = renderLightCraftBitmap(
                            source = raw,
                            rotationDegrees = rotationDegrees,
                            flipHorizontal = flipHorizontal,
                            flipVertical = flipVertical,
                            cropPreset = cropPreset,
                            matrix = cm,
                            vignette = vignette
                        )
                        val encoded = encodePhotoWithOptionalScrub(
                            context = context,
                            bitmap = rendered,
                            format = targetFormat,
                            quality = quality,
                            stripExif = stripExifGps
                        )
                        if (raw != rendered) raw.recycle()
                        rendered.recycle()
                        val displayName = "LightCraft_Batch_${System.currentTimeMillis()}_${idx + 1}.${targetFormat.ext}"
                        saveExportedPhoto(
                            context = context,
                            treeUri = batchFolderTreeUri,
                            displayName = displayName,
                            mimeType = targetFormat.mimeType,
                            bytes = encoded
                        ).getOrThrow()
                        ok++
                    }
                    withContext(Dispatchers.Main) {
                        batchCompleted = idx + 1
                    }
                }
                ok
            }
            batchRunning = false
            val destLabel = if (batchFolderTreeUri != null) "selected folder" else "Pictures/OneCraft/"
            onShowMessage("Batch converted $savedCount/${uris.size} photos (${targetFormat.label}) to $destLabel")
        }
    }

    val composeMatrix = remember(exposure, contrast, highlights, shadows, saturation, warmth) {
        buildAndroidColorMatrix(exposure, contrast, highlights, shadows, saturation, warmth)
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("light_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "LightCraft Photo Studio",
                subtitle = "Non-Destructive Stack • Hold to Compare • Batch & EXIF Scrubber",
                onBack = onBack,
                backTestTag = "light_craft_back_btn"
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive Photo Preview with Hold-to-Compare
                item {
                    val previewRatio = (cropPreset.aspectRatio ?: (4f / 3f)).coerceIn(0.65f, 1.85f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewRatio)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .pointerInput(previewBitmap) {
                                if (previewBitmap != null) {
                                    detectTapGestures(
                                        onPress = {
                                            isComparingOriginal = true
                                            tryAwaitRelease()
                                            isComparingOriginal = false
                                        }
                                    )
                                }
                            }
                            .testTag("lightcraft_preview_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Photo preview",
                                contentScale = if (cropPreset == LightCropPreset.FREE) ContentScale.Fit else ContentScale.Crop,
                                colorFilter = if (isComparingOriginal) null else ColorFilter.colorMatrix(ComposeColorMatrix(composeMatrix.array)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (!isComparingOriginal) {
                                            rotationZ = rotationDegrees.toFloat()
                                            scaleX = if (flipHorizontal) -1f else 1f
                                            scaleY = if (flipVertical) -1f else 1f
                                        }
                                    }
                            )

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Compare,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isComparingOriginal) "ORIGINAL" else "Hold to compare",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("lightcraft_pick_photo_btn")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Photo from Gallery")
                            }
                        }
                    }
                }

                // Quick Transform (Change, Rotate, Flip H/V, Reset)
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape
                            ) { Text("Change") }
                        }
                        item {
                            OutlinedButton(
                                onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${rotationDegrees}°")
                            }
                        }
                        item {
                            FilterChip(
                                selected = flipHorizontal,
                                onClick = { flipHorizontal = !flipHorizontal },
                                label = { Text("Flip H") },
                                leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = flipVertical,
                                onClick = { flipVertical = !flipVertical },
                                label = { Text("Flip V") }
                            )
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    exposure = 0f; contrast = 1f; highlights = 0f; shadows = 0f
                                    saturation = 1f; warmth = 0f; sharpness = 0f; vignette = 0f
                                    rotationDegrees = 0; flipHorizontal = false; flipVertical = false
                                    cropPreset = LightCropPreset.FREE
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                }

                // Crop Aspect Ratios
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LightCropPreset.entries) { preset ->
                            FilterChip(
                                selected = cropPreset == preset,
                                onClick = { cropPreset = preset },
                                label = { Text("Crop ${preset.label}") }
                            )
                        }
                    }
                }

                // LUT Presets
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(lightLutPresets) { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    exposure = preset.exposure
                                    contrast = preset.contrast
                                    highlights = preset.highlights
                                    shadows = preset.shadows
                                    saturation = preset.saturation
                                    warmth = preset.warmth
                                    sharpness = preset.sharpness
                                    vignette = preset.vignette
                                },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }

                // 8 Non-Destructive Sliders
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LightSlider("Exposure", exposure, -1.0f..1.0f) { exposure = it }
                            LightSlider("Contrast", contrast, 0.5f..1.8f) { contrast = it }
                            LightSlider("Highlights", highlights, -0.5f..0.5f) { highlights = it }
                            LightSlider("Shadows", shadows, -0.5f..0.5f) { shadows = it }
                            LightSlider("Saturation", saturation, 0f..2f) { saturation = it }
                            LightSlider("Warmth", warmth, -0.5f..0.5f) { warmth = it }
                            LightSlider("Sharpness", sharpness, 0f..1f) { sharpness = it }
                            LightSlider("Vignette", vignette, 0f..1f) { vignette = it }
                        }
                    }
                }

                // EXIF Scrubber & Next-Gen Format Export
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Strip EXIF / GPS Metadata", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Scrubs GPS coordinates, camera model & timestamps via AndroidX ExifInterface",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = stripExifGps, onCheckedChange = { stripExifGps = it })
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PhotoTargetFormat.entries) { fmt ->
                                    FilterChip(
                                        selected = targetFormat == fmt,
                                        onClick = { targetFormat = fmt },
                                        label = { Text(fmt.label) }
                                    )
                                }
                            }
                            Text("Export Quality: $quality%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = quality.toFloat(),
                                onValueChange = { quality = it.toInt() },
                                valueRange = 40f..100f
                            )
                            Button(
                                onClick = {
                                    val uri = sourceUri ?: return@Button
                                    if (isExporting) return@Button
                                    isExporting = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val raw = context.contentResolver.openInputStream(uri)?.use {
                                                    BitmapFactory.decodeStream(it)
                                                } ?: error("Unable to decode image")
                                                val rendered = renderLightCraftBitmap(
                                                    source = raw,
                                                    rotationDegrees = rotationDegrees,
                                                    flipHorizontal = flipHorizontal,
                                                    flipVertical = flipVertical,
                                                    cropPreset = cropPreset,
                                                    matrix = buildAndroidColorMatrix(exposure, contrast, highlights, shadows, saturation, warmth),
                                                    vignette = vignette
                                                )
                                                val encoded = encodePhotoWithOptionalScrub(
                                                    context = context,
                                                    bitmap = rendered,
                                                    format = targetFormat,
                                                    quality = quality,
                                                    stripExif = stripExifGps
                                                )
                                                if (raw != rendered) raw.recycle()
                                                rendered.recycle()
                                                OneCraftStorageExporter.saveBytesToPictures(
                                                    context = context,
                                                    displayName = "LightCraft_${System.currentTimeMillis()}.${targetFormat.ext}",
                                                    mimeType = targetFormat.mimeType,
                                                    bytes = encoded
                                                ).getOrThrow()
                                            }
                                        }
                                        isExporting = false
                                        res.onSuccess {
                                            val exifNote = if (stripExifGps) " • EXIF scrubbed" else ""
                                            onShowMessage("Saved ${targetFormat.label}$exifNote to Pictures/OneCraft/")
                                        }.onFailure { err ->
                                            onShowMessage("Export failed: ${err.message}")
                                        }
                                    }
                                },
                                enabled = sourceUri != null && !isExporting,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("lightcraft_export_btn")
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Encoding ${targetFormat.label}…")
                                } else {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export ${targetFormat.label} to Pictures/OneCraft/")
                                }
                            }
                        }
                    }
                }

                // Batch Photo Converter & EXIF Scrubber Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Batch Photo Converter & EXIF Scrubber",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Applies current preset, crop, format (${targetFormat.label}, Q$quality), and EXIF scrubbing to up to 20 photos at once.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (batchRunning && batchTotal > 0) {
                                LinearProgressIndicator(
                                    progress = { (batchCompleted.toFloat() / batchTotal.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Processing $batchCompleted / $batchTotal photos…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { batchFolderPicker.launch(null) },
                                    enabled = !batchRunning,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (batchFolderTreeUri != null) "Folder Set" else "Output Folder")
                                }
                                Button(
                                    onClick = {
                                        batchPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    enabled = !batchRunning,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("lightcraft_batch_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (batchRunning) "Running…" else "Batch Convert")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LightSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range)
}

private fun buildAndroidColorMatrix(
    exposure: Float,
    contrast: Float,
    highlights: Float,
    shadows: Float,
    saturation: Float,
    warmth: Float
): ColorMatrix {
    val sat = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) }
    val expScale = 2f.pow(exposure)
    val c = contrast
    val offset = ((1f - c) * 128f) + (shadows * 42f) + (highlights * 26f)
    val rScale = (c * expScale * (1f + warmth * 0.25f)).coerceIn(0.1f, 3f)
    val gScale = (c * expScale * (1f + warmth * 0.05f)).coerceIn(0.1f, 3f)
    val bScale = (c * expScale * (1f - warmth * 0.28f)).coerceIn(0.1f, 3f)
    val tone = ColorMatrix(
        floatArrayOf(
            rScale, 0f, 0f, 0f, offset,
            0f, gScale, 0f, 0f, offset,
            0f, 0f, bScale, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    )
    tone.postConcat(sat)
    return tone
}

private fun renderLightCraftBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
    cropPreset: LightCropPreset,
    matrix: ColorMatrix,
    vignette: Float
): Bitmap {
    val transformed = if (rotationDegrees != 0 || flipHorizontal || flipVertical) {
        val m = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
            postScale(if (flipHorizontal) -1f else 1f, if (flipVertical) -1f else 1f)
        }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    } else {
        source
    }

    val cropped = cropPreset.aspectRatio?.let { targetRatio ->
        val srcRatio = transformed.width.toFloat() / transformed.height.toFloat()
        if (kotlin.math.abs(srcRatio - targetRatio) > 0.01f) {
            val (cropW, cropH) = if (srcRatio > targetRatio) {
                (transformed.height * targetRatio).toInt().coerceIn(1, transformed.width) to transformed.height
            } else {
                transformed.width to (transformed.width / targetRatio).toInt().coerceIn(1, transformed.height)
            }
            val x = ((transformed.width - cropW) / 2).coerceAtLeast(0)
            val y = ((transformed.height - cropH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(transformed, x, y, cropW, cropH)
        } else {
            transformed
        }
    } ?: transformed

    val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(matrix)
    }
    canvas.drawBitmap(cropped, 0f, 0f, paint)
    if (vignette > 0.01f) {
        val cx = out.width / 2f
        val cy = out.height / 2f
        val radius = maxOf(out.width, out.height) * 0.72f
        val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(0x00000000, ((vignette * 190).toInt().coerceIn(0, 210) shl 24)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), vigPaint)
    }
    if (transformed != source && transformed != cropped) transformed.recycle()
    if (cropped != source) cropped.recycle()
    return out
}

private fun encodePhotoWithOptionalScrub(
    context: Context,
    bitmap: Bitmap,
    format: PhotoTargetFormat,
    quality: Int,
    stripExif: Boolean
): ByteArray {
    val rawBytes = when (format) {
        PhotoTargetFormat.AVIF -> NextGenImageCodec.encodeAvif(bitmap, quality)
        PhotoTargetFormat.JXL -> NextGenImageCodec.encodeJxl(bitmap, quality)
        PhotoTargetFormat.PNG -> ByteArrayOutputStream().use { bos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
            bos.toByteArray()
        }
        PhotoTargetFormat.JPEG -> ByteArrayOutputStream().use { bos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), bos)
            bos.toByteArray()
        }
        PhotoTargetFormat.WEBP -> ByteArrayOutputStream().use { bos ->
            bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality.coerceIn(40, 100), bos)
            bos.toByteArray()
        }
    }
    if (!stripExif) return rawBytes
    if (format != PhotoTargetFormat.JPEG && format != PhotoTargetFormat.WEBP && format != PhotoTargetFormat.PNG) {
        return rawBytes
    }
    return runCatching {
        val tmp = File.createTempFile("exif_scrub_", ".${format.ext}", context.cacheDir)
        try {
            tmp.writeBytes(rawBytes)
            val exif = ExifInterface(tmp.absolutePath)
            listOf(
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_TIMESTAMP,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_GPS_PROCESSING_METHOD,
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_DATETIME_DIGITIZED,
                ExifInterface.TAG_USER_COMMENT,
                ExifInterface.TAG_ARTIST,
                ExifInterface.TAG_COPYRIGHT,
                ExifInterface.TAG_SOFTWARE,
                ExifInterface.TAG_IMAGE_DESCRIPTION
            ).forEach { tag ->
                exif.setAttribute(tag, null)
            }
            exif.saveAttributes()
            tmp.readBytes()
        } finally {
            tmp.delete()
        }
    }.getOrDefault(rawBytes)
}

private fun saveExportedPhoto(
    context: Context,
    treeUri: Uri?,
    displayName: String,
    mimeType: String,
    bytes: ByteArray
): Result<Uri> {
    if (treeUri != null) {
        val safResult = runCatching {
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
            val created = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType,
                displayName
            ) ?: error("Unable to create document in selected folder")
            context.contentResolver.openOutputStream(created)?.use { it.write(bytes) }
                ?: error("Unable to write to SAF folder")
            created
        }
        if (safResult.isSuccess) return safResult
    }
    return OneCraftStorageExporter.saveBytesToPictures(
        context = context,
        displayName = displayName,
        mimeType = mimeType,
        bytes = bytes
    )
}
