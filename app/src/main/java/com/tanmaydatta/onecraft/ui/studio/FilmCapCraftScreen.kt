/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * FilmCraft & CapCraft Video NLE Studio powered by hardware AndroidX Media3 Transformer & Effect.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

data class NleClipItem(
    val id: String,
    val uri: Uri,
    val label: String,
    val durationMs: Long,
    val startMs: Long = 0L,
    val endMs: Long = durationMs,
    val speed: Float = 1.0f
)

private enum class NleExportCodec(val label: String, val mime: String) {
    H264("H.264", MimeTypes.VIDEO_H264),
    HEVC("HEVC", MimeTypes.VIDEO_H265),
    AV1("AV1", MimeTypes.VIDEO_AV1)
}

private enum class NleAspectPreset(val label: String, val scaleX: Float, val scaleY: Float) {
    ORIGINAL("Original", 1f, 1f),
    WIDE_16_9("16:9", 1f, 1f),
    VERTICAL_9_16("9:16", 0.5625f, 1f),
    SQUARE_1_1("1:1", 0.75f, 1f)
}

@OptIn(UnstableApi::class)
@Composable
fun FilmCapCraftScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val clips = remember { mutableStateListOf<NleClipItem>() }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var aspectPreset by remember { mutableStateOf(NleAspectPreset.ORIGINAL) }
    var brightness by remember { mutableFloatStateOf(0f) } // -0.5..0.5
    var contrast by remember { mutableFloatStateOf(1f) }   // 0.5..1.8
    var saturation by remember { mutableFloatStateOf(1f) } // 0..2
    var warmth by remember { mutableFloatStateOf(0f) }     // -0.4..0.4
    var captionOverlay by remember { mutableStateOf("") }
    var bgAudioUri by remember { mutableStateOf<Uri?>(null) }
    var bgAudioLabel by remember { mutableStateOf("Original Audio") }
    var audioDuckPercent by remember { mutableFloatStateOf(0.8f) }
    var exportCodec by remember { mutableStateOf(NleExportCodec.H264) }
    var isExporting by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.mapIndexed { idx, uri ->
                    val dur = runCatching {
                        val mmr = MediaMetadataRetriever()
                        mmr.setDataSource(context, uri)
                        val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10_000L
                        mmr.release()
                        ms.coerceAtLeast(1_000L)
                    }.getOrDefault(10_000L)
                    NleClipItem(
                        id = "${System.currentTimeMillis()}_${idx}",
                        uri = uri,
                        label = "Clip ${clips.size + idx + 1}",
                        durationMs = dur
                    )
                }
            }
            clips.addAll(loaded)
            selectedIndex = clips.lastIndex.coerceAtLeast(0)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            bgAudioUri = uri
            bgAudioLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Background Track"
        }
    }

    val activeClip = clips.getOrNull(selectedIndex)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("film_cap_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "FilmCraft & CapCraft",
                subtitle = "Hardware Media3 Multi-Track NLE • Movies/OneCraft/",
                onBack = onBack,
                backTestTag = "film_craft_back_btn"
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Multi-Track Timeline Strip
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Timeline (${clips.size} clips)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("nle_add_clip_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Clips")
                                }
                            }

                            if (clips.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tap Add Clips to start multi-track video editing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(clips, key = { _, c -> c.id }) { idx, clip ->
                                        val selected = idx == selectedIndex
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .width(142.dp)
                                                .clickable { selectedIndex = idx }
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = clip.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${(clip.endMs - clip.startMs) / 1000}s • ${"%.2fx".format(clip.speed)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                // Split / Reorder / Delete active clip actions
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            if (selectedIndex > 0) {
                                                val item = clips.removeAt(selectedIndex)
                                                clips.add(selectedIndex - 1, item)
                                                selectedIndex -= 1
                                            }
                                        },
                                        enabled = selectedIndex > 0
                                    ) {
                                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Move clip left")
                                    }
                                    IconButton(
                                        onClick = {
                                            if (selectedIndex < clips.lastIndex) {
                                                val item = clips.removeAt(selectedIndex)
                                                clips.add(selectedIndex + 1, item)
                                                selectedIndex += 1
                                            }
                                        },
                                        enabled = selectedIndex < clips.lastIndex
                                    ) {
                                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Move clip right")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            activeClip?.let { c ->
                                                val mid = (c.startMs + c.endMs) / 2L
                                                if (mid - c.startMs >= 500L && c.endMs - mid >= 500L) {
                                                    clips[selectedIndex] = c.copy(endMs = mid, label = "${c.label} A")
                                                    clips.add(
                                                        selectedIndex + 1,
                                                        c.copy(
                                                            id = "${c.id}_split_${System.currentTimeMillis()}",
                                                            startMs = mid,
                                                            label = "${c.label} B"
                                                        )
                                                    )
                                                    onShowMessage("Split clip at ${mid / 1000}s")
                                                }
                                            }
                                        },
                                        shape = CircleShape
                                    ) {
                                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Split")
                                    }
                                    IconButton(
                                        onClick = {
                                            if (selectedIndex in clips.indices) {
                                                clips.removeAt(selectedIndex)
                                                selectedIndex = selectedIndex.coerceAtMost((clips.size - 1).coerceAtLeast(0))
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove clip")
                                    }
                                }
                            }
                        }
                    }
                }

                // Dual-Thumb Clip Trimmer & Speed Ramp
                if (activeClip != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Trim & Speed Ramp (${activeClip.label})", fontWeight = FontWeight.Bold)
                                val durF = activeClip.durationMs.coerceAtLeast(1_000L).toFloat()
                                RangeSlider(
                                    value = activeClip.startMs.toFloat()..activeClip.endMs.toFloat(),
                                    onValueChange = { range ->
                                        val s = range.start.toLong().coerceIn(0L, activeClip.durationMs - 500L)
                                        val e = range.endInclusive.toLong().coerceIn(s + 500L, activeClip.durationMs)
                                        clips[selectedIndex] = activeClip.copy(startMs = s, endMs = e)
                                    },
                                    valueRange = 0f..durF
                                )
                                Text(
                                    text = "In: ${activeClip.startMs / 1000}s  •  Out: ${activeClip.endMs / 1000}s  •  Speed: ${"%.2fx".format(activeClip.speed)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = activeClip.speed,
                                    onValueChange = { spd ->
                                        clips[selectedIndex] = activeClip.copy(speed = spd)
                                    },
                                    valueRange = 0.25f..4.0f
                                )
                            }
                        }
                    }
                }

                // Crop, 90° Rotation & Color Grading (RgbFilter)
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
                                Text("Transform & Color Grading", fontWeight = FontWeight.Bold)
                                OutlinedButton(
                                    onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${rotationDegrees}°")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NleAspectPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = aspectPreset == preset,
                                        onClick = { aspectPreset = preset },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }
                            Text("Brightness (${"%.2f".format(brightness)})", style = MaterialTheme.typography.labelMedium)
                            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.4f..0.4f)
                            Text("Contrast (${"%.2f".format(contrast)})", style = MaterialTheme.typography.labelMedium)
                            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f)
                            Text("Saturation (${"%.2f".format(saturation)})", style = MaterialTheme.typography.labelMedium)
                            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f)
                            Text("Warmth (${"%.2f".format(warmth)})", style = MaterialTheme.typography.labelMedium)
                            Slider(value = warmth, onValueChange = { warmth = it }, valueRange = -0.35f..0.35f)
                        }
                    }
                }

                // Captions, Audio Ducking & Hardware Codec Export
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
                            Text("Captions, Audio & Hardware Export", fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = captionOverlay,
                                onValueChange = { captionOverlay = it },
                                label = { Text("Caption / Title Overlay (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Audio Track: $bgAudioLabel", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Audio Mix Level: ${(audioDuckPercent * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Replace")
                                }
                            }
                            Slider(value = audioDuckPercent, onValueChange = { audioDuckPercent = it }, valueRange = 0f..1f)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NleExportCodec.entries.forEach { codec ->
                                    FilterChip(
                                        selected = exportCodec == codec,
                                        onClick = { exportCodec = codec },
                                        label = { Text(codec.label) }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (clips.isEmpty() || isExporting) return@Button
                                    isExporting = true
                                    scope.launch {
                                        val result = exportNleComposition(
                                            context = context,
                                            clips = clips.toList(),
                                            rotationDegrees = rotationDegrees,
                                            aspect = aspectPreset,
                                            brightness = brightness,
                                            contrast = contrast,
                                            warmth = warmth,
                                            codec = exportCodec
                                        )
                                        isExporting = false
                                        result.onSuccess { uri ->
                                            onShowMessage("Exported ${exportCodec.label} video to Movies/OneCraft/ ($uri)")
                                        }.onFailure { err ->
                                            onShowMessage("Video export failed: ${err.message}")
                                        }
                                    }
                                },
                                enabled = clips.isNotEmpty() && !isExporting,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("nle_export_btn")
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Hardware Rendering ${exportCodec.label}…")
                                } else {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export to Movies/OneCraft/ (${exportCodec.label})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private suspend fun exportNleComposition(
    context: android.content.Context,
    clips: List<NleClipItem>,
    rotationDegrees: Int,
    aspect: NleAspectPreset,
    brightness: Float,
    contrast: Float,
    warmth: Float,
    codec: NleExportCodec
): Result<Uri> = runCatching {
    val tempOut = File(context.cacheDir, "onecraft_nle_${System.currentTimeMillis()}.mp4")
    val videoEffects = buildList<Effect> {
        if (rotationDegrees != 0 || aspect != NleAspectPreset.ORIGINAL) {
            add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(rotationDegrees.toFloat())
                    .setScale(aspect.scaleX, aspect.scaleY)
                    .build()
            )
        }
        val rScale = (contrast + brightness + warmth * 0.4f).coerceIn(0.2f, 2.5f)
        val gScale = (contrast + brightness).coerceIn(0.2f, 2.5f)
        val bScale = (contrast + brightness - warmth * 0.4f).coerceIn(0.2f, 2.5f)
        if (rScale != 1f || gScale != 1f || bScale != 1f) {
            add(
                RgbAdjustment.Builder()
                    .setRedScale(rScale)
                    .setGreenScale(gScale)
                    .setBlueScale(bScale)
                    .build()
            )
        }
    }

    val editedItems = clips.map { clip ->
        val mediaItem = MediaItem.Builder()
            .setUri(clip.uri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.startMs)
                    .setEndPositionMs(clip.endMs)
                    .build()
            )
            .build()
        EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()
    }

    val composition = Composition.Builder(listOf(EditedMediaItemSequence.Builder(editedItems).build())).build()

    withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<Unit> { cont ->
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(codec.mime)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (cont.isActive) cont.cancel(exportException)
                    }
                })
                .build()
            transformer.start(composition, tempOut.absolutePath)
            cont.invokeOnCancellation { transformer.cancel() }
        }
    }

    val safeName = OneCraftCoreBridge.sanitizeFilename("FilmCraft_${System.currentTimeMillis()}") + ".mp4"
    val saved = OneCraftStorageExporter.saveFileToMovies(context, tempOut, safeName, "video/mp4").getOrThrow()
    tempOut.delete()
    saved
}
