/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Replay listening stats & dark-gradient hero cards adapted from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.hexagon.data.model.MediaTrack
import com.tanmaydatta.hexagon.ui.components.HexagonSegmentedPill
import com.tanmaydatta.hexagon.ui.components.HexagonSubScreenHeader
import com.tanmaydatta.hexagon.ui.components.GroupedTrackRow
import com.tanmaydatta.hexagon.ui.components.TrackArtwork
import com.tanmaydatta.hexagon.ui.components.HexagonBrandEmblem
import com.tanmaydatta.hexagon.ui.components.cleanArtistLabel
import com.tanmaydatta.hexagon.ui.components.formatBytes
import com.tanmaydatta.hexagon.ui.theme.HexagonReplayRankAccent
import com.tanmaydatta.hexagon.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.hexagon.ui.theme.hexagonBackPillColor
import com.tanmaydatta.hexagon.ui.theme.hexagonDividerColor
import com.tanmaydatta.hexagon.ui.theme.glassBorderColor
import com.tanmaydatta.hexagon.ui.theme.isLightScheme

@Composable
fun FoldersScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler {
        if (selectedFolder != null) {
            selectedFolder = null
        } else {
            onBack()
        }
    }

    val groupedFolders = remember(tracks) {
        tracks
            .groupBy { it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } }
            .entries
            .sortedBy { it.key.lowercase() }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("folders_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            HexagonSubScreenHeader(
                title = selectedFolder?.substringAfterLast('/')?.ifBlank { selectedFolder } ?: "Folders",
                subtitle = if (selectedFolder != null) selectedFolder else "${groupedFolders.size} media folders",
                onBack = { if (selectedFolder != null) selectedFolder = null else onBack() },
                backTestTag = "folders_back_btn"
            )

            if (selectedFolder == null) {
                if (groupedFolders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No folders found yet. Tap Scan media from the drawer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    groupedFolders.forEachIndexed { idx, (folder, folderTracks) ->
                                        val totalBytes = folderTracks.sumOf { it.sizeBytes }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedFolder = folder }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = folder.substringAfterLast('/').ifBlank { folder },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${folderTracks.size} items • ${formatBytes(totalBytes)}",
                                                    style = TabularMonoTextStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (idx < groupedFolders.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.hexagonDividerColor(),
                                                modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val folderTracks = remember(tracks, selectedFolder) {
                    tracks.filter {
                        it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } == selectedFolder
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (folderTracks.isNotEmpty()) {
                        item {
                            FilledTonalButton(
                                onClick = { onPlayTrack(folderTracks.first(), folderTracks) },
                                shape = CircleShape,
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play folder (${folderTracks.size})")
                            }
                        }
                    }
                    itemsIndexed(folderTracks, key = { _, it -> it.id }) { index, track ->
                        GroupedTrackRow(
                            track = track,
                            index = index,
                            totalCount = folderTracks.size,
                            isActive = track.id == currentTrackId,
                            onClick = { onPlayTrack(track, folderTracks) },
                            onPlayNext = { onPlayNext(track) },
                            onToggleLike = { onToggleLike(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onSongInfo = { onShowSongInfo(track) }
                        )
                    }
                }
            }
        }
    }
}

private enum class ReplayPeriod(val label: String, val subtitle: String, val windowMs: Long?) {
    WEEKLY("Weekly", "This week", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("Monthly", "This month", 30L * 24L * 60L * 60L * 1000L),
    YEARLY("Yearly", "This year", 365L * 24L * 60L * 60L * 1000L),
    LIFETIME("Lifetime", "All time", null)
}

private data class ReplayHeroCardData(
    val primaryMetric: String,
    val metricLabel: String,
    val footerSubtitle: String,
    val trailingCaption: String,
    val trailingValue: String,
    val gradientStart: Color,
    val gradientEnd: Color
)

/**
 * Exact BitChord Replay Listening Stats Screen (Pages 1 & 6):
 * Atmospheric top wash, 38dp circular `<` back button, 32sp ExtraBold "Replay" header,
 * Weekly/Monthly/Yearly/Lifetime segmented pill bar, dark-gradient HorizontalPager hero cards,
 * "Play your Replay" pill row, numbered Top songs & Top artists, and Page 6 empty state.
 */
@Composable
fun ListeningStatsScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedPeriod by rememberSaveable { mutableStateOf(ReplayPeriod.WEEKLY) }
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val nowMs = remember { System.currentTimeMillis() }

    val periodTracks = remember(tracks, selectedPeriod, nowMs) {
        val window = selectedPeriod.windowMs
        if (window == null) {
            tracks.filter { it.playCount > 0 }
        } else {
            val cutoff = nowMs - window
            val recent = tracks.filter { it.playCount > 0 && (it.lastPlayedAt == 0L || it.lastPlayedAt >= cutoff) }
            recent
        }
    }

    val totalPlays = remember(periodTracks) { periodTracks.sumOf { it.playCount } }
    val estimatedMinutes = remember(periodTracks) {
        val raw = (periodTracks.sumOf { (it.playCount.toLong() * it.durationMs.coerceAtLeast(60_000L)) } / 60_000L).toInt()
        if (totalPlays > 0 && raw == 0) 1 else raw
    }
    val topTracks = remember(periodTracks) {
        periodTracks.sortedByDescending { it.playCount }.take(10)
    }
    val topArtists = remember(periodTracks) {
        periodTracks
            .groupBy { cleanArtistLabel(it) }
            .map { (artist, list) ->
                val mins = (list.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(60_000L) } / 60_000L).toInt().coerceAtLeast(1)
                Triple(artist, list.firstOrNull(), mins)
            }
            .sortedByDescending { it.third }
            .take(8)
    }

    val topTrack = topTracks.firstOrNull()
    val topArtist = topArtists.firstOrNull()

    val heroCards = remember(selectedPeriod, estimatedMinutes, totalPlays, topTrack, topArtist) {
        listOf(
            ReplayHeroCardData(
                primaryMetric = estimatedMinutes.toString(),
                metricLabel = "MINUTES LISTENED",
                footerSubtitle = "$totalPlays plays • ${selectedPeriod.subtitle}",
                trailingCaption = "MEMBER SINCE",
                trailingValue = "12/26",
                gradientStart = Color(0xFF2E3B39),
                gradientEnd = Color(0xFF121414)
            ),
            ReplayHeroCardData(
                primaryMetric = topTrack?.title ?: "No Top Song",
                metricLabel = "TOP SONG",
                footerSubtitle = topTrack?.let { cleanArtistLabel(it) } ?: selectedPeriod.subtitle,
                trailingCaption = "PLAYS",
                trailingValue = "${topTrack?.playCount ?: 0}",
                gradientStart = Color(0xFF263B3D),
                gradientEnd = Color(0xFF101315)
            ),
            ReplayHeroCardData(
                primaryMetric = topArtist?.first ?: "Discovering",
                metricLabel = "TOP ARTIST",
                footerSubtitle = topArtist?.let { "${it.third} min • ${selectedPeriod.subtitle}" } ?: selectedPeriod.subtitle,
                trailingCaption = "RANK",
                trailingValue = "#1",
                gradientStart = Color(0xFF2D273B),
                gradientEnd = Color(0xFF111116)
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { heroCards.size })

    val topWashColor = when {
        topTracks.isEmpty() && isLight -> Color(0xFFA7798A)
        topTracks.isEmpty() && !isLight -> Color(0xFF331F29)
        isLight -> Color(0xFF8EA19F)
        else -> Color(0xFF1B2726)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to topWashColor,
                    0.46f to MaterialTheme.colorScheme.background,
                    1.0f to MaterialTheme.colorScheme.background
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("listening_stats_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HexagonSubScreenHeader(
                title = "Replay",
                subtitle = selectedPeriod.subtitle,
                onBack = onBack,
                backTestTag = "listening_stats_back_btn"
            )

            // Segmented Pill Bar: Weekly | Monthly | Yearly | Lifetime (solid black/white active pill)
            HexagonSegmentedPill(
                options = ReplayPeriod.entries,
                selectedOption = selectedPeriod,
                labelProvider = { it.label },
                onSelect = { selectedPeriod = it },
                darkActivePill = true,
                testTagPrefix = "replay_period",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (topTracks.isEmpty()) {
                // Exact Page 6 Empty State
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Not enough listening yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Play a few more songs ${selectedPeriod.subtitle.lowercase()} to unlock your Replay.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 44.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Page 1 HorizontalPager of dark-gradient hero cards (with peeking next card)
                    item(key = "replay_pager") {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(start = 16.dp, end = 48.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { pageIndex ->
                            ReplayHeroCard(data = heroCards[pageIndex])
                        }
                    }

                    // Page 1 "Play your Replay" full-width pill row
                    item(key = "play_your_replay_btn") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.hexagonBackPillColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    topTracks.firstOrNull()?.let { onPlayTrack(it, topTracks) }
                                }
                                .testTag("replay_play_all_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Play your Replay",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Page 1 "Top songs" ranked list
                    item(key = "replay_top_songs_header") {
                        Text(
                            text = "Top songs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                    itemsIndexed(topTracks, key = { _, it -> "top_song_${it.id}" }) { index, track ->
                        val mins = ((track.playCount.toLong() * track.durationMs.coerceAtLeast(60_000L)) / 60_000L)
                            .toInt()
                            .coerceAtLeast(1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(track, topTracks) }
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = TabularMonoTextStyle.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                                color = HexagonReplayRankAccent,
                                modifier = Modifier.width(24.dp)
                            )
                            TrackArtwork(
                                track = track,
                                cornerRadius = 8.dp,
                                decodeSizePx = 128,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cleanArtistLabel(track)} • $mins min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Page 1 "Top artists" ranked list
                    if (topArtists.isNotEmpty()) {
                        item(key = "replay_top_artists_header") {
                            Text(
                                text = "Top artists",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp)
                            )
                        }
                        itemsIndexed(topArtists, key = { _, it -> "top_artist_${it.first}" }) { index, (artist, sampleTrack, mins) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sampleTrack?.let { onPlayTrack(it, topTracks) }
                                    }
                                    .padding(horizontal = 18.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = TabularMonoTextStyle.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = HexagonReplayRankAccent,
                                    modifier = Modifier.width(24.dp)
                                )
                                if (sampleTrack != null) {
                                    TrackArtwork(
                                        track = sampleTrack,
                                        cornerRadius = 23.dp,
                                        decodeSizePx = 128,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = artist.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$mins min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
private fun ReplayHeroCard(data: ReplayHeroCardData) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = data.gradientEnd,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(214.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(data.gradientStart, data.gradientEnd)
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "YOUR LISTENING EXPERIENCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontSize = 10.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    HexagonBrandEmblem(
                        size = 24.dp,
                        tint = Color.White
                    )
                }

                Column {
                    Text(
                        text = data.primaryMetric,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = data.metricLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.0.sp,
                            fontSize = 10.sp
                        ),
                        color = Color.White.copy(alpha = 0.70f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HEXAGON LISTENER",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = data.footerSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = data.trailingCaption,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.8.sp),
                            color = Color.White.copy(alpha = 0.58f)
                        )
                        Text(
                            text = data.trailingValue,
                            style = TabularMonoTextStyle.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private data class ReplayStorySlide(
    val id: String,
    val eyebrow: String,
    val headline: String,
    val highlightValue: String,
    val caption: String,
    val footerBadge: String,
    val gradientTop: Color,
    val gradientBottom: Color,
    val accentColor: Color,
    val featuredTrack: MediaTrack? = null,
    val peakHour24: Int? = null
)

/**
 * Full-screen swipeable animated Replay Story Deck with segmented top progress bars,
 * tap-left/right navigation, Peak Listening Hour clock, and working Share (`↑`)
 * Bitmap -> PNG -> FileProvider -> Intent.ACTION_SEND export.
 */
@Composable
fun ReplayStoryDeckScreen(
    tracks: List<MediaTrack>,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onClose: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val playedTracks = remember(tracks) { tracks.filter { it.playCount > 0 } }
    val totalPlays = remember(playedTracks) { playedTracks.sumOf { it.playCount } }
    val totalMinutes = remember(playedTracks) {
        val raw = (playedTracks.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(60_000L) } / 60_000L).toInt()
        if (totalPlays > 0 && raw == 0) 1 else raw
    }
    val topTracks = remember(playedTracks, tracks) {
        playedTracks.sortedByDescending { it.playCount }.ifEmpty { tracks }.take(10)
    }
    val topTrack = topTracks.firstOrNull()
    val topArtistEntry = remember(playedTracks, tracks) {
        (playedTracks.ifEmpty { tracks })
            .groupBy { cleanArtistLabel(it) }
            .map { (artist, list) ->
                val plays = list.sumOf { it.playCount }.coerceAtLeast(list.size)
                Triple(artist, list.firstOrNull(), plays)
            }
            .maxByOrNull { it.third }
    }
    val peakHour24 = remember(playedTracks) {
        val hourCounts = IntArray(24)
        val cal = Calendar.getInstance()
        playedTracks.forEach { t ->
            if (t.lastPlayedAt > 0L) {
                cal.timeInMillis = t.lastPlayedAt
                hourCounts[cal.get(Calendar.HOUR_OF_DAY)] += t.playCount.coerceAtLeast(1)
            }
        }
        val maxIdx = hourCounts.indices.maxByOrNull { hourCounts[it] } ?: 21
        if (hourCounts[maxIdx] > 0) maxIdx else Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
    val peakPersona = remember(peakHour24) {
        when (peakHour24) {
            in 5..10 -> "Early Bird Listener"
            in 11..16 -> "Daytime Groover"
            in 17..20 -> "Golden Hour Listener"
            else -> "Night Owl Listener"
        }
    }
    val peakHourLabel = remember(peakHour24) {
        val h12 = when {
            peakHour24 == 0 -> 12
            peakHour24 > 12 -> peakHour24 - 12
            else -> peakHour24
        }
        val amPm = if (peakHour24 < 12) "AM" else "PM"
        "$h12:00 $amPm"
    }

    val slides = remember(totalPlays, totalMinutes, topTrack, topArtistEntry, peakHour24, peakPersona, peakHourLabel, tracks.size) {
        listOf(
            ReplayStorySlide(
                id = "experience",
                eyebrow = "YOUR LISTENING EXPERIENCE",
                headline = if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "$totalMinutes min",
                highlightValue = "$totalPlays total plays across ${tracks.size} local tracks",
                caption = "100% private on-device listening analytics — never leaves your phone.",
                footerBadge = "HEXAGON REPLAY",
                gradientTop = Color(0xFF1A3A36),
                gradientBottom = Color(0xFF0A0F10),
                accentColor = Color(0xFF30D158)
            ),
            ReplayStorySlide(
                id = "peak_clock",
                eyebrow = "PEAK LISTENING HOUR",
                headline = peakPersona,
                highlightValue = "Most active around $peakHourLabel",
                caption = "Your local listening rhythm peaks when the sound hits just right.",
                footerBadge = "SOUND CLOCK",
                gradientTop = Color(0xFF1B2440),
                gradientBottom = Color(0xFF0B0E18),
                accentColor = Color(0xFF60A5FA),
                peakHour24 = peakHour24
            ),
            ReplayStorySlide(
                id = "top_song",
                eyebrow = "TOP SONG",
                headline = topTrack?.title ?: "Start Listening",
                highlightValue = topTrack?.let { "${cleanArtistLabel(it)} • ${it.playCount} plays" }
                    ?: "Play songs in Hexagon to crown your #1 track",
                caption = "The single track you kept coming back to.",
                footerBadge = "#1 MOST REPLAYED",
                gradientTop = Color(0xFF2B223C),
                gradientBottom = Color(0xFF0E0B14),
                accentColor = Color(0xFFC084FC),
                featuredTrack = topTrack
            ),
            ReplayStorySlide(
                id = "top_artist",
                eyebrow = "TOP ARTIST",
                headline = topArtistEntry?.first ?: "Discovering",
                highlightValue = topArtistEntry?.let { "${it.third} spins in your vault" }
                    ?: "Build your library to reveal your top artist",
                caption = "Defining the soundtrack of your offline vault.",
                footerBadge = "ARTIST SPOTLIGHT",
                gradientTop = Color(0xFF3A241E),
                gradientBottom = Color(0xFF120C0A),
                accentColor = Color(0xFFFB923C),
                featuredTrack = topArtistEntry?.second
            ),
            ReplayStorySlide(
                id = "badge",
                eyebrow = "HEXAGON LISTENER BADGE",
                headline = "Lossless Vault Curator",
                highlightValue = "${tracks.size} Tracks • $totalMinutes Min • $totalPlays Plays",
                caption = "Offline-first. Zero accounts. Pure audio & video craft.",
                footerBadge = "HEXAGON BY TANMAY DATTA",
                gradientTop = Color(0xFF102A22),
                gradientBottom = Color(0xFF070A09),
                accentColor = Color(0xFF30D158)
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    var isSharing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("replay_story_deck_screen")
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val slide = slides[pageIndex]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(slide.gradientTop, slide.gradientBottom)
                        )
                    )
                    .pointerInput(pageIndex, slides.size) {
                        detectTapGestures { offset ->
                            if (offset.x < size.width * 0.30f && pageIndex > 0) {
                                scope.launch { pagerState.animateScrollToPage(pageIndex - 1) }
                            } else if (offset.x > size.width * 0.70f && pageIndex < slides.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pageIndex + 1) }
                            }
                        }
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 64.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = slide.eyebrow,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.8.sp,
                            fontSize = 11.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = slide.accentColor,
                        textAlign = TextAlign.Center
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (slide.peakHour24 != null) {
                            PeakListeningHourClock(
                                peakHour24 = slide.peakHour24,
                                accentColor = slide.accentColor
                            )
                        } else if (slide.featuredTrack != null) {
                            TrackArtwork(
                                track = slide.featuredTrack,
                                cornerRadius = if (slide.id == "top_artist") 90.dp else 24.dp,
                                decodeSizePx = 512,
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(if (slide.id == "top_artist") CircleShape else RoundedCornerShape(24.dp))
                                    .clickable {
                                        onPlayTrack(slide.featuredTrack, topTracks)
                                    }
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = slide.accentColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, slide.accentColor.copy(alpha = 0.45f)),
                                modifier = Modifier.size(116.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HexagonBrandEmblem(
                                        size = 64.dp,
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = slide.headline,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 34.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = slide.highlightValue,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = slide.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HexagonBrandEmblem(size = 16.dp, tint = Color.White)
                            Text(
                                text = slide.footerBadge,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Top Segmented Story Progress Bars + Share & Close Buttons
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                slides.indices.forEach { idx ->
                    val targetFill = when {
                        idx <= pagerState.currentPage -> 1f
                        else -> 0f
                    }
                    val fill by animateFloatAsState(
                        targetValue = targetFill,
                        animationSpec = tween(260),
                        label = "story_bar_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HexagonBrandEmblem(size = 22.dp, tint = Color.White)
                    Text(
                        text = "Hexagon Replay",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = {
                            if (!isSharing) {
                                isSharing = true
                                val currentSlide = slides[pagerState.currentPage]
                                scope.launch {
                                    val result = shareReplayStoryCard(context, currentSlide)
                                    isSharing = false
                                    if (!result) {
                                        onShowMessage("Unable to share Replay card.")
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("replay_story_share_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = "Share Replay card",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("replay_story_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Replay story",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeakListeningHourClock(
    peakHour24: Int,
    accentColor: Color
) {
    val angleDeg = ((peakHour24 % 12) * 30f) - 90f
    Box(
        modifier = Modifier.size(154.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.44f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = r,
                center = center,
                style = Stroke(width = 6f)
            )
            // 12 dial ticks
            for (i in 0 until 12) {
                val rad = Math.toRadians((i * 30.0) - 90.0)
                val inner = r * 0.84f
                val outer = r * 0.96f
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(center.x + (inner * kotlin.math.cos(rad)).toFloat(), center.y + (inner * kotlin.math.sin(rad)).toFloat()),
                    end = Offset(center.x + (outer * kotlin.math.cos(rad)).toFloat(), center.y + (outer * kotlin.math.sin(rad)).toFloat()),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            // Active peak hand
            val peakRad = Math.toRadians(angleDeg.toDouble())
            val tip = Offset(
                center.x + (r * 0.68f * kotlin.math.cos(peakRad)).toFloat(),
                center.y + (r * 0.68f * kotlin.math.sin(peakRad)).toFloat()
            )
            drawLine(
                color = accentColor,
                start = center,
                end = tip,
                strokeWidth = 9f,
                cap = StrokeCap.Round
            )
            drawCircle(color = accentColor, radius = 10f, center = center)
        }
    }
}

private suspend fun shareReplayStoryCard(
    context: Context,
    slide: ReplayStorySlide
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)

        // Rich vertical gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                slide.gradientTop.toArgb(),
                slide.gradientBottom.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle Hexagon geometric watermark ring
        val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slide.accentColor.toArgb()
            alpha = 46
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val cx = width / 2f
        val cy = height * 0.34f
        val hr = 185f
        val hexPath = android.graphics.Path()
        for (i in 0 until 6) {
            val angle = Math.toRadians((60.0 * i) - 30.0)
            val x = cx + (hr * kotlin.math.cos(angle)).toFloat()
            val y = cy + (hr * kotlin.math.sin(angle)).toFloat()
            if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
        }
        hexPath.close()
        canvas.drawPath(hexPath, hexPaint)

        // Eyebrow
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slide.accentColor.toArgb()
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(slide.eyebrow, cx, 260f, eyebrowPaint)

        // Headline
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 92f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headlineText = if (slide.headline.length > 22) slide.headline.take(21) + "…" else slide.headline
        canvas.drawText(headlineText, cx, height * 0.54f, headlinePaint)

        // Highlight value
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(230, 255, 255, 255)
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val highlightText = if (slide.highlightValue.length > 38) slide.highlightValue.take(37) + "…" else slide.highlightValue
        canvas.drawText(highlightText, cx, height * 0.61f, highlightPaint)

        // Caption
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(175, 255, 255, 255)
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(slide.caption.take(54), cx, height * 0.68f, captionPaint)

        // Footer pill
        val pillRect = RectF(cx - 280f, height - 260f, cx + 280f, height - 170f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(32, 255, 255, 255)
        }
        canvas.drawRoundRect(pillRect, 45f, 45f, pillPaint)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(slide.footerBadge, cx, height - 204f, footerPaint)

        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val outFile = File(shareDir, "hexagon_replay.png")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "My Hexagon Replay — ${slide.headline}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Hexagon Replay").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
        true
    }.getOrDefault(false)
}
