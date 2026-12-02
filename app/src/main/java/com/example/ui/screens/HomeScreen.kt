package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaSource
import com.example.data.model.MediaTrack
import com.example.ui.components.BitChordGlassIconPill
import com.example.ui.components.SectionHeaderWithPlayAll
import com.example.ui.components.TrackArtwork
import com.example.ui.components.ZeroPlayBrandBadge
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.groupedTrackItems
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassSurfaceColor

@Composable
fun HomeScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    activeDownloadsCount: Int = 0,
    hasAvailableUpdate: Boolean = false,
    onOpenDownloadsQueue: () -> Unit = {},
    onOpenAutoUpdate: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenDownloader: () -> Unit = {},
    onRescanMedia: () -> Unit = {},
    onOpenCodecDiagnostics: () -> Unit = {},
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val quickResumeTracks = remember(tracks) {
        tracks.sortedByDescending { it.playCount }.take(6)
    }
    val recentlyPlayedTracks = remember(tracks) {
        tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(10)
            .ifEmpty { tracks.take(10) }
    }
    val downloadedAndConverted = remember(tracks) {
        tracks.filter {
            it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED
        }
    }
    val downloadedPreview = remember(downloadedAndConverted) {
        downloadedAndConverted.take(8)
    }
    val localTracks = remember(tracks) {
        tracks.filter {
            it.source != MediaSource.DOWNLOADED && it.source != MediaSource.EXPORTED
        }
    }
    val localPreview = remember(localTracks) {
        localTracks.take(12)
    }

    if (tracks.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen")
        ) {
            BitChordHomeHeader(
                activeDownloadsCount = activeDownloadsCount,
                hasAvailableUpdate = hasAvailableUpdate,
                onOpenDrawer = onOpenDrawer,
                onLogoClick = onLogoClick,
                onOpenDownloadsQueue = onOpenDownloadsQueue,
                onOpenAutoUpdate = onOpenAutoUpdate,
                onOpenSettings = onOpenSettings
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyHomeWorkspaceCard(
                    onOpenDownloader = onOpenDownloader,
                    onRescanMedia = onRescanMedia,
                    onOpenCodecDiagnostics = onOpenCodecDiagnostics
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item(key = "home_header", contentType = "header") {
                BitChordHomeHeader(
                    activeDownloadsCount = activeDownloadsCount,
                    hasAvailableUpdate = hasAvailableUpdate,
                    onOpenDrawer = onOpenDrawer,
                    onLogoClick = onLogoClick,
                    onOpenDownloadsQueue = onOpenDownloadsQueue,
                    onOpenAutoUpdate = onOpenAutoUpdate,
                    onOpenSettings = onOpenSettings
                )
            }

            // Quick Resume 2-Column Compact BitChord Grid
            if (quickResumeTracks.isNotEmpty()) {
                item(key = "quick_resume_header", contentType = "section_header") {
                    Text(
                        text = "QUICK RESUME",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                item(key = "quick_resume_grid", contentType = "quick_resume_grid") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickResumeTracks.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { track ->
                                    QuickResumeGlassTile(
                                        track = track,
                                        isActive = track.id == currentTrackId,
                                        onClick = { onPlayTrack(track, quickResumeTracks) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Recently Played Horizontal BitChord Carousel (16.dp rounded square cards)
            if (recentlyPlayedTracks.isNotEmpty()) {
                item(key = "recently_played_header", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "RECENTLY PLAYED",
                        onPlayAll = {
                            recentlyPlayedTracks.firstOrNull()?.let { onPlayTrack(it, recentlyPlayedTracks) }
                        }
                    )
                }
                item(key = "recently_played_carousel", contentType = "carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = recentlyPlayedTracks,
                            key = { "recent_${it.id}" }
                        ) { track ->
                            BitChordCarouselCard(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, recentlyPlayedTracks) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Downloaded & Converted Section
            if (downloadedPreview.isNotEmpty()) {
                item(key = "header_downloads", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "DOWNLOADED & CONVERTED",
                        onPlayAll = {
                            downloadedAndConverted.firstOrNull()?.let { onPlayTrack(it, downloadedAndConverted) }
                        }
                    )
                }
                groupedTrackItems(
                    tracks = downloadedPreview,
                    queueContext = downloadedAndConverted,
                    currentTrackId = currentTrackId,
                    keyPrefix = "home_dl",
                    onPlayTrack = onPlayTrack,
                    onPlayNext = onPlayNext,
                    onAddToPlaylist = onAddToPlaylist,
                    onToggleLike = onToggleLike,
                    onConvertOrExtract = onConvertOrExtract,
                    onShowSongInfo = onShowSongInfo
                )
                item(key = "spacer_downloads", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Device Media Section
            if (localPreview.isNotEmpty()) {
                item(key = "header_device", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "DEVICE MEDIA",
                        onPlayAll = {
                            localTracks.firstOrNull()?.let { onPlayTrack(it, localTracks) }
                        }
                    )
                }
                groupedTrackItems(
                    tracks = localPreview,
                    queueContext = localTracks,
                    currentTrackId = currentTrackId,
                    keyPrefix = "home_local",
                    onPlayTrack = onPlayTrack,
                    onPlayNext = onPlayNext,
                    onAddToPlaylist = onAddToPlaylist,
                    onToggleLike = onToggleLike,
                    onConvertOrExtract = onConvertOrExtract,
                    onShowSongInfo = onShowSongInfo
                )
            }
        }
    }
}

@Composable
private fun BitChordHomeHeader(
    activeDownloadsCount: Int,
    hasAvailableUpdate: Boolean,
    onOpenDrawer: () -> Unit,
    onLogoClick: () -> Unit,
    onOpenDownloadsQueue: () -> Unit,
    onOpenAutoUpdate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BitChordGlassIconPill(
            icon = Icons.Rounded.Menu,
            contentDescription = "Open navigation menu",
            onClick = onOpenDrawer,
            modifier = Modifier.testTag("home_drawer_btn")
        )
        Spacer(modifier = Modifier.width(8.dp))
        ZeroPlayBrandBadge(
            size = 36.dp,
            onClick = onLogoClick,
            modifier = Modifier.testTag("home_zeroplay_logo")
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.nav_home),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BitChordGlassIconPill(
            icon = Icons.Rounded.Download,
            contentDescription = stringResource(R.string.action_downloads_queue),
            onClick = onOpenDownloadsQueue,
            badgeCount = activeDownloadsCount,
            modifier = Modifier.testTag("home_downloads_queue_btn")
        )
        Spacer(modifier = Modifier.width(2.dp))
        BitChordGlassIconPill(
            icon = Icons.Rounded.SystemUpdateAlt,
            contentDescription = stringResource(R.string.action_updates),
            onClick = onOpenAutoUpdate,
            showBadgeDot = hasAvailableUpdate,
            modifier = Modifier.testTag("home_updates_btn")
        )
        Spacer(modifier = Modifier.width(2.dp))
        BitChordGlassIconPill(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.action_settings),
            onClick = onOpenSettings,
            modifier = Modifier.testTag("home_settings_btn")
        )
    }
}

@Composable
private fun QuickResumeGlassTile(
    track: MediaTrack,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("quick_resume_${track.id}"),
        shape = shape,
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.glassSurfaceColor(0.76f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.glassBorderColor()
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                TrackArtwork(
                    track = track,
                    cornerRadius = 10.dp,
                    decodeSizePx = 144,
                    modifier = Modifier.size(46.dp)
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.48f)),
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
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cleanArtistLabel(track),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BitChordCarouselCard(
    track: MediaTrack,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("carousel_track_${track.id}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            TrackArtwork(
                track = track,
                cornerRadius = 16.dp,
                decodeSizePx = 320,
                modifier = Modifier.size(142.dp)
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = cleanArtistLabel(track),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyHomeWorkspaceCard(
    onOpenDownloader: () -> Unit,
    onRescanMedia: () -> Unit,
    onOpenCodecDiagnostics: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_empty_state"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.84f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
        shadowElevation = if (isLight) 8.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.08f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ZeroPlayBrandBadge(size = 64.dp)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Your Sound, Zero Clutter",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Download media with yt-dlp & NewPipe, convert AV1/FLAC/AVIF locally, or scan device audio and video — completely private with no account required.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onOpenDownloader,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("home_empty_download_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download from URL",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onRescanMedia,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_empty_scan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan Media",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenCodecDiagnostics,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_empty_codecs_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperBoard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Codecs",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
