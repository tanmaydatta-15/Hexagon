package com.tanmaydatta.hexagon.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tanmaydatta.hexagon.R
import com.tanmaydatta.hexagon.data.model.LibraryQuickCategory
import com.tanmaydatta.hexagon.data.model.LibrarySortOption
import com.tanmaydatta.hexagon.data.model.MediaSource
import com.tanmaydatta.hexagon.data.model.MediaTrack
import com.tanmaydatta.hexagon.data.model.MediaType
import com.tanmaydatta.hexagon.data.model.PlaylistUi
import com.tanmaydatta.hexagon.ui.components.HexagonBackButton
import com.tanmaydatta.hexagon.ui.components.HexagonGlassIconPill
import com.tanmaydatta.hexagon.ui.components.HexagonBrandBadge
import com.tanmaydatta.hexagon.ui.components.HexagonBrandEmblem
import com.tanmaydatta.hexagon.ui.components.cleanArtistLabel
import com.tanmaydatta.hexagon.ui.components.groupedCardShape
import com.tanmaydatta.hexagon.ui.components.groupedTrackItems
import com.tanmaydatta.hexagon.ui.components.rememberSizedImageRequest
import com.tanmaydatta.hexagon.ui.components.safeDrawableResId
import androidx.compose.ui.graphics.Brush
import com.tanmaydatta.hexagon.ui.components.TrackArtwork
import com.tanmaydatta.hexagon.ui.theme.hexagonBackPillColor
import com.tanmaydatta.hexagon.ui.theme.hexagonDividerColor
import com.tanmaydatta.hexagon.ui.theme.glassBorderColor
import com.tanmaydatta.hexagon.ui.theme.glassSurfaceColor
import com.tanmaydatta.hexagon.ui.theme.isLightScheme

private val libraryFilterChips = listOf(
    "Playlists",
    "All",
    "FLAC / Lossless",
    "MP3 / M4A",
    "Songs",
    "Albums",
    "Artists"
)

@Composable
fun LibraryScreen(
    tracks: List<MediaTrack>,
    playlists: List<PlaylistUi>,
    artistArtworks: Map<String, String> = emptyMap(),
    currentTrackId: String?,
    selectedChip: String,
    sortOption: LibrarySortOption,
    sortAscending: Boolean,
    selectedQuickCategory: LibraryQuickCategory?,
    selectedPlaylistId: Long?,
    onSelectChip: (String) -> Unit,
    onCycleSortOption: () -> Unit,
    onToggleSortDirection: () -> Unit,
    onOpenQuickCategory: (LibraryQuickCategory?) -> Unit,
    onOpenPlaylist: (Long?) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onEditPlaylist: (PlaylistUi) -> Unit = {},
    onDeletePlaylist: (PlaylistUi) -> Unit = {},
    onRemoveTrackFromPlaylist: (Long, MediaTrack) -> Unit = { _, _ -> },
    onRescanMedia: () -> Unit,
    onOpenReplay: () -> Unit = {},
    onOpenReplayStoryDeck: () -> Unit = onOpenReplay,
    onOpenSettings: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    onChangeArtistImage: (String, Uri) -> Unit = { _, _ -> },
    onRequestPrefetchArtists: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedArtistName by rememberSaveable { mutableStateOf<String?>(null) }

    val artistDetailImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val artist = selectedArtistName
        if (uri != null && !artist.isNullOrBlank()) {
            onChangeArtistImage(artist, uri)
        }
    }

    if (selectedArtistName != null) {
        val artistName = selectedArtistName!!
        BackHandler { selectedArtistName = null }
        val artistTracks = remember(tracks, artistName, sortOption, sortAscending) {
            sortTracks(
                tracks.filter {
                    it.artist.trim().ifBlank { "Unknown Artist" } == artistName ||
                        cleanArtistLabel(it) == artistName
                },
                sortOption,
                sortAscending
            )
        }
        LibraryDetailList(
            title = artistName,
            tracks = artistTracks,
            currentTrackId = currentTrackId,
            onBack = { selectedArtistName = null },
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddToPlaylist,
            onToggleLike = onToggleLike,
            onConvertOrExtract = onConvertOrExtract,
            onShowSongInfo = onShowSongInfo,
            trailingHeaderAction = {
                IconButton(
                    onClick = {
                        artistDetailImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("artist_detail_change_image_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = "Change artist image",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = modifier
        )
        return
    }

    if (selectedQuickCategory != null) {
        BackHandler { onOpenQuickCategory(null) }
        val categoryTracks = remember(tracks, selectedQuickCategory, sortOption, sortAscending) {
            val filtered = when (selectedQuickCategory) {
                LibraryQuickCategory.LIKED -> tracks.filter { it.isLiked }
                LibraryQuickCategory.DOWNLOADED -> tracks.filter { it.source == MediaSource.DOWNLOADED }
                LibraryQuickCategory.EXPORTED -> tracks.filter { it.source == MediaSource.EXPORTED }
                LibraryQuickCategory.CACHED -> tracks.filter { it.source == MediaSource.CACHED }
                LibraryQuickCategory.TOP_50 -> tracks.sortedByDescending { it.playCount }.take(50)
                LibraryQuickCategory.BOTTOM_50 -> tracks.sortedBy { it.playCount }.take(50)
                LibraryQuickCategory.LOCAL -> tracks.filter { it.source == MediaSource.LOCAL }
            }
            sortTracks(filtered, sortOption, sortAscending)
        }

        LibraryDetailList(
            title = selectedQuickCategory.title,
            tracks = categoryTracks,
            currentTrackId = currentTrackId,
            onBack = { onOpenQuickCategory(null) },
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddToPlaylist,
            onToggleLike = onToggleLike,
            onConvertOrExtract = onConvertOrExtract,
            onShowSongInfo = onShowSongInfo,
            modifier = modifier
        )
        return
    }

    if (selectedPlaylistId != null) {
        val playlist = playlists.find { it.id == selectedPlaylistId }
        if (playlist != null) {
            var confirmDelete by rememberSaveable(playlist.id) { mutableStateOf(false) }
            BackHandler { onOpenPlaylist(null) }
            LibraryDetailList(
                title = playlist.name,
                tracks = playlist.tracks,
                currentTrackId = currentTrackId,
                onBack = { onOpenPlaylist(null) },
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleLike = onToggleLike,
                onConvertOrExtract = onConvertOrExtract,
                onShowSongInfo = onShowSongInfo,
                onRemoveTrack = { track -> onRemoveTrackFromPlaylist(playlist.id, track) },
                emptyActionLabel = "Add Audio or Videos",
                onEmptyAction = { onEditPlaylist(playlist) },
                trailingHeaderAction = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playlist.tracks.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlayTrack(playlist.tracks.first(), playlist.tracks) },
                                modifier = Modifier.testTag("playlist_detail_play_all_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play playlist",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onEditPlaylist(playlist) },
                            modifier = Modifier.testTag("playlist_detail_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit playlist",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("playlist_detail_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete playlist",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                modifier = modifier
            )
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete \"${playlist.name}\"?") },
                    text = { Text("This deletes the custom playlist from Room storage while keeping your media files intact.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmDelete = false
                                onDeletePlaylist(playlist)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            return
        }
    }

    val sortedTracks = remember(tracks, sortOption, sortAscending) {
        sortTracks(tracks, sortOption, sortAscending)
    }

    val quickCounts = remember(tracks) {
        var liked = 0
        var downloaded = 0
        var exported = 0
        var local = 0
        for (t in tracks) {
            if (t.isLiked) liked++
            when (t.source) {
                MediaSource.DOWNLOADED -> downloaded++
                MediaSource.EXPORTED -> exported++
                MediaSource.LOCAL -> local++
                else -> Unit
            }
        }
        intArrayOf(liked, downloaded, exported, local)
    }

    val losslessTracks = remember(sortedTracks) {
        sortedTracks.filter { t ->
            val u = t.uriString.lowercase()
            val m = t.mimeType.lowercase()
            u.endsWith(".flac") || u.endsWith(".wav") || u.endsWith(".alac") ||
                m.contains("flac") || m.contains("wav") || m.contains("lossless")
        }
    }
    val mp3M4aTracks = remember(sortedTracks) {
        sortedTracks.filter { t ->
            val u = t.uriString.lowercase()
            val m = t.mimeType.lowercase()
            u.endsWith(".mp3") || u.endsWith(".m4a") || u.endsWith(".aac") || u.endsWith(".opus") ||
                m.contains("mpeg") || m.contains("mp4a") || m.contains("aac") || m.contains("opus")
        }
    }
    val playlistRows = remember(playlists) { playlists.chunked(2) }
    val albums = remember(sortedTracks) {
        sortedTracks.groupBy {
            it.album.takeIf { a -> a.isNotBlank() && !a.equals("<unknown>", true) } ?: "Hexagon"
        }.entries.toList()
    }

    val libraryChipsRow: @Composable () -> Unit = {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(libraryFilterChips, key = { it }) { chip ->
                val selected = selectedChip == chip
                FilterChip(
                    selected = selected,
                    onClick = { onSelectChip(chip) },
                    label = {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.glassSurfaceColor(0.75f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.glassBorderColor(),
                        selectedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("library_chip_${chip.lowercase().replace(" ", "_")}")
                )
            }
        }
    }

    if (selectedChip == "Artists") {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("library_screen")
        ) {
            ArtistsTabContent(
                tracks = tracks,
                artistArtworks = artistArtworks,
                onOpenDrawer = onOpenDrawer,
                onSelectArtist = { name, _ -> selectedArtistName = name },
                onChangeArtistImage = onChangeArtistImage,
                onRequestPrefetchArtists = onRequestPrefetchArtists,
                chipsSlot = libraryChipsRow,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 164.dp)
        ) {
            // Exact Page 26 Top Bar: Right-aligned dual-icon capsule (Replay clock + Settings gear) + large 32sp Library header
            item(key = "library_header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.hexagonBackPillColor()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onOpenReplay,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("library_replay_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = "Replay listening stats",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.5.dp)
                                        .height(18.dp)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                )
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("library_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.action_settings),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Horizontal Swipeable Listening Summary Carousel (YOUR LISTENING EXPERIENCE + TOP SONG + TOP ARTIST)
            item(key = "library_replay_summary_carousel", contentType = "summary_carousel") {
                val totalPlays = remember(tracks) { tracks.sumOf { it.playCount } }
                val totalMins = remember(tracks) {
                    (tracks.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(60_000L) } / 60_000L).toInt()
                }
                val topSong = remember(tracks) {
                    tracks.filter { it.playCount > 0 }.maxByOrNull { it.playCount } ?: tracks.firstOrNull()
                }
                val topArtistEntry = remember(tracks) {
                    tracks
                        .groupBy { cleanArtistLabel(it) }
                        .entries
                        .maxByOrNull { (_, artistTracks) ->
                            artistTracks.sumOf { it.playCount } * 100 + artistTracks.size
                        }
                }
                val topArtistName = topArtistEntry?.key ?: "Your Vault"
                val topArtistTracks = topArtistEntry?.value.orEmpty()
                val topArtistPlays = remember(topArtistTracks) { topArtistTracks.sumOf { it.playCount } }
                val topArtistRepTrack = remember(topArtistTracks) {
                    topArtistTracks.maxByOrNull { it.playCount } ?: topArtistTracks.firstOrNull()
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "summary_experience") {
                        Surface(
                            onClick = onOpenReplayStoryDeck,
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF14211E),
                            modifier = Modifier
                                .width(260.dp)
                                .height(148.dp)
                                .testTag("library_summary_experience_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF1E3A34), Color(0xFF0E1413))
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "YOUR LISTENING EXPERIENCE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.9.sp,
                                                fontSize = 10.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF30D158)
                                        )
                                        HexagonBrandEmblem(size = 18.dp, tint = Color.White)
                                    }
                                    Column {
                                        Text(
                                            text = if (totalMins >= 60) "${totalMins / 60}h ${totalMins % 60}m" else "$totalMins min",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "$totalPlays plays • Open Story Deck ▸",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "HEXAGON LISTENER • LOCAL VAULT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp,
                                            fontSize = 9.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.48f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    item(key = "summary_top_song") {
                        Surface(
                            onClick = {
                                if (topSong != null) {
                                    onPlayTrack(topSong, sortedTracks.ifEmpty { tracks })
                                } else {
                                    onOpenReplayStoryDeck()
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1C1726),
                            modifier = Modifier
                                .width(260.dp)
                                .height(148.dp)
                                .testTag("library_summary_top_song_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF2B2140), Color(0xFF110E18))
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "TOP SONG",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.9.sp,
                                            fontSize = 10.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC084FC)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (topSong != null) {
                                            TrackArtwork(
                                                track = topSong,
                                                cornerRadius = 10.dp,
                                                decodeSizePx = 128,
                                                modifier = Modifier.size(46.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = topSong?.title ?: "No plays yet",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = topSong?.let { "${cleanArtistLabel(it)} • ${it.playCount} plays" }
                                                    ?: "Tap any track to start",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = "HEXAGON LISTENER • LOCAL VAULT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp,
                                            fontSize = 9.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.48f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    item(key = "summary_top_artist") {
                        Surface(
                            onClick = {
                                if (topArtistRepTrack != null) {
                                    onPlayTrack(topArtistRepTrack, topArtistTracks.ifEmpty { tracks })
                                } else {
                                    onOpenReplayStoryDeck()
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF151E2E),
                            modifier = Modifier
                                .width(260.dp)
                                .height(148.dp)
                                .testTag("library_summary_top_artist_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF1E3254), Color(0xFF0E1420))
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "TOP ARTIST",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.9.sp,
                                            fontSize = 10.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF60A5FA)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (topArtistRepTrack != null) {
                                            TrackArtwork(
                                                track = topArtistRepTrack,
                                                cornerRadius = 23.dp,
                                                decodeSizePx = 128,
                                                modifier = Modifier.size(46.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = topArtistName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (topArtistTracks.isNotEmpty()) {
                                                    "${topArtistTracks.size} tracks • $topArtistPlays plays"
                                                } else {
                                                    "Scan local vault to see artists"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = "HEXAGON LISTENER • LOCAL VAULT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp,
                                            fontSize = 9.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.48f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clean BitChord Monochrome Chevron Rows (Page 26 exact rhythm)
            if (selectedChip == "Playlists") {
                item(key = "library_chevron_rows", contentType = "chevron_rows") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        HexagonLibraryChevronRow(
                            icon = Icons.Rounded.Folder,
                            title = "Local Music",
                            count = quickCounts[3],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.LOCAL) },
                            testTag = "quick_card_local"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.hexagonDividerColor())
                        HexagonLibraryChevronRow(
                            icon = Icons.Rounded.Download,
                            title = "yt-dlp Downloads",
                            count = quickCounts[1],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.DOWNLOADED) },
                            testTag = "quick_card_downloaded"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.hexagonDividerColor())
                        HexagonLibraryChevronRow(
                            icon = Icons.Rounded.Outbox,
                            title = "FFmpeg Converted",
                            count = quickCounts[2],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.EXPORTED) },
                            testTag = "quick_card_exported"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.hexagonDividerColor())
                        HexagonLibraryChevronRow(
                            icon = Icons.Rounded.Favorite,
                            title = "Liked Favorites",
                            count = quickCounts[0],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.LIKED) },
                            testTag = "quick_card_liked"
                        )
                    }
                }
            }

            // Format & View Filter Chips
            item(key = "library_chips", contentType = "chips") {
                Spacer(modifier = Modifier.height(6.dp))
                libraryChipsRow()
            }

            // Sort Pill Row (when viewing track/album lists)
            if (selectedChip != "Playlists") {
                item(key = "library_sort", contentType = "sort_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onCycleSortOption)
                                .testTag("library_sort_pill")
                        ) {
                            Text(
                                text = sortOption.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleSortDirection)
                                .testTag("library_sort_dir_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = "Sort direction",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${tracks.size} items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (selectedChip) {
                "Playlists" -> {
                    // Exact Page 26 Playlists 2-Column Square Grid: New Playlist (+) & My Top 50 + Room playlists
                    item(key = "playlists_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.playlists_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp)
                        )
                    }

                    item(key = "playlists_featured_pair", contentType = "playlist_grid_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HexagonActionPlaylistSquareCard(
                                title = "New Playlist",
                                subtitle = "Saved locally in Room",
                                onClick = onCreatePlaylistClick,
                                testTag = "quick_card_playlists",
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New Playlist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            HexagonActionPlaylistSquareCard(
                                title = "My Top 50",
                                subtitle = "Most replayed tracks",
                                onClick = { onOpenQuickCategory(LibraryQuickCategory.TOP_50) },
                                testTag = "quick_card_top50",
                                modifier = Modifier.weight(1f)
                            ) {
                                HexagonBrandEmblem(
                                    size = 36.dp,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (playlists.isNotEmpty()) {
                        itemsIndexed(
                            items = playlistRows,
                            key = { rowIdx, row -> "pl_row_${rowIdx}_${row.first().id}" },
                            contentType = { _, _ -> "playlist_grid_row" }
                        ) { rowIndex, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = if (rowIndex < playlistRows.lastIndex) 14.dp else 0.dp
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { playlist ->
                                    PlaylistSquareCard(
                                        playlist = playlist,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                "All", "Songs" -> {
                    if (sortedTracks.isEmpty()) {
                        item(key = "songs_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No media discovered yet. Tap Scan MediaStore or download from URL.",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        groupedTrackItems(
                            tracks = sortedTracks,
                            queueContext = sortedTracks,
                            currentTrackId = currentTrackId,
                            keyPrefix = "lib_songs",
                            onPlayTrack = onPlayTrack,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleLike = onToggleLike,
                            onConvertOrExtract = onConvertOrExtract,
                            onShowSongInfo = onShowSongInfo
                        )
                    }
                }

                "FLAC / Lossless" -> {
                    if (losslessTracks.isEmpty()) {
                        item(key = "lossless_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No FLAC or WAV lossless tracks yet. Convert audio to FLAC in Explore.",
                                actionLabel = "Scan Media",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        groupedTrackItems(
                            tracks = losslessTracks,
                            queueContext = losslessTracks,
                            currentTrackId = currentTrackId,
                            keyPrefix = "lib_lossless",
                            onPlayTrack = onPlayTrack,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleLike = onToggleLike,
                            onConvertOrExtract = onConvertOrExtract,
                            onShowSongInfo = onShowSongInfo
                        )
                    }
                }

                "MP3 / M4A" -> {
                    if (mp3M4aTracks.isEmpty()) {
                        item(key = "mp3_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No MP3, M4A, AAC, or Opus tracks found yet.",
                                actionLabel = "Scan Media",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        groupedTrackItems(
                            tracks = mp3M4aTracks,
                            queueContext = mp3M4aTracks,
                            currentTrackId = currentTrackId,
                            keyPrefix = "lib_mp3",
                            onPlayTrack = onPlayTrack,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleLike = onToggleLike,
                            onConvertOrExtract = onConvertOrExtract,
                            onShowSongInfo = onShowSongInfo
                        )
                    }
                }

                "Albums" -> {
                    itemsIndexed(
                        items = albums,
                        key = { _, entry -> "album_${entry.key}" },
                        contentType = { _, _ -> "album_row" }
                    ) { index, (albumName, albumTracks) ->
                        val rep = albumTracks.first()
                        val shape = remember(index, albums.size) { groupedCardShape(index, albums.size) }
                        val bottomSpacing = if (index < albums.lastIndex) 2.dp else 0.dp
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = bottomSpacing)
                                .clip(shape)
                                .clickable { onPlayTrack(rep, albumTracks) },
                            shape = shape,
                            color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor())
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val safeAlbumArt = safeDrawableResId(rep.artworkResId, R.drawable.img_cover_velvet_1794995218473)
                                if (!rep.artworkUriString.isNullOrBlank()) {
                                    val req = rememberSizedImageRequest(rep.artworkUriString, 160)
                                    AsyncImage(
                                        model = req,
                                        contentDescription = albumName,
                                        contentScale = ContentScale.Crop,
                                        error = painterResource(id = safeAlbumArt),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = safeAlbumArt),
                                        contentDescription = albumName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = albumName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cleanArtistLabel(rep)} • ${albumTracks.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun HexagonLibraryChevronRow(
    icon: ImageVector,
    title: String,
    count: Int,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun HexagonActionPlaylistSquareCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (MaterialTheme.colorScheme.isLightScheme()) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                centerContent()
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistSquareCard(
    playlist: PlaylistUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("playlist_card_${playlist.id}")
    ) {
        val safeCoverRes = safeDrawableResId(playlist.coverResId, R.drawable.img_cover_aurora_1794995218098)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = safeCoverRes),
                contentDescription = playlist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val videoCount = playlist.tracks.count { it.mediaType == MediaType.VIDEO }
        val audioCount = playlist.tracks.size - videoCount
        val countLabel = when {
            videoCount > 0 && audioCount > 0 -> "$audioCount audio • $videoCount video"
            videoCount > 0 -> "$videoCount ${if (videoCount == 1) "video" else "videos"}"
            else -> "$audioCount ${if (audioCount == 1) "track" else "tracks"}"
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun LibraryDetailList(
    title: String,
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    onRemoveTrack: ((MediaTrack) -> Unit)? = null,
    emptyActionLabel: String = "Scan MediaStore",
    onEmptyAction: (() -> Unit)? = null,
    trailingHeaderAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 164.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HexagonBackButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("library_detail_back_btn")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    trailingHeaderAction?.invoke()
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (tracks.isEmpty()) {
            item(key = "detail_empty", contentType = "empty_notice") {
                EmptyLibraryNotice(
                    message = "No tracks or videos in $title yet.",
                    actionLabel = emptyActionLabel,
                    onAction = onEmptyAction
                )
            }
        } else {
            groupedTrackItems(
                tracks = tracks,
                queueContext = tracks,
                currentTrackId = currentTrackId,
                keyPrefix = "detail_$title",
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleLike = onToggleLike,
                onConvertOrExtract = onConvertOrExtract,
                onShowSongInfo = onShowSongInfo,
                onRemoveTrack = onRemoveTrack
            )
        }
    }
}

@Composable
private fun EmptyLibraryNotice(
    message: String,
    actionLabel: String = "Scan MediaStore",
    onAction: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor())
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onAction)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

private fun sortTracks(
    tracks: List<MediaTrack>,
    option: LibrarySortOption,
    ascending: Boolean
): List<MediaTrack> {
    val sorted = when (option) {
        LibrarySortOption.DATE_ADDED -> tracks.sortedByDescending { it.id }
        LibrarySortOption.TITLE -> tracks.sortedBy { it.title.lowercase() }
        LibrarySortOption.PLAY_COUNT -> tracks.sortedByDescending { it.playCount }
    }
    return if (ascending) sorted.reversed() else sorted
}
