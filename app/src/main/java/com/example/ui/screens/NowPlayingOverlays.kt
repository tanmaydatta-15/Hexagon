/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Synced blurred lyrics animation & queue UI inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0)
 * and upstream lyrics motion concepts by binimum.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.LocalReduceDynamicBlur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaTrack
import com.example.metadata.LyricsProvider
import com.example.metadata.LyricsUiState
import com.example.playback.PlaybackUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTrackQualityBadge
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.TabularMonoTextStyle
import java.util.Locale

/**
 * Full-screen BitChord Lyrics surface supporting LrcLib (synced time-coded LRC with tap-to-seek),
 * Genius (unsynced scrollable editorial view), Embedded tags, manual search override, and sync offset.
 */
@Composable
fun BitChordLyricsPage(
    track: MediaTrack,
    positionMs: Long,
    lyricsState: LyricsUiState,
    wordByWordLyrics: Boolean,
    palette: ArtworkPaletteColors,
    onSelectProvider: (LyricsProvider) -> Unit,
    onSearchManually: (String, String, LyricsProvider) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchDialog by remember { mutableStateOf(false) }
    val activeResult = lyricsState.activeResult
    val effectivePosMs = (positionMs + lyricsState.syncOffsetMs).coerceAtLeast(0L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .testTag("now_playing_lyrics_page")
    ) {
        // Provider Switcher Glass Pills (LrcLib / Genius / Embedded) + Manual Search Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LyricsProvider.entries.forEach { provider ->
                val selected = lyricsState.activeProvider == provider
                val hasCached = lyricsState.results.containsKey(provider)
                Surface(
                    shape = CircleShape,
                    color = if (selected) palette.vibrant else Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) Color.Transparent else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelectProvider(provider) }
                        .testTag("lyrics_provider_${provider.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = provider.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.onAccent else Color.White.copy(alpha = 0.88f)
                        )
                        if (hasCached && !selected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.vibrant)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { showSearchDialog = true }
                    .testTag("lyrics_manual_search_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search lyrics manually",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Sync offset bar when synced lyrics are active
        if (activeResult != null && activeResult.isSynced) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = activeResult.attribution.ifBlank { "Synced Lyrics" },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "-0.25s",
                            style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onAdjustOffset(-250L) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("lyrics_offset_minus")
                        )
                        val offsetSec = lyricsState.syncOffsetMs / 1000f
                        Text(
                            text = String.format(Locale.US, "%+.2fs", offsetSec),
                            style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.vibrant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onResetOffset)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("lyrics_offset_reset")
                        )
                        Text(
                            text = "+0.25s",
                            style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onAdjustOffset(250L) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("lyrics_offset_plus")
                        )
                    }
                }
            }
        } else if (activeResult != null && activeResult.attribution.isNotBlank()) {
            Text(
                text = activeResult.attribution,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Lyrics Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when {
                lyricsState.isLoading && activeResult == null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.vibrant,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Fetching ${lyricsState.activeProvider.label} lyrics…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                activeResult != null && activeResult.isSynced && activeResult.lines.isNotEmpty() -> {
                    val lines = activeResult.lines
                    val reduceBlur = LocalReduceDynamicBlur.current
                    val blurInactiveLines = !reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val activeIndex = remember(effectivePosMs, lines) {
                        var idx = 0
                        for (i in lines.indices) {
                            if (lines[i].timeMs <= effectivePosMs) idx = i else break
                        }
                        idx
                    }
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIndex) {
                        runCatching {
                            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(
                            items = lines,
                            key = { idx, line -> "${idx}_${line.timeMs}" }
                        ) { idx, line ->
                            val isCurrent = idx == activeIndex
                            val distance = kotlin.math.abs(idx - activeIndex)
                            val targetAlpha = when {
                                isCurrent -> 1f
                                distance == 1 -> 0.52f
                                distance == 2 -> 0.34f
                                else -> 0.22f
                            }
                            val textColor by animateColorAsState(
                                targetValue = if (isCurrent) Color.White else Color.White.copy(alpha = targetAlpha),
                                animationSpec = tween(240),
                                label = "lyric_color_$idx"
                            )
                            val lineScale by animateFloatAsState(
                                targetValue = if (isCurrent) 1.0f else 0.94f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "lyric_scale_$idx"
                            )
                            val lineModifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .then(
                                    if (!isCurrent && blurInactiveLines) {
                                        Modifier.blur(if (distance >= 2) 2.5.dp else 1.5.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeekTo(line.timeMs) }
                                .padding(vertical = 4.dp)

                            if (isCurrent && wordByWordLyrics) {
                                val nextTime = lines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4000L)
                                val lineSpan = (nextTime - line.timeMs).coerceAtLeast(600L)
                                val fraction = ((effectivePosMs - line.timeMs).toFloat() / lineSpan.toFloat()).coerceIn(0f, 1f)
                                val words = remember(line.text) { line.text.split(" ") }
                                val litCount = ((words.size * fraction).toInt() + 1).coerceIn(1, words.size)
                                val styled = buildAnnotatedString {
                                    words.forEachIndexed { wIdx, w ->
                                        withStyle(
                                            SpanStyle(
                                                color = if (wIdx < litCount) Color.White else Color.White.copy(alpha = 0.52f),
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(w)
                                            if (wIdx < words.lastIndex) append(" ")
                                        }
                                    }
                                }
                                Text(
                                    text = styled,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 24.sp,
                                        lineHeight = 32.sp
                                    ),
                                    modifier = lineModifier
                                )
                            } else {
                                Text(
                                    text = line.text,
                                    style = if (isCurrent) {
                                        MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 32.sp)
                                    } else {
                                        MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 28.sp)
                                    },
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    color = textColor,
                                    modifier = lineModifier
                                )
                            }
                        }
                    }
                }

                activeResult != null && activeResult.plainText.isNotBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = activeResult.plainText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                lineHeight = 31.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = lyricsState.errorMessage ?: "No lyrics loaded for \"${track.title}\".",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showSearchDialog = true },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.vibrant,
                                    contentColor = palette.onAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Search Lyrics")
                            }
                            if (lyricsState.activeProvider != LyricsProvider.GENIUS) {
                                OutlinedButton(
                                    onClick = { onSelectProvider(LyricsProvider.GENIUS) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text("Try Genius")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        var titleInput by remember(track.id) {
            mutableStateOf(lyricsState.customQueryTitle.ifBlank { track.title })
        }
        var artistInput by remember(track.id) {
            mutableStateOf(
                lyricsState.customQueryArtist.ifBlank {
                    track.artist.takeUnless { it.equals("<unknown>", true) }.orEmpty()
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search ${lyricsState.activeProvider.label} Lyrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Track title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artistInput,
                        onValueChange = { artistInput = it },
                        label = { Text("Artist (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSearchDialog = false
                        onSearchManually(titleInput, artistInput, lyricsState.activeProvider)
                    },
                    shape = CircleShape
                ) {
                    Text("Search")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Interactive reorderable playback queue page with Up/Down reorder handles wired directly
 * into Media3 [MediaController.moveMediaItem] via [onMoveQueueItem].
 */
@Composable
fun BitChordQueuePage(
    playbackState: PlaybackUiState,
    palette: ArtworkPaletteColors,
    onSelectQueueTrack: (MediaTrack) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val queue = playbackState.queue
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("now_playing_queue_page")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Up Next",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "${queue.size} tracks",
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(
                items = queue,
                key = { idx, item -> "q_${idx}_${item.id}" }
            ) { idx, item ->
                val isCurrent = idx == playbackState.currentIndex || item.id == playbackState.currentTrack?.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) palette.vibrant.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) palette.vibrant.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectQueueTrack(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            TrackArtwork(
                                track = item,
                                cornerRadius = 10.dp,
                                decodeSizePx = 128,
                                modifier = Modifier.size(44.dp)
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Playing",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cleanArtistLabel(item)} • ${formatDuration(item.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onMoveQueueItem(idx, idx - 1) },
                            enabled = idx > 0,
                            modifier = Modifier
                                .size(34.dp)
                                .alpha(if (idx > 0) 1f else 0.25f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onMoveQueueItem(idx, idx + 1) },
                            enabled = idx < queue.lastIndex,
                            modifier = Modifier
                                .size(34.dp)
                                .alpha(if (idx < queue.lastIndex) 1f else 0.25f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Audio Transform & Real-Time Codec Info Modal Bottom Sheet:
 * Speed (0.5x–2.0x), Pitch (0.5x–1.5x), 10-Band EQ shortcut, and Codec / Bitrate / Format readout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioTransformAndInfoSheet(
    track: MediaTrack,
    playbackSpeed: Float,
    playbackPitch: Float,
    palette: ArtworkPaletteColors,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFullSongInfo: () -> Unit,
    onConvertAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = palette.vibrant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio Transform & Codec Info",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onSetSpeed(1.0f)
                        onSetPitch(1.0f)
                    }
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset speed and pitch")
                }
            }

            // Real-time Codec & Telemetry Readout Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTrackQualityBadge(track),
                            style = TabularMonoTextStyle,
                            color = palette.vibrant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append(formatDuration(track.durationMs))
                                if (track.sizeBytes > 0L) {
                                    append(" • ").append(formatBytes(track.sizeBytes))
                                }
                            },
                            style = TabularMonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "MIME: ${track.mimeType.ifBlank { "audio/*" }} • Source: ${track.source.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Playback Speed Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Playback Speed", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = String.format(Locale.US, "%.2fx", playbackSpeed),
                        style = TabularMonoTextStyle,
                        fontWeight = FontWeight.Bold,
                        color = palette.vibrant
                    )
                }
                Slider(
                    value = playbackSpeed,
                    onValueChange = { onSetSpeed((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.vibrant,
                        activeTrackColor = palette.vibrant
                    )
                )
            }

            // Playback Pitch Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pitch Shift", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = String.format(Locale.US, "%.2fx", playbackPitch),
                        style = TabularMonoTextStyle,
                        fontWeight = FontWeight.Bold,
                        color = palette.vibrant
                    )
                }
                Slider(
                    value = playbackPitch,
                    onValueChange = { onSetPitch((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.vibrant,
                        activeTrackColor = palette.vibrant
                    )
                )
            }

            // Quick Actions Row: 10-Band EQ, FFmpeg Convert, Full Song Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenEqualizer()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("EQ", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onConvertAudio()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Convert", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenFullSongInfo()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Tags", maxLines = 1)
                }
            }
        }
    }
}
