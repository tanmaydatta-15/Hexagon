/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Audio Forge & Live-Waveform Voice Studio: real MediaRecorder live amplitude waveform recorder
 * (60ms polling, pause/resume, auto-save to Music/OneCraft/ + Library registration)
 * + visual dual-thumb Audio Clip / Ringtone Trimmer powered by bundled FFmpeg with Media3 fallback.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

private enum class VoiceExportFormat(
    val label: String,
    val ext: String,
    val mime: String,
    val ffmpegCodecArgs: List<String>
) {
    OPUS("Opus", "opus", "audio/ogg", listOf("-c:a", "libopus", "-b:a", "128k")),
    FLAC("FLAC", "flac", "audio/flac", listOf("-c:a", "flac")),
    M4A("M4A (AAC)", "m4a", "audio/mp4", listOf("-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart")),
    MP3("MP3", "mp3", "audio/mpeg", listOf("-c:a", "libmp3lame", "-b:a", "256k"))
}

@Composable
fun VoiceForgeScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onAudioExported: ((title: String, artist: String, uri: Uri, mimeType: String, sizeBytes: Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) onShowMessage("Microphone permission is needed for Voice Studio")
    }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val waveformBars = remember { mutableStateListOf<Float>() }

    // Trimmer state
    var trimSourceFile by remember { mutableStateOf<File?>(null) }
    var trimSourceLabel by remember { mutableStateOf("Record a voice memo or pick any audio clip") }
    var trimDurationMs by remember { mutableLongStateOf(15_000L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(15_000L) }
    var exportFormat by remember { mutableStateOf(VoiceExportFormat.OPUS) }
    var isExporting by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val tmp = File(context.cacheDir, "trim_src_${System.currentTimeMillis()}.audio")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().use { input.copyTo(it) }
                    }
                    val dur = runCatching {
                        val mmr = MediaMetadataRetriever()
                        try {
                            mmr.setDataSource(tmp.absolutePath)
                            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
                        } finally {
                            runCatching { mmr.release() }
                        }
                    }.getOrDefault(15_000L).coerceAtLeast(1_000L)
                    tmp to dur
                }.getOrNull()
            }
            if (loaded != null) {
                trimSourceFile = loaded.first
                trimSourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Audio Clip"
                trimDurationMs = loaded.second
                trimStartMs = 0L
                trimEndMs = loaded.second
            }
        }
    }

    // Smooth 60ms MediaRecorder amplitude polling
    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            delay(60L)
            elapsedMs += 60L
            val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val norm = (amp / 22_000f).coerceIn(0.08f, 1f)
            waveformBars.add(norm)
            if (waveformBars.size > 48) waveformBars.removeAt(0)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("voice_forge_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "Audio Forge & Voice",
                subtitle = "Live Waveform Recorder & Ringtone Trimmer • Music/OneCraft/",
                onBack = onBack,
                backTestTag = "voice_forge_back_btn"
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Waveform Recorder Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Live-Waveform Voice Studio", fontWeight = FontWeight.Bold)
                                Text(
                                    text = "%02d:%02d".format((elapsedMs / 1000) / 60, (elapsedMs / 1000) % 60),
                                    style = TabularMonoTextStyle,
                                    color = if (isRecording) Color(0xFFB80F24) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val waveAccent = Color(0xFFB80F24)
                            val idleBar = MaterialTheme.colorScheme.outlineVariant
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                            ) {
                                val count = 48
                                val barW = (size.width / (count * 1.6f)).coerceAtLeast(3f)
                                val gap = (size.width - barW * count) / (count + 1)
                                for (i in 0 until count) {
                                    val v = waveformBars.getOrElse(i) { 0.12f }
                                    val bh = (v * size.height).coerceAtLeast(6f)
                                    val left = gap + i * (barW + gap)
                                    drawRoundRect(
                                        color = if (isRecording && i < waveformBars.size) waveAccent else idleBar,
                                        topLeft = Offset(left, (size.height - bh) / 2f),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!isRecording) {
                                    Button(
                                        onClick = {
                                            if (!hasMicPermission) {
                                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                return@Button
                                            }
                                            runCatching {
                                                val out = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
                                                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    MediaRecorder(context)
                                                } else {
                                                    @Suppress("DEPRECATION") MediaRecorder()
                                                }
                                                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                                                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                                mr.setAudioSamplingRate(48_000)
                                                mr.setAudioEncodingBitRate(192_000)
                                                mr.setOutputFile(out.absolutePath)
                                                mr.prepare()
                                                mr.start()
                                                recorder = mr
                                                recordedFile = out
                                                elapsedMs = 0L
                                                waveformBars.clear()
                                                isPaused = false
                                                isRecording = true
                                            }.onFailure {
                                                onShowMessage("Recorder start failed: ${it.message}")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB80F24)),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("voice_record_btn")
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (hasMicPermission) "Start Recording" else "Allow Mic & Record")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                                runCatching {
                                                    if (isPaused) recorder?.resume() else recorder?.pause()
                                                    isPaused = !isPaused
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isPaused) "Resume" else "Pause")
                                    }
                                    Button(
                                        onClick = {
                                            runCatching {
                                                recorder?.stop()
                                                recorder?.release()
                                            }
                                            recorder = null
                                            isRecording = false
                                            isPaused = false
                                            val capturedDuration = elapsedMs.coerceAtLeast(1_000L)
                                            recordedFile?.let { f ->
                                                trimSourceFile = f
                                                trimSourceLabel = "Voice Recording (${capturedDuration / 1000}s)"
                                                trimDurationMs = capturedDuration
                                                trimStartMs = 0L
                                                trimEndMs = capturedDuration
                                                scope.launch {
                                                    val title = "OneCraft_Voice_${System.currentTimeMillis()}"
                                                    val saved = withContext(Dispatchers.IO) {
                                                        OneCraftStorageExporter.saveFileToMusic(
                                                            context = context,
                                                            sourceFile = f,
                                                            displayName = "$title.m4a",
                                                            mimeType = "audio/mp4"
                                                        )
                                                    }
                                                    saved.onSuccess { uri ->
                                                        onAudioExported?.invoke(
                                                            title,
                                                            "Voice Studio • M4A",
                                                            uri,
                                                            "audio/mp4",
                                                            f.length()
                                                        )
                                                        onShowMessage("Saved to Music/OneCraft/ & added to Library")
                                                    }.onFailure {
                                                        onShowMessage("Recording loaded in Trimmer below")
                                                    }
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Stop & Save")
                                    }
                                }
                            }
                        }
                    }
                }

                // Visual Audio Clip / Ringtone Trimmer & Codec Export
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Audio Clip & Ringtone Trimmer", fontWeight = FontWeight.Bold)
                                    Text(trimSourceLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pick")
                                }
                            }

                            val maxF = trimDurationMs.coerceAtLeast(1_000L).toFloat()
                            RangeSlider(
                                value = trimStartMs.toFloat()..trimEndMs.toFloat(),
                                onValueChange = { r ->
                                    trimStartMs = r.start.toLong().coerceIn(0L, trimDurationMs - 500L)
                                    trimEndMs = r.endInclusive.toLong().coerceIn(trimStartMs + 500L, trimDurationMs)
                                },
                                valueRange = 0f..maxF
                            )
                            Text(
                                text = "Clip: ${"%.1fs".format(trimStartMs / 1000f)} → ${"%.1fs".format(trimEndMs / 1000f)} (${"%.1fs".format((trimEndMs - trimStartMs) / 1000f)})",
                                style = TabularMonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VoiceExportFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = exportFormat == fmt,
                                        onClick = { exportFormat = fmt },
                                        label = { Text(fmt.label) }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val src = trimSourceFile ?: return@Button
                                    if (isExporting) return@Button
                                    isExporting = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                var finalFormat = exportFormat
                                                var outTmp = File(context.cacheDir, "onecraft_trim_${System.currentTimeMillis()}.${finalFormat.ext}")
                                                val clipDurationMs = (trimEndMs - trimStartMs).coerceAtLeast(500L)
                                                FfmpegKitEngine.attachContext(context)
                                                val startSec = String.format(Locale.US, "%.3f", trimStartMs / 1000.0)
                                                val durSec = String.format(Locale.US, "%.3f", clipDurationMs / 1000.0)
                                                val args = buildList {
                                                    add("-y")
                                                    add("-ss"); add(startSec)
                                                    add("-t"); add(durSec)
                                                    add("-i"); add(src.absolutePath)
                                                    addAll(finalFormat.ffmpegCodecArgs)
                                                    add(outTmp.absolutePath)
                                                }
                                                val ffmpegRes = FfmpegKitEngine.executeRawArgs(
                                                    taskId = "trim_${System.currentTimeMillis()}",
                                                    args = args,
                                                    outputFile = outTmp,
                                                    expectedDurationMs = clipDurationMs
                                                )
                                                if (ffmpegRes.isFailure) {
                                                    // Hardware Media3 Transformer M4A fallback if native FFmpeg binary isn't available
                                                    runCatching { outTmp.delete() }
                                                    finalFormat = VoiceExportFormat.M4A
                                                    outTmp = File(context.cacheDir, "onecraft_trim_${System.currentTimeMillis()}.m4a")
                                                    trimAudioWithMedia3Fallback(context, src, outTmp, trimStartMs, trimEndMs)
                                                }
                                                val title = "OneCraft_Clip_${System.currentTimeMillis()}"
                                                val sizeBytes = outTmp.length()
                                                val saved = OneCraftStorageExporter.saveFileToMusic(
                                                    context,
                                                    outTmp,
                                                    "$title.${finalFormat.ext}",
                                                    finalFormat.mime
                                                ).getOrThrow()
                                                outTmp.delete()
                                                Triple(saved, title to finalFormat, sizeBytes)
                                            }
                                        }
                                        isExporting = false
                                        res.onSuccess { (uri, meta, sizeBytes) ->
                                            val (title, fmt) = meta
                                            onAudioExported?.invoke(title, "Audio Forge • ${fmt.label}", uri, fmt.mime, sizeBytes)
                                            onShowMessage("Saved ${fmt.label} clip to Music/OneCraft/ & Library")
                                        }.onFailure { err ->
                                            onShowMessage("Trim failed: ${err.message}")
                                        }
                                    }
                                },
                                enabled = trimSourceFile != null && !isExporting,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isExporting) "Exporting ${exportFormat.label}…" else "Trim & Export to Music/OneCraft/")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private suspend fun trimAudioWithMedia3Fallback(
    context: Context,
    srcFile: File,
    outFile: File,
    startMs: Long,
    endMs: Long
) = withContext(Dispatchers.Main) {
    val item = MediaItem.Builder()
        .setUri(Uri.fromFile(srcFile))
        .setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startMs)
                .setEndPositionMs(endMs)
                .build()
        )
        .build()
    val edited = EditedMediaItem.Builder(item).setRemoveVideo(true).build()
    suspendCancellableCoroutine<Unit> { cont ->
        val transformer = Transformer.Builder(context)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    if (cont.isActive) cont.cancel(exportException)
                }
            })
            .build()
        transformer.start(edited, outFile.absolutePath)
        cont.invokeOnCancellation { transformer.cancel() }
    }
}
