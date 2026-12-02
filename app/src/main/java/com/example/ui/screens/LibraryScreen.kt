package com.example.ui.screens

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
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LibraryQuickCategory
import com.example.data.model.LibrarySortOption
import com.example.data.model.MediaSource
import com.example.data.model.MediaTrack
import com.example.data.model.MediaType
import com.example.data.model.PlaylistUi
import com.example.ui.components.BitChordGlassIconPill
import com.example.ui.components.ZeroPlayBrandBadge
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.groupedCardShape
import com.example.ui.components.groupedTrackItems
import com.example.ui.components.rememberSizedImageRequest
import com.example.ui.components.safeDrawableResId
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassSurfaceColor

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
            it.album.takeIf { a -> a.isNotBlank() && !a.equals("<unknown>", true) } ?: "Zero Play"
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
            contentPadding = PaddingValues(bottom = 92.dp)
        ) {
            // BitChord Library Header
            item(key = "library_header", contentType = "header") {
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
                        modifier = Modifier.testTag("library_drawer_btn")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ZeroPlayBrandBadge(
                        size = 36.dp,
                        onClick = onLogoClick,
                        modifier = Modifier.testTag("library_logo_btn")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    BitChordGlassIconPill(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Rescan local media",
                        onClick = onRescanMedia,
                        modifier = Modifier.testTag("library_rescan_btn")
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    BitChordGlassIconPill(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("library_settings_btn")
                    )
                }
            }

            // Glass Format & View Filter Chips
            item(key = "library_chips", contentType = "chips") {
                libraryChipsRow()
            }

            // Sort Pill Row
            item(key = "library_sort", contentType = "sort_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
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
                        color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor()),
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

            when (selectedChip) {
                "Playlists" -> {
                    // BitChord 2×2 Liquid-Glass Category Grid: Local Music, yt-dlp Downloads, FFmpeg Converted, Playlists + Liked/Top 50
                    item(key = "library_2x2_grid", contentType = "category_grid") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LibraryGlassCategoryTile(
                                    title = "Local Music",
                                    subtitle = "${quickCounts[3]} device files",
                                    icon = Icons.Rounded.Folder,
                                    accent = Color(0xFF6366F1),
                                    onClick = { onOpenQuickCategory(LibraryQuickCategory.LOCAL) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_local")
                                )
                                LibraryGlassCategoryTile(
                                    title = "yt-dlp Downloads",
                                    subtitle = "${quickCounts[1]} saved",
                                    icon = Icons.Rounded.Download,
                                    accent = Color(0xFFFF3B5C),
                                    onClick = { onOpenQuickCategory(LibraryQuickCategory.DOWNLOADED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_downloaded")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LibraryGlassCategoryTile(
                                    title = "FFmpeg Converted",
                                    subtitle = "${quickCounts[2]} exports",
                                    icon = Icons.Rounded.Outbox,
                                    accent = Color(0xFF10B981),
                                    onClick = { onOpenQuickCategory(LibraryQuickCategory.EXPORTED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_exported")
                                )
                                LibraryGlassCategoryTile(
                                    title = "Liked Favorites",
                                    subtitle = "${quickCounts[0]} tracks",
                                    icon = Icons.Rounded.Favorite,
                                    accent = Color(0xFFEC4899),
                                    onClick = { onOpenQuickCategory(LibraryQuickCategory.LIKED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_liked")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LibraryGlassCategoryTile(
                                    title = "My Top 50",
                                    subtitle = "Most played",
                                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                    accent = Color(0xFFF59E0B),
                                    onClick = { onOpenQuickCategory(LibraryQuickCategory.TOP_50) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_top50")
                                )
                                LibraryGlassCategoryTile(
                                    title = "Playlists",
                                    subtitle = "${playlists.size} custom",
                                    icon = Icons.Rounded.QueueMusic,
                                    accent = Color(0xFF06B6D4),
                                    onClick = onCreatePlaylistClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_card_playlists")
                                )
                            }
                        }
                    }

                    // Playlists Section
                    item(key = "playlists_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.playlists_section),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }

                    if (playlists.isEmpty()) {
                        item(key = "playlists_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "Create custom audio & video playlists saved locally in Room.",
                                actionLabel = "Create Playlist",
                                onAction = onCreatePlaylistClick
                            )
                        }
                    } else {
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
                                        bottom = if (rowIndex < playlistRows.lastIndex) 12.dp else 0.dp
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

        // Primary Crimson Circular + FAB in bottom-right corner
        FloatingActionButton(
            onClick = onCreatePlaylistClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("library_add_playlist_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_create_playlist)
            )
        }
    }
}

@Composable
private fun LibraryGlassCategoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailingHeaderAction?.invoke()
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
