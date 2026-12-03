/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Interactive 5-slide animated Replay Story Deck with auto-advance, hold-to-pause,
 * 24-hour listening clock, blurred Top Song reveal, Top Artist/Album share bars, and PNG card export.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.tanmaydatta.hexagon.data.model.MediaTrack
import com.tanmaydatta.hexagon.ui.components.HexagonBrandEmblem
import com.tanmaydatta.hexagon.ui.components.TrackArtwork
import com.tanmaydatta.hexagon.ui.components.cleanArtistLabel
import com.tanmaydatta.hexagon.ui.glass.GlassFeel
import com.tanmaydatta.hexagon.ui.glass.LocalHexagonHaptics
import com.tanmaydatta.hexagon.ui.glass.glassPressScale
import com.tanmaydatta.hexagon.ui.glass.hexagonGlassSurface
import com.tanmaydatta.hexagon.ui.theme.HexagonGreenDark
import com.tanmaydatta.hexagon.ui.theme.TabularMonoTextStyle
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ReplayMetrics(
    val totalPlays: Int,
    val totalMinutes: Int,
    val libraryCount: Int,
    val likedCount: Int,
    val hourlyCounts: List<Int>,
    val peakHour: Int,
    val personaLabel: String,
    val personaWindow: String,
    val topSong: MediaTrack?,
    val topArtists: List<Pair<String, Float>>,
    val topAlbums: List<Pair<String, Float>>
)

@Composable
fun ReplayStoryScreen(
    tracks: List<MediaTrack>,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onClose: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHexagonHaptics.current

    val totalSlides = 5
    var slideIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    val slideProgress = remember { Animatable(0f) }

    val metrics = remember(tracks) { computeReplayMetrics(tracks) }

    // Auto-advance ticker per slide (5.5s), immediately pausing while user holds down
    LaunchedEffect(slideIndex) {
        slideProgress.snapTo(0f)
    }

    LaunchedEffect(slideIndex, isPaused) {
        if (isPaused) {
            slideProgress.stop()
            return@LaunchedEffect
        }
        val remaining = (1f - slideProgress.value).coerceIn(0.01f, 1f)
        val durationMs = (5500f * remaining).roundToInt().coerceAtLeast(120)
        slideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        if (isActive && !isPaused && slideProgress.value >= 0.995f) {
            if (slideIndex < totalSlides - 1) {
                slideIndex++
            } else {
                isPaused = true
            }
        }
    }

    val slideGradients = remember {
        listOf(
            listOf(Color(0xFF07140D), Color(0xFF0E2A1B), Color(0xFF040608)),
            listOf(Color(0xFF071321), Color(0xFF102A43), Color(0xFF05070B)),
            listOf(Color(0xFF150A1E), Color(0xFF281238), Color(0xFF07070A)),
            listOf(Color(0xFF1B1208), Color(0xFF311F0D), Color(0xFF080706)),
            listOf(Color(0xFF07120E), Color(0xFF123624), Color(0xFF050608))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(slideGradients[slideIndex % slideGradients.size]))
            .pointerInput(slideIndex) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.34f) {
                            haptics.play(GlassFeel.Tick)
                            if (slideIndex > 0) slideIndex-- else {
                                scope.launch { slideProgress.snapTo(0f) }
                            }
                        } else {
                            haptics.play(GlassFeel.Tick)
                            if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
                        }
                    }
                )
            }
            .testTag("replay_story_deck")
    ) {
        // Full-bleed blurred cover backdrop on Slide 3 (Top Song Reveal)
        if (slideIndex == 2 && metrics.topSong != null) {
            TrackArtwork(
                track = metrics.topSong,
                cornerRadius = 0.dp,
                decodeSizePx = 512,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(28.dp) else Modifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.62f),
                                Color.Black.copy(alpha = 0.48f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Segmented Story Progress Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(totalSlides) { idx ->
                    val fillFraction = when {
                        idx < slideIndex -> 1f
                        idx == slideIndex -> slideProgress.value.coerceIn(0f, 1f)
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fillFraction)
                                .clip(CircleShape)
                                .background(if (idx == slideIndex) HexagonGreenDark else Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Top Chrome Row: Hexagon Replay Pill + Pause badge + Close (X)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    HexagonBrandEmblem(size = 28.dp)
                    Column {
                        Text(
                            text = "HEXAGON REPLAY",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isPaused) "Paused • Release to resume" else "Hold to pause • Tap edges",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
                if (isPaused) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Paused",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
                        .hexagonGlassSurface(shape = CircleShape, overArtwork = true)
                        .clickable {
                            haptics.play(GlassFeel.Tap)
                            onClose()
                        }
                        .testTag("replay_story_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Replay Story",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Slide Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = slideIndex,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { if (forward) it / 5 else -it / 5 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { if (forward) -it / 5 else it / 5 })
                    },
                    label = "replay_story_slide"
                ) { page ->
                    when (page) {
                        0 -> SlideTotalListeningTime(metrics = metrics)
                        1 -> SlidePeakListeningClock(metrics = metrics)
                        2 -> SlideTopSongReveal(
                            topSong = metrics.topSong,
                            onPreviewPlay = { song ->
                                haptics.play(GlassFeel.Confirm)
                                onPlayTrack(song, tracks)
                            }
                        )
                        3 -> SlideTopArtistAndAlbum(metrics = metrics)
                        else -> SlideSummaryShareCard(
                            metrics = metrics,
                            isExporting = isExporting,
                            onShareCard = {
                                if (isExporting) return@SlideSummaryShareCard
                                isExporting = true
                                haptics.play(GlassFeel.Confirm)
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        exportReplaySummaryCardPng(context, metrics)
                                    }
                                    isExporting = false
                                    result.onSuccess { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_TEXT, "My Hexagon Replay — ${metrics.totalMinutes} min • ${metrics.personaLabel}")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Hexagon Replay"))
                                        }.onFailure {
                                            onShowMessage("Saved Replay card PNG")
                                        }
                                    }.onFailure { err ->
                                        onShowMessage("Could not export card: ${err.message ?: "error"}")
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Bottom slide caption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Slide ${slideIndex + 1} of $totalSlides",
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.65f)
                )
                Text(
                    text = "100% Local On-Device Stats",
                    style = MaterialTheme.typography.labelSmall,
                    color = HexagonGreenDark.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun SlideTotalListeningTime(metrics: ReplayMetrics) {
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    val animatedMinutes by animateIntAsState(
        targetValue = if (animateIn) metrics.totalMinutes else 0,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "replay_total_minutes"
    )
    val animatedPlays by animateIntAsState(
        targetValue = if (animateIn) metrics.totalPlays else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "replay_total_plays"
    )

    val hours = animatedMinutes / 60
    val remMinutes = animatedMinutes % 60

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("replay_slide_listening_time"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "TOTAL LISTENING TIME",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
            color = HexagonGreenDark
        )
        Text(
            text = if (hours > 0) "${hours}h ${remMinutes}m" else "${animatedMinutes} min",
            style = TabularMonoTextStyle.copy(fontSize = 54.sp, fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Spent immersed in your local library",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReplayMetricGlassBox(
                label = "TOTAL PLAYS",
                value = animatedPlays.toString(),
                modifier = Modifier.weight(1f)
            )
            ReplayMetricGlassBox(
                label = "TRACKS",
                value = metrics.libraryCount.toString(),
                modifier = Modifier.weight(1f)
            )
            ReplayMetricGlassBox(
                label = "LIKED",
                value = metrics.likedCount.toString(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SlidePeakListeningClock(metrics: ReplayMetrics) {
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val chartReveal by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "replay_clock_reveal"
    )

    val maxCount = (metrics.hourlyCounts.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("replay_slide_peak_clock"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = HexagonGreenDark,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "PEAK LISTENING CLOCK",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = HexagonGreenDark
            )
        }

        Text(
            text = metrics.personaLabel,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = "Peak window: ${metrics.personaWindow} • Most active at ${formatHourLabel(metrics.peakHour)}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )

        // 24-Hour Radial Listening Dial
        Box(
            modifier = Modifier
                .size(198.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerR = size.minDimension * 0.28f
                val maxR = size.minDimension * 0.46f

                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = innerR,
                    center = center,
                    style = Stroke(width = 2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = maxR,
                    center = center,
                    style = Stroke(width = 1.5f)
                )

                for (hour in 0 until 24) {
                    val angleRad = ((hour / 24.0) * 2.0 * PI) - (PI / 2.0)
                    val ratio = (metrics.hourlyCounts[hour].toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                    val rEnd = innerR + (maxR - innerR) * ratio * chartReveal
                    val start = Offset(
                        x = center.x + (cos(angleRad) * innerR).toFloat(),
                        y = center.y + (sin(angleRad) * innerR).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (cos(angleRad) * rEnd).toFloat(),
                        y = center.y + (sin(angleRad) * rEnd).toFloat()
                    )
                    val isPeak = hour == metrics.peakHour
                    drawLine(
                        color = if (isPeak) HexagonGreenDark else Color.White.copy(alpha = 0.25f + ratio * 0.65f),
                        start = start,
                        end = end,
                        strokeWidth = if (isPeak) 9f else 5.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatHourLabel(metrics.peakHour),
                    style = TabularMonoTextStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "PEAK",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = HexagonGreenDark
                )
            }
        }

        // 24-Hour Distribution Bar Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .hexagonGlassSurface(shape = RoundedCornerShape(18.dp), overArtwork = true)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    val barGap = 4f
                    val barW = ((size.width - barGap * 23f) / 24f).coerceAtLeast(3f)
                    for (hour in 0 until 24) {
                        val ratio = (metrics.hourlyCounts[hour].toFloat() / maxCount.toFloat()).coerceIn(0.1f, 1f)
                        val barH = size.height * ratio * chartReveal
                        val left = hour * (barW + barGap)
                        drawRoundRect(
                            color = if (hour == metrics.peakHour) HexagonGreenDark else Color.White.copy(alpha = 0.35f + ratio * 0.55f),
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("12A", "6A", "12P", "6P", "11P").forEach { tick ->
                        Text(
                            text = tick,
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideTopSongReveal(
    topSong: MediaTrack?,
    onPreviewPlay: (MediaTrack) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("replay_slide_top_song"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "YOUR #1 TRACK",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
            color = HexagonGreenDark
        )
        if (topSong == null) {
            Text(
                text = "Start playing music to reveal your #1 song",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        } else {
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .hexagonGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        overArtwork = true,
                        shadowElevation = 18.dp
                    )
                    .padding(6.dp)
            ) {
                TrackArtwork(
                    track = topSong,
                    cornerRadius = 21.dp,
                    decodeSizePx = 512,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = topSong.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = cleanArtistLabel(topSong),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = HexagonGreenDark.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "${topSong.playCount.coerceAtLeast(1)} plays",
                    style = TabularMonoTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = HexagonGreenDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Button(
                onClick = { onPreviewPlay(topSong) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HexagonGreenDark,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .glassPressScale(pressedScale = 0.94f, feelOnPress = null)
                    .testTag("replay_top_song_preview_btn")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play #1 Song", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SlideTopArtistAndAlbum(metrics: ReplayMetrics) {
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("replay_slide_artist_album"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "TOP ARTISTS & ALBUMS",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = HexagonGreenDark,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        // Top Artists Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .hexagonGlassSurface(shape = RoundedCornerShape(22.dp), overArtwork = true)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = HexagonGreenDark, modifier = Modifier.size(18.dp))
                    Text("Top Artists", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
                if (metrics.topArtists.isEmpty()) {
                    Text("No artist plays recorded yet.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                } else {
                    metrics.topArtists.forEachIndexed { idx, (artist, share) ->
                        ShareRankBarRow(
                            rank = idx + 1,
                            label = artist,
                            shareFraction = if (animateIn) share else 0f,
                            barColor = if (idx == 0) HexagonGreenDark else Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }

        // Top Albums Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .hexagonGlassSurface(shape = RoundedCornerShape(22.dp), overArtwork = true)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                    Text("Top Albums", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
                if (metrics.topAlbums.isEmpty()) {
                    Text("No album plays recorded yet.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                } else {
                    metrics.topAlbums.forEachIndexed { idx, (album, share) ->
                        ShareRankBarRow(
                            rank = idx + 1,
                            label = album,
                            shareFraction = if (animateIn) share else 0f,
                            barColor = if (idx == 0) Color(0xFFF59E0B) else Color(0xFFA78BFA)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareRankBarRow(
    rank: Int,
    label: String,
    shareFraction: Float,
    barColor: Color
) {
    val animatedShare by animateFloatAsState(
        targetValue = shareFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "replay_share_bar_$rank"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#$rank  $label",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${(animatedShare * 100f).roundToInt()}%",
                style = TabularMonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedShare.coerceAtLeast(0.05f))
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun SlideSummaryShareCard(
    metrics: ReplayMetrics,
    isExporting: Boolean,
    onShareCard: () -> Unit
) {
    val topArtist = metrics.topArtists.firstOrNull()?.first ?: "Local Collection"
    val topAlbum = metrics.topAlbums.firstOrNull()?.first ?: "Offline Vault"
    val topSongTitle = metrics.topSong?.title ?: "No plays yet"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("replay_slide_summary_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .hexagonGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    backdropTint = Color(0xFF0E1D15),
                    overArtwork = true,
                    shadowElevation = 20.dp
                )
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HexagonBrandEmblem(size = 34.dp)
                        Column {
                            Text(
                                text = "HEXAGON REPLAY",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = metrics.personaLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = HexagonGreenDark
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = HexagonGreenDark.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "${metrics.totalMinutes} MIN",
                            style = TabularMonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = HexagonGreenDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                SummaryStatLine(label = "TOP SONG", value = topSongTitle)
                SummaryStatLine(label = "TOP ARTIST", value = topArtist)
                SummaryStatLine(label = "TOP ALBUM", value = topAlbum)
                SummaryStatLine(
                    label = "PEAK LISTENING HOUR",
                    value = "${formatHourLabel(metrics.peakHour)} • ${metrics.totalPlays} plays"
                )
            }
        }

        Button(
            onClick = onShareCard,
            enabled = !isExporting,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = HexagonGreenDark,
                contentColor = Color.Black
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .glassPressScale(pressedScale = 0.95f, feelOnPress = null)
                .testTag("replay_share_card_btn")
        ) {
            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isExporting) "Rendering High-Res PNG..." else "Share Card",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SummaryStatLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            letterSpacing = 1.2.sp,
            color = Color.White.copy(alpha = 0.56f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReplayMetricGlassBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .hexagonGlassSurface(shape = RoundedCornerShape(18.dp), overArtwork = true)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = TabularMonoTextStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

private fun computeReplayMetrics(tracks: List<MediaTrack>): ReplayMetrics {
    val totalPlays = tracks.sumOf { it.playCount.coerceAtLeast(0) }
    val totalMs = tracks.sumOf { track ->
        val plays = track.playCount.coerceAtLeast(0)
        if (plays > 0) plays * track.durationMs.coerceAtLeast(180_000L) else 0L
    }
    val totalMinutes = (totalMs / 60_000L).toInt()
    val likedCount = tracks.count { it.isLiked }

    val hourly = IntArray(24)
    val cal = Calendar.getInstance()
    tracks.forEach { t ->
        if (t.playCount > 0) {
            val ts = if (t.lastPlayedAt > 0L) t.lastPlayedAt else t.dateAdded
            cal.timeInMillis = ts
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourly[hour] += t.playCount.coerceAtLeast(1)
        }
    }
    val hasHourlyData = hourly.any { it > 0 }
    val peakHour = if (hasHourlyData) {
        hourly.indices.maxByOrNull { hourly[it] } ?: 21
    } else {
        21
    }
    val (persona, window) = when (peakHour) {
        in 5..10 -> "Early Bird" to "5 AM – 11 AM"
        in 11..16 -> "Daytime Groover" to "11 AM – 5 PM"
        in 17..21 -> "Evening Listener" to "5 PM – 10 PM"
        else -> "Night Owl" to "10 PM – 5 AM"
    }

    val topSong = tracks.maxWithOrNull(compareBy<MediaTrack> { it.playCount }.thenBy { it.lastPlayedAt })
        ?.takeIf { it.playCount > 0 } ?: tracks.firstOrNull()

    val playedTracks = tracks.filter { it.playCount > 0 }.ifEmpty { tracks }
    val totalWeight = playedTracks.sumOf { it.playCount.coerceAtLeast(1) }.coerceAtLeast(1).toFloat()

    val topArtists = playedTracks
        .groupBy { cleanArtistLabel(it) }
        .map { (artist, list) -> artist to (list.sumOf { it.playCount.coerceAtLeast(1) } / totalWeight) }
        .sortedByDescending { it.second }
        .take(3)

    val topAlbums = playedTracks
        .groupBy { it.album.trim().ifBlank { "Singles & Vault" } }
        .map { (album, list) -> album to (list.sumOf { it.playCount.coerceAtLeast(1) } / totalWeight) }
        .sortedByDescending { it.second }
        .take(3)

    return ReplayMetrics(
        totalPlays = totalPlays,
        totalMinutes = totalMinutes,
        libraryCount = tracks.size,
        likedCount = likedCount,
        hourlyCounts = hourly.toList(),
        peakHour = peakHour,
        personaLabel = persona,
        personaWindow = window,
        topSong = topSong,
        topArtists = topArtists,
        topAlbums = topAlbums
    )
}

private fun formatHourLabel(hour24: Int): String {
    val h = hour24.coerceIn(0, 23)
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}

private fun exportReplaySummaryCardPng(
    context: Context,
    metrics: ReplayMetrics
): Result<android.net.Uri> = runCatching {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    // Deep obsidian-emerald gradient backdrop
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(0xFF060B08.toInt(), 0xFF0F291A.toInt(), 0xFF05070A.toInt()),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Translucent glass card container
    val cardRect = RectF(84f, 180f, width - 84f, height - 180f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC141918.toInt() }
    canvas.drawRoundRect(cardRect, 64f, 64f, cardPaint)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0x5530D158
    }
    canvas.drawRoundRect(cardRect, 64f, 64f, borderPaint)

    // Draw Ribbon Hexagon/H Wave Mark emblem at top-left of card
    val cx = 210f
    val cy = 320f
    val r = 64f
    val hexPath = Path().apply {
        for (i in 0 until 6) {
            val angle = Math.toRadians((60 * i - 90).toDouble())
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    val hexStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f
        strokeJoin = Paint.Join.ROUND
        color = 0xFF30D158.toInt()
    }
    canvas.drawPath(hexPath, hexStroke)

    val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
        color = 0xFFFFFFFF.toInt()
    }
    // Curved ribbon H legs + diagonal wave crossbar
    canvas.drawLine(cx - 22f, cy - 26f, cx - 22f, cy + 26f, ribbonPaint)
    canvas.drawLine(cx + 22f, cy - 26f, cx + 22f, cy + 26f, ribbonPaint)
    val waveBar = Path().apply {
        moveTo(cx - 22f, cy + 6f)
        quadTo(cx, cy - 12f, cx + 22f, cy - 6f)
    }
    canvas.drawPath(waveBar, ribbonPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 52f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF30D158.toInt()
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 118f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    canvas.drawText("HEXAGON REPLAY", 304f, 315f, titlePaint)
    canvas.drawText(metrics.personaLabel.uppercase(), 304f, 368f, accentPaint)

    canvas.drawText("TOTAL LISTENING TIME", 148f, 520f, labelPaint)
    val hours = metrics.totalMinutes / 60
    val remMin = metrics.totalMinutes % 60
    val timeText = if (hours > 0) "${hours}h ${remMin}m" else "${metrics.totalMinutes} min"
    canvas.drawText(timeText, 148f, 648f, heroNumPaint)
    canvas.drawText("${metrics.totalPlays} plays • Peak at ${formatHourLabel(metrics.peakHour)}", 148f, 718f, accentPaint)

    fun ellipsize(raw: String, maxChars: Int = 24): String =
        if (raw.length <= maxChars) raw else raw.take(maxChars - 1) + "…"

    var y = 890f
    val rows = listOf(
        "TOP SONG" to (metrics.topSong?.title ?: "Local Library"),
        "TOP ARTIST" to (metrics.topArtists.firstOrNull()?.first ?: "Hexagon Artist"),
        "TOP ALBUM" to (metrics.topAlbums.firstOrNull()?.first ?: "Offline Vault"),
        "LISTENER WINDOW" to "${metrics.personaLabel} (${metrics.personaWindow})"
    )
    rows.forEach { (k, v) ->
        canvas.drawText(k, 148f, y, labelPaint)
        canvas.drawText(ellipsize(v), 148f, y + 66f, valuePaint)
        y += 186f
    }

    canvas.drawText("100% Offline • Hexagon Media Suite", 148f, height - 246f, labelPaint)

    val outDir = File(context.cacheDir, "shares").apply { mkdirs() }
    val outFile = File(outDir, "hexagon_replay_card_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bitmap.recycle()

    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}
