package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaTrack
import com.example.ui.components.BitChordGlassIconPill
import com.example.ui.components.ZeroPlayBrandBadge
import com.example.ui.components.groupedTrackItems
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassSurfaceColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    searchQuery: String,
    matchingTracks: List<MediaTrack>,
    currentTrackId: String?,
    onSearchQueryChange: (String) -> Unit,
    onOpenDownloaderSheet: (String) -> Unit,
    onOpenCodecDiagnostics: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val trimmedQuery = searchQuery.trim()
    val isUrlInput = trimmedQuery.startsWith("http://", ignoreCase = true) ||
        trimmedQuery.startsWith("https://", ignoreCase = true)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("search_screen"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Large BitChord Search Header
        item(key = "search_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenDrawer != null) {
                    BitChordGlassIconPill(
                        icon = Icons.Rounded.Menu,
                        contentDescription = "Open navigation menu",
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("search_drawer_menu_btn")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                ZeroPlayBrandBadge(
                    size = 34.dp,
                    onClick = onLogoClick,
                    modifier = Modifier.testTag("search_zero_play_logo")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.nav_search),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                // Clipboard URL Paste Pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.glassSurfaceColor(0.8f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                            if (clip.isNotBlank()) {
                                onSearchQueryChange(clip)
                                if (clip.startsWith("http://", true) || clip.startsWith("https://", true)) {
                                    onOpenDownloaderSheet(clip)
                                }
                            }
                        }
                        .testTag("search_paste_url_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste URL",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Paste URL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Floating Liquid-Glass Search Bar
        item(key = "search_bar", contentType = "search_bar") {
            val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.glassSurfaceColor(0.84f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
                shadowElevation = if (isLight) 4.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (isUrlInput) {
                                        onOpenDownloaderSheet(trimmedQuery)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_url_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { onOpenDownloaderSheet(trimmedQuery) },
                        modifier = Modifier.testTag("search_globe_download_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = stringResource(R.string.action_download),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Instant yt-dlp URL Extraction Strip when URL is pasted/typed
            if (isUrlInput) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onOpenDownloaderSheet(trimmedQuery) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("url_detected_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download / Extract via yt-dlp & NewPipe", fontWeight = FontWeight.Bold)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("MP3 320k", "M4A 256k", "FLAC", "OPUS", "MP4 / MKV").forEach { fmt ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.glassSurfaceColor(0.82f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onOpenDownloaderSheet(trimmedQuery) }
                                ) {
                                    Text(
                                        text = fmt,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // BitChord 2-column vibrant tilted-artwork discovery cards when query is blank
        if (trimmedQuery.isEmpty()) {
            item(key = "search_browse_header", contentType = "section_header") {
                Text(
                    text = "BROWSE & QUICK EXTRACT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                )
            }
            item(key = "search_browse_grid", contentType = "gradient_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BitChordGradientTile(
                            title = "Lossless FLAC",
                            subtitle = "Filter Hi-Res",
                            icon = Icons.Rounded.HighQuality,
                            startColor = Color(0xFFEC4899),
                            endColor = Color(0xFF831843),
                            onClick = { onSearchQueryChange("flac") },
                            modifier = Modifier.weight(1f)
                        )
                        BitChordGradientTile(
                            title = "URL Download",
                            subtitle = "YouTube • SoundCloud",
                            icon = Icons.Rounded.Download,
                            startColor = Color(0xFFFF3B5C),
                            endColor = Color(0xFF9F1239),
                            onClick = { onOpenDownloaderSheet("") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BitChordGradientTile(
                            title = "Videos & Clips",
                            subtitle = "MP4 • MKV • AV1",
                            icon = Icons.Rounded.Videocam,
                            startColor = Color(0xFF6366F1),
                            endColor = Color(0xFF312E81),
                            onClick = { onSearchQueryChange("mp4") },
                            modifier = Modifier.weight(1f)
                        )
                        BitChordGradientTile(
                            title = "Audio Tracks",
                            subtitle = "MP3 • Opus • M4A",
                            icon = Icons.Rounded.AudioFile,
                            startColor = Color(0xFF0EA5E9),
                            endColor = Color(0xFF0C4A6E),
                            onClick = { onSearchQueryChange("mp3") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (matchingTracks.isEmpty()) {
            item(key = "search_empty", contentType = "empty_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.glassSurfaceColor(0.8f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor())
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "Paste Any Media URL or Search Library" else "No matching local media",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Multi-connection 8× parallel Range streaming + yt-dlp acceleration with NewPipe Fast Path and FFmpegKit muxing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("YouTube", "Instagram", "TikTok", "SoundCloud", "X / Twitter", "Direct MKV/MP4/HLS").forEach { tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onOpenDownloaderSheet(trimmedQuery) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("search_open_downloader_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download URL")
                            }
                            OutlinedButton(
                                onClick = onOpenCodecDiagnostics,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("search_open_codecs_btn")
                            ) {
                                Icon(Icons.Rounded.DeveloperBoard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Codecs")
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "search_results_header", contentType = "section_header") {
                Text(
                    text = if (searchQuery.isBlank() || isUrlInput) {
                        "YOUR MEDIA (${matchingTracks.size})"
                    } else {
                        "SEARCH RESULTS (${matchingTracks.size})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            groupedTrackItems(
                tracks = matchingTracks,
                queueContext = matchingTracks,
                currentTrackId = currentTrackId,
                keyPrefix = "search",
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
