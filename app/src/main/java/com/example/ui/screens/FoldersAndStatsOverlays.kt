/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Replay dark-gradient stats pager inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaTrack
import com.example.ui.components.BitChordGlassIconPill
import com.example.ui.components.GroupedTrackRow
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.formatBytes
import com.example.ui.components.groupedCardShape
import com.example.ui.theme.LocalReduceDynamicBlur
import com.example.ui.theme.TabularMonoTextStyle
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassSurfaceColor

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
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    BackHandler {
        if (selectedFolder != null) selectedFolder = null else onBack()
    }

    val groupedFolders = remember(tracks) {
        tracks.groupBy { it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitChordGlassIconPill(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = { if (selectedFolder != null) selectedFolder = null else onBack() },
                    modifier = Modifier.testTag("folders_back_btn")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedFolder?.substringAfterLast('/')?.ifBlank { selectedFolder } ?: "Folders",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedFolder != null) selectedFolder!! else "${groupedFolders.size} media folders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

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
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(groupedFolders, key = { it.key }) { (folder, folderTracks) ->
                            val totalBytes = folderTracks.sumOf { it.sizeBytes }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedFolder = folder }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.substringAfterLast('/').ifBlank { folder },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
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

private enum class ReplayPeriod(val label: String, val windowMs: Long?) {
    WEEKLY("Weekly", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("Monthly", 30L * 24L * 60L * 60L * 1000L),
    YEARLY("Yearly", 365L * 24L * 60L * 60L * 1000L),
    LIFETIME("Lifetime", null)
}

private data class ReplayHeroCardData(
    val eyebrow: String,
    val metricValue: String,
    val metricUnit: String,
    val caption: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val highlightTrack: MediaTrack? = null
)

/**
 * BitChord-inspired Replay listening stats view with Weekly / Monthly / Yearly / Lifetime
 * segmented tabs, a HorizontalPager of dark-gradient hero cards, tabular counters, and Room Top Songs & Artists.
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

    var selectedPeriod by rememberSaveable { mutableStateOf(ReplayPeriod.LIFETIME) }
    val reduceBlur = LocalReduceDynamicBlur.current
    val nowMs = remember { System.currentTimeMillis() }

    val periodTracks = remember(tracks, selectedPeriod, nowMs) {
        val window = selectedPeriod.windowMs
        if (window == null) {
            tracks
        } else {
            val cutoff = nowMs - window
            val recent = tracks.filter { it.playCount > 0 && it.lastPlayedAt >= cutoff }
            recent.ifEmpty { tracks.filter { it.playCount > 0 } }
        }
    }

    val totalPlays = remember(periodTracks) { periodTracks.sumOf { it.playCount } }
    val likedCount = remember(tracks) { tracks.count { it.isLiked } }
    val estimatedMinutes = remember(periodTracks) {
        (periodTracks.sumOf { (it.playCount.toLong() * it.durationMs.coerceAtLeast(0L)) } / 60_000L).toInt()
    }
    val topTracks = remember(periodTracks) {
        periodTracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(10)
    }
    val topArtists = remember(periodTracks) {
        periodTracks
            .filter { it.playCount > 0 }
            .groupBy { cleanArtistLabel(it) }
            .map { (artist, list) ->
                Triple(
                    artist,
                    list.sumOf { it.playCount },
                    (list.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(0L) } / 60_000L).toInt()
                )
            }
            .sortedByDescending { it.second }
            .take(6)
    }

    val topTrack = topTracks.firstOrNull()
    val topArtist = topArtists.firstOrNull()

    val heroCards = remember(selectedPeriod, estimatedMinutes, totalPlays, likedCount, topTrack, topArtist, tracks.size) {
        listOf(
            ReplayHeroCardData(
                eyebrow = "${selectedPeriod.label.uppercase()} REPLAY • TIME LISTENED",
                metricValue = estimatedMinutes.toString(),
                metricUnit = if (estimatedMinutes == 1) "minute" else "minutes",
                caption = "$totalPlays total plays across ${tracks.size} library tracks",
                icon = Icons.Rounded.Timer,
                gradientStart = Color(0xFF2B1020),
                gradientEnd = Color(0xFF0E0E14)
            ),
            ReplayHeroCardData(
                eyebrow = "${selectedPeriod.label.uppercase()} • TOP TRACK",
                metricValue = topTrack?.title ?: "No plays yet",
                metricUnit = topTrack?.let { "${it.playCount} plays • ${cleanArtistLabel(it)}" } ?: "Play songs to unlock",
                caption = "Your most replayed local & downloaded track",
                icon = Icons.Rounded.Headphones,
                gradientStart = Color(0xFF17183B),
                gradientEnd = Color(0xFF0B0C14),
                highlightTrack = topTrack
            ),
            ReplayHeroCardData(
                eyebrow = "${selectedPeriod.label.uppercase()} • TOP ARTIST",
                metricValue = topArtist?.first ?: "Discovering",
                metricUnit = topArtist?.let { "${it.second} plays • ${it.third} min" } ?: "$likedCount liked tracks saved",
                caption = "Most listened artist in your Zero Play vault",
                icon = Icons.Rounded.Person,
                gradientStart = Color(0xFF0D2824),
                gradientEnd = Color(0xFF0A0D10)
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { heroCards.size })

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("listening_stats_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar with Circular Glass Back Button & Replay Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitChordGlassIconPill(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("listening_stats_back_btn")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Replay",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Local listening insights",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Segmented Pill Tabs: Weekly | Monthly | Yearly | Lifetime
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.glassSurfaceColor(0.80f, reduceBlur),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReplayPeriod.entries.forEach { period ->
                        val selected = selectedPeriod == period
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { selectedPeriod = period }
                                .testTag("replay_period_${period.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dark-Gradient Hero Replay HorizontalPager
                item(key = "replay_pager") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { pageIndex ->
                            val card = heroCards[pageIndex]
                            ReplayHeroCard(
                                data = card,
                                onPlayHighlight = { track -> onPlayTrack(track, topTracks.ifEmpty { listOf(track) }) }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(heroCards.size) { idx ->
                                val active = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                )
                            }
                        }
                    }
                }

                // Compact Tabular Metrics Strip
                item(key = "replay_metrics_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            icon = Icons.Rounded.Headphones,
                            label = "Plays",
                            value = totalPlays.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            icon = Icons.Rounded.Timer,
                            label = "Minutes",
                            value = estimatedMinutes.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            icon = Icons.Rounded.Favorite,
                            label = "Liked",
                            value = likedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Top Artists Grouped List
                if (topArtists.isNotEmpty()) {
                    item(key = "replay_top_artists_header") {
                        Text(
                            text = "Top Artists",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                    }
                    item(key = "replay_top_artists_group") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            topArtists.forEachIndexed { idx, (artist, plays, mins) ->
                                Surface(
                                    shape = groupedCardShape(idx, topArtists.size),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = TabularMonoTextStyle.copy(fontSize = 14.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(26.dp)
                                        )
                                        Text(
                                            text = artist,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$plays plays • ${mins}m",
                                            style = TabularMonoTextStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Songs Ranked List
                item(key = "replay_top_songs_header") {
                    Text(
                        text = "Top Songs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                    )
                }

                if (topTracks.isEmpty()) {
                    item(key = "replay_empty") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Start playing songs from your library to unlock your Replay highlights.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(topTracks, key = { _, it -> it.id }) { index, track ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            GroupedTrackRow(
                                track = track,
                                index = index,
                                totalCount = topTracks.size,
                                isActive = track.id == currentTrackId,
                                leadingRank = index + 1,
                                subtitleOverride = "${cleanArtistLabel(track)} • ${track.playCount} plays",
                                onClick = { onPlayTrack(track, topTracks) },
                                onSongInfo = { onShowSongInfo(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayHeroCard(
    data: ReplayHeroCardData,
    onPlayHighlight: (MediaTrack) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = data.gradientEnd,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (data.highlightTrack != null) {
                    Modifier.clickable { onPlayHighlight(data.highlightTrack) }
                } else {
                    Modifier
                }
            )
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
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = data.icon,
                            contentDescription = null,
                            tint = Color(0xFFFF4D6D),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = data.eyebrow,
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = data.metricValue,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = data.metricUnit,
                        style = TabularMonoTextStyle.copy(fontSize = 13.sp),
                        color = Color(0xFFFF758F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = data.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (data.highlightTrack != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    TrackArtwork(
                        track = data.highlightTrack,
                        cornerRadius = 16.dp,
                        decodeSizePx = 220,
                        modifier = Modifier.size(92.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
