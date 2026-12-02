/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Replay listening stats & dark-gradient hero cards adapted from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import com.example.data.model.MediaTrack
import com.example.ui.components.BitChordSegmentedPill
import com.example.ui.components.BitChordSubScreenHeader
import com.example.ui.components.GroupedTrackRow
import com.example.ui.components.TrackArtwork
import com.example.ui.components.ZeroPlayWaveEmblem
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.formatBytes
import com.example.ui.theme.BitChordReplayRankAccent
import com.example.ui.theme.TabularMonoTextStyle
import com.example.ui.theme.bitChordBackPillColor
import com.example.ui.theme.bitChordDividerColor
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.isLightScheme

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
            BitChordSubScreenHeader(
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
                                                color = MaterialTheme.colorScheme.bitChordDividerColor(),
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
            BitChordSubScreenHeader(
                title = "Replay",
                subtitle = selectedPeriod.subtitle,
                onBack = onBack,
                backTestTag = "listening_stats_back_btn"
            )

            // Segmented Pill Bar: Weekly | Monthly | Yearly | Lifetime (solid black/white active pill)
            BitChordSegmentedPill(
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
                            color = MaterialTheme.colorScheme.bitChordBackPillColor(),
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
                                color = BitChordReplayRankAccent,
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
                                    color = BitChordReplayRankAccent,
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
                    ZeroPlayWaveEmblem(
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
                            text = "ZERO PLAY LISTENER",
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
