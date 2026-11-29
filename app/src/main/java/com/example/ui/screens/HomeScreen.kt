package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaSource
import com.example.data.model.MediaTrack
import com.example.ui.EchoTopSheetType
import com.example.ui.components.EchoTopBar
import com.example.ui.components.SectionHeaderWithPlayAll
import com.example.ui.components.groupedTrackItems

@Composable
fun HomeScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onTopBarAction: (EchoTopSheetType) -> Unit,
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
    val downloadedAndExported = remember(tracks) {
        tracks.filter {
            it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED
        }
    }
    val downloadedPreview = remember(downloadedAndExported) {
        downloadedAndExported.take(8)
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
            EchoTopBar(
                title = stringResource(R.string.app_name),
                onActionClick = onTopBarAction,
                onLogoClick = onLogoClick,
                onMenuClick = onOpenDrawer,
                showActions = false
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
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "home_topbar", contentType = "topbar") {
                EchoTopBar(
                    title = stringResource(R.string.app_name),
                    onActionClick = onTopBarAction,
                    onLogoClick = onLogoClick,
                    onMenuClick = onOpenDrawer,
                    showActions = false
                )
            }

            if (downloadedPreview.isNotEmpty()) {
                item(key = "header_downloads", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "DOWNLOADS & EXPORTS",
                        onPlayAll = {
                            downloadedAndExported.firstOrNull()?.let { onPlayTrack(it, downloadedAndExported) }
                        }
                    )
                }
                groupedTrackItems(
                    tracks = downloadedPreview,
                    queueContext = downloadedAndExported,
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
private fun EmptyHomeWorkspaceCard(
    onOpenDownloader: () -> Unit,
    onRescanMedia: () -> Unit,
    onOpenCodecDiagnostics: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val cardColor = if (isLight) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_empty_state"),
        shape = RoundedCornerShape(32.dp),
        color = cardColor,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isLight) 0.72f else 0.45f)
        ),
        shadowElevation = if (isLight) 6.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Soft peach circular icon badge
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isLight) 0.78f else 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Clean Slate, Zero Clutter",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Download videos & audio at multi-connection speed or scan local files on your device. Only your own media appears here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Full-width dark espresso primary pill button
            Button(
                onClick = onOpenDownloader,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface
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
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Side-by-side Scan Media (soft blush fill) & Codecs (subtle outlined pill)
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
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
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
