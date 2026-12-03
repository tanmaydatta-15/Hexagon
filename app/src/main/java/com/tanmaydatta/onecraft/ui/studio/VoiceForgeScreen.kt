/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Audio Forge & Live-Waveform Voice Studio: real MediaRecorder live amplitude waveform recorder
 * (pause/resume) + visual dual-thumb Audio Clip / Ringtone Trimmer exporting Opus / FLAC / M4A / MP3.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class VoiceExportFormat(val label: String, val ext: String, val mime: String, val ffmpegArgs: String) {
    OPUS("Opus", "opus", "audio/ogg", "-c:a libopus -b:a 128k"),
    FLAC("FLAC", "flac", "audio/flac", "-c:a flac"),
    M4A("M4A (AAC)", "m4a", "audio/mp4", "-c:a aac -b:a 192k"),
    MP3("MP3", "mp3", "audio/mpeg", "-c:a libmp3lame -b:a 256k")
}

@Composable
fun VoiceForgeScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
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
                        mmr.setDataSource(tmp.absolutePath)
                        val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
                        mmr.release()
                        ms.coerceAtLeast(1_000L)
                    }.getOrDefault(15_000L)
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

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            delay(80L)
            elapsedMs += 80L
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
                                        modifier = Modifier.weight(1f).testTag("voice_record_btn")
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
                                            recordedFile?.let { f ->
                                                trimSourceFile = f
                                                trimSourceLabel = "Voice Recording (${elapsedMs / 1000}s)"
                                                trimDurationMs = elapsedMs.coerceAtLeast(1_000L)
                                                trimStartMs = 0L
                                                trimEndMs = trimDurationMs
                                                onShowMessage("Recording ready in Trimmer below")
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Stop & Load")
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
                                                val outTmp = File(context.cacheDir, "onecraft_trim_${System.currentTimeMillis()}.${exportFormat.ext}")
                                                val startSec = "%.3f".format(trimStartMs / 1000.0)
                                                val durSec = "%.3f".format((trimEndMs - trimStartMs).coerceAtLeast(500L) / 1000.0)
                                                val cmd = "-y -ss $startSec -t $durSec -i \"${src.absolutePath}\" ${exportFormat.ffmpegArgs} \"${outTmp.absolutePath}\""
                                                val session = FFmpegKit.execute(cmd)
                                                if (!ReturnCode.isSuccess(session.returnCode) || !outTmp.exists()) {
                                                    error("FFmpeg trim failed")
                                                }
                                                val saved = OneCraftStorageExporter.saveFileToMusic(
                                                    context,
                                                    outTmp,
                                                    "OneCraft_Clip_${System.currentTimeMillis()}.${exportFormat.ext}",
                                                    exportFormat.mime
                                                ).getOrThrow()
                                                outTmp.delete()
                                                saved
                                            }
                                        }
                                        isExporting = false
                                        onShowMessage(if (res.isSuccess) "Saved ${exportFormat.label} clip to Music/OneCraft/" else "Trim failed: ${res.exceptionOrNull()?.message}")
                                    }
                                },
                                enabled = trimSourceFile != null && !isExporting,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(50.dp)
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
