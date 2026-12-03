/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * LightCraft Non-Destructive Photo Studio: 8-slider color grading, LUT presets, crop/rotate,
 * EXIF/GPS metadata scrubber, and AVIF / JXL / WebP export to Pictures/OneCraft/.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.converter.NextGenImageCodec
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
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
    var squareCrop by remember { mutableStateOf(false) }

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
                subtitle = "Non-Destructive 8-Slider Stack • AVIF / JXL / WebP",
                onBack = onBack,
                backTestTag = "light_craft_back_btn"
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (squareCrop) 1f else 4f / 3f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Photo preview",
                                contentScale = if (squareCrop) ContentScale.Crop else ContentScale.Fit,
                                colorFilter = ColorFilter.colorMatrix(ComposeColorMatrix(composeMatrix.array)),
                                modifier = Modifier.fillMaxSize()
                            )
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

                // Quick Transform + LUT Presets
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = CircleShape
                        ) { Text("Change") }
                        OutlinedButton(
                            onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${rotationDegrees}°")
                        }
                        FilterChip(
                            selected = squareCrop,
                            onClick = { squareCrop = !squareCrop },
                            label = { Text("1:1 Crop") }
                        )
                        OutlinedButton(
                            onClick = {
                                exposure = 0f; contrast = 1f; highlights = 0f; shadows = 0f
                                saturation = 1f; warmth = 0f; sharpness = 0f; vignette = 0f
                                rotationDegrees = 0; squareCrop = false
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                        }
                    }
                }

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
                                        "Zero camera/location telemetry on export",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = stripExifGps, onCheckedChange = { stripExifGps = it })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(PhotoTargetFormat.AVIF, PhotoTargetFormat.JXL, PhotoTargetFormat.WEBP).forEach { fmt ->
                                    FilterChip(
                                        selected = targetFormat == fmt,
                                        onClick = { targetFormat = fmt },
                                        label = { Text(fmt.name) }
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
                                                    squareCrop = squareCrop,
                                                    matrix = buildAndroidColorMatrix(exposure, contrast, highlights, shadows, saturation, warmth),
                                                    vignette = vignette
                                                )
                                                val encoded = when (targetFormat) {
                                                    PhotoTargetFormat.AVIF -> NextGenImageCodec.encodeAvif(rendered, quality)
                                                    PhotoTargetFormat.JXL -> NextGenImageCodec.encodeJxl(rendered, quality)
                                                    else -> ByteArrayOutputStream().use { bos ->
                                                        rendered.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, bos)
                                                        bos.toByteArray()
                                                    }
                                                }
                                                if (raw != rendered) raw.recycle()
                                                rendered.recycle()
                                                val ext = when (targetFormat) {
                                                    PhotoTargetFormat.AVIF -> "avif"
                                                    PhotoTargetFormat.JXL -> "jxl"
                                                    else -> "webp"
                                                }
                                                val mime = when (targetFormat) {
                                                    PhotoTargetFormat.AVIF -> "image/avif"
                                                    PhotoTargetFormat.JXL -> "image/jxl"
                                                    else -> "image/webp"
                                                }
                                                OneCraftStorageExporter.saveBytesToPictures(
                                                    context = context,
                                                    displayName = "LightCraft_${System.currentTimeMillis()}.$ext",
                                                    mimeType = mime,
                                                    bytes = encoded
                                                ).getOrThrow()
                                            }
                                        }
                                        isExporting = false
                                        res.onSuccess {
                                            onShowMessage("Saved ${targetFormat.name} (EXIF scrubbed) to Pictures/OneCraft/")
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
                                    Text("Encoding ${targetFormat.name}…")
                                } else {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export ${targetFormat.name} to Pictures/OneCraft/")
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
    squareCrop: Boolean,
    matrix: ColorMatrix,
    vignette: Float
): Bitmap {
    val rotated = if (rotationDegrees != 0) {
        val m = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    } else source

    val cropped = if (squareCrop && rotated.width != rotated.height) {
        val side = minOf(rotated.width, rotated.height)
        val x = (rotated.width - side) / 2
        val y = (rotated.height - side) / 2
        Bitmap.createBitmap(rotated, x, y, side, side)
    } else rotated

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
    if (rotated != source && rotated != cropped) rotated.recycle()
    if (cropped != source) cropped.recycle()
    return out
}
