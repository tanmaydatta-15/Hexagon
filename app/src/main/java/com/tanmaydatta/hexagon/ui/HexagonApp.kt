/*
 * Hexagon — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Floating pill navigation & glass layout inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.hexagon.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanmaydatta.hexagon.R
import com.tanmaydatta.hexagon.data.local.HexagonSettings
import com.tanmaydatta.hexagon.data.model.JobStatus
import com.tanmaydatta.hexagon.data.model.MediaTrack
import com.tanmaydatta.hexagon.data.model.MediaType
import com.tanmaydatta.hexagon.ui.components.DrawerDestination
import com.tanmaydatta.hexagon.ui.components.ExpandableStudioQuickDock
import com.tanmaydatta.hexagon.ui.components.HexagonMiniPlayerBar
import com.tanmaydatta.hexagon.ui.components.HexagonNavigationDrawerSheet
import com.tanmaydatta.hexagon.ui.components.StudioToolId
import com.tanmaydatta.hexagon.ui.glass.GlassFeel
import com.tanmaydatta.hexagon.ui.glass.LocalHexagonHaptics
import com.tanmaydatta.hexagon.ui.glass.glassPressScale
import com.tanmaydatta.hexagon.ui.glass.hexagonGlassSurface
import com.tanmaydatta.hexagon.ui.screens.AboutScreen
import com.tanmaydatta.hexagon.ui.screens.AutoUpdateScreen
import com.tanmaydatta.hexagon.ui.screens.EqualizerScreen
import com.tanmaydatta.hexagon.ui.screens.ExploreScreen
import com.tanmaydatta.hexagon.ui.screens.FoldersScreen
import com.tanmaydatta.hexagon.ui.screens.HomeScreen
import com.tanmaydatta.hexagon.ui.screens.LibraryScreen
import com.tanmaydatta.hexagon.ui.screens.ListeningStatsScreen
import com.tanmaydatta.hexagon.ui.screens.NowPlayingScreen
import com.tanmaydatta.hexagon.ui.screens.ReplayStoryScreen
import com.tanmaydatta.hexagon.ui.screens.SearchScreen
import com.tanmaydatta.hexagon.ui.screens.SettingsScreen
import com.tanmaydatta.hexagon.ui.screens.TagEditorScreen
import com.tanmaydatta.hexagon.ui.screens.VideoPlayerScreen
import com.tanmaydatta.hexagon.ui.sheets.AddToPlaylistDialog
import com.tanmaydatta.hexagon.ui.sheets.AudioExtractorSheet
import com.tanmaydatta.hexagon.ui.sheets.CodecDiagnosticSheet
import com.tanmaydatta.hexagon.ui.sheets.CreatePlaylistDialog
import com.tanmaydatta.hexagon.ui.sheets.DockCustomizerSheet
import com.tanmaydatta.hexagon.ui.sheets.HexagonTopActionSheet
import com.tanmaydatta.hexagon.ui.sheets.MediaDownloaderSheet
import com.tanmaydatta.hexagon.ui.sheets.PhotoConverterSheet
import com.tanmaydatta.hexagon.ui.sheets.PlaylistEditorSheet
import com.tanmaydatta.hexagon.ui.sheets.SongInfoBottomSheet
import com.tanmaydatta.hexagon.ui.sheets.VideoCompressorSheet
import com.tanmaydatta.hexagon.ui.theme.LocalLiquidGlass
import com.tanmaydatta.hexagon.ui.theme.LocalReduceDynamicBlur
import com.tanmaydatta.hexagon.ui.theme.hexagonNavActiveColor
import com.tanmaydatta.hexagon.ui.theme.glassBorderColor
import com.tanmaydatta.hexagon.ui.theme.glassSurfaceColor
import com.tanmaydatta.hexagon.ui.theme.isLightScheme
import com.tanmaydatta.hexagon.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.launch

enum class HexagonTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
    EXPLORE(R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_tab_explore"),
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library"),
    SEARCH(R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_tab_search")
}

@Composable
fun HexagonApp(
    viewModel: HexagonViewModel,
    onEnterPipMode: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val artistArtworks by viewModel.artistArtworks.collectAsStateWithLifecycle()
    val chartTracks by viewModel.filteredCharts.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val conversionJobs by viewModel.conversionJobs.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val currentTrackId by viewModel.currentTrackId.collectAsStateWithLifecycle()
    val hasActiveTrack by viewModel.hasActiveTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isCurrentTrackVideo by viewModel.isCurrentTrackVideo.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val activeDownloadsCount = remember(downloads) {
        downloads.count { it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED }
    }

    var currentTab by rememberSaveable { mutableStateOf(HexagonTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = remember(scope, drawerState) {
        { scope.launch { drawerState.open() } }
    }
    val folderCount = remember(tracks) {
        tracks.map { it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } }.distinct().size
    }
    val activeDrawerDestination = when {
        uiState.showFoldersScreen -> DrawerDestination.FOLDERS
        uiState.showEqualizerScreen -> DrawerDestination.EQUALIZER
        uiState.showListeningStatsScreen -> DrawerDestination.LISTENING_STATS
        uiState.showSettingsScreen -> DrawerDestination.SETTINGS
        uiState.showAboutScreen -> DrawerDestination.ABOUT
        else -> DrawerDestination.LIBRARY
    }

    val shouldKeepScreenOn = settings.keepScreenOn && isPlaying
    DisposableEffect(view, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val mediaPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_IMAGES
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            viewModel.rescanMediaStore()
        }
    }

    LaunchedEffect(Unit) {
        val allGranted = mediaPermissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        if (!allGranted) {
            permissionLauncher.launch(mediaPermissions)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !uiState.isPlayerExpanded &&
            !uiState.showSettingsScreen &&
            !uiState.showAboutScreen &&
            !uiState.showAutoUpdateScreen &&
            !uiState.showEqualizerScreen &&
            !uiState.showFoldersScreen &&
            !uiState.showListeningStatsScreen &&
            !uiState.showReplayStoryDeck &&
            uiState.tagEditorTrack == null,
        drawerContent = {
            HexagonNavigationDrawerSheet(
                totalTracksCount = tracks.size,
                folderCount = folderCount,
                activeDestination = activeDrawerDestination,
                onSelectDestination = { dest ->
                    scope.launch { drawerState.close() }
                    when (dest) {
                        DrawerDestination.LIBRARY -> {
                            viewModel.openFolders(false)
                            viewModel.openEqualizer(false)
                            viewModel.openListeningStats(false)
                            viewModel.openSettings(false)
                            viewModel.openAbout(false)
                            currentTab = HexagonTab.LIBRARY
                        }
                        DrawerDestination.FOLDERS -> viewModel.openFolders(true)
                        DrawerDestination.QUEUE -> {
                            if (hasActiveTrack) {
                                viewModel.setPlayerExpanded(true)
                            } else {
                                viewModel.showStatus("Start playing a track to view the queue")
                            }
                        }
                        DrawerDestination.EQUALIZER -> viewModel.openEqualizer(true)
                        DrawerDestination.LISTENING_STATS -> viewModel.openListeningStats(true)
                        DrawerDestination.SCAN_MEDIA -> viewModel.rescanMediaStore()
                        DrawerDestination.SETTINGS -> viewModel.openSettings(true)
                        DrawerDestination.ABOUT -> viewModel.openAbout(true)
                    }
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 680.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            HexagonTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.statusBars,
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = if (hasActiveTrack) 144.dp else 86.dp)
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val pendingRelease = uiState.availableRelease
                            AnimatedVisibility(
                                visible = pendingRelease != null && !uiState.dismissedOtaBanner
                            ) {
                                pendingRelease?.let { rel ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                            .clickable { viewModel.openAutoUpdate(true) }
                                            .testTag("ota_update_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdateAlt,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Update ${rel.resolvedVersionLabel} available",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "Tap to download & install from GitHub",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = { viewModel.openAutoUpdate(true) },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("ota_banner_update_btn")
                                            ) {
                                                Text("Update", style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(
                                                onClick = viewModel::dismissOtaBanner,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Dismiss update banner",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val contentModifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp)

                                when (currentTab) {
                                    HexagonTab.HOME -> HomeScreen(
                                        tracks = tracks,
                                        currentTrackId = currentTrackId,
                                        activeDownloadsCount = activeDownloadsCount,
                                        hasAvailableUpdate = uiState.availableRelease != null,
                                        onOpenDownloadsQueue = { viewModel.openTopSheet(HexagonTopSheetType.DOWNLOADS_QUEUE) },
                                        onOpenAutoUpdate = { viewModel.openAutoUpdate(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onOpenReplayStoryDeck = viewModel::openReplayStoryDeck,
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onOpenDrawer = openDrawer,
                                        onOpenDownloader = { viewModel.openDownloadSheet() },
                                        onRescanMedia = viewModel::rescanMediaStore,
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            } else {
                                                currentTab = HexagonTab.EXPLORE
                                                viewModel.openAudioExtractor()
                                            }
                                        },
                                        onShowSongInfo = viewModel::openSongInfo,
                                        modifier = contentModifier
                                    )

                                    HexagonTab.EXPLORE -> ExploreScreen(
                                        tracks = tracks,
                                        conversionJobs = conversionJobs,
                                        downloads = downloads,
                                        onOpenPhotoConverter = viewModel::openPhotoConverter,
                                        onOpenVideoCompressor = { viewModel.openVideoConverter() },
                                        onOpenAudioExtractor = { viewModel.openAudioExtractor() },
                                        onOpenDownloader = { viewModel.openDownloadSheet() },
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onOpenEqualizer = { viewModel.openEqualizer(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onOpenCustomizeDock = { viewModel.openDockCustomizer(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onRetryDownload = viewModel::retryDownload,
                                        onDismissDownload = viewModel::dismissDownload,
                                        onRetryFailedConversions = viewModel::retryFailedConversions,
                                        onClearFinishedConversions = viewModel::clearFinishedConversions,
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onOpenDrawer = openDrawer,
                                        modifier = contentModifier
                                    )

                                    HexagonTab.LIBRARY -> LibraryScreen(
                                        tracks = tracks,
                                        playlists = playlists,
                                        artistArtworks = artistArtworks,
                                        currentTrackId = currentTrackId,
                                        selectedChip = uiState.selectedLibraryChip,
                                        sortOption = uiState.librarySortOption,
                                        sortAscending = uiState.librarySortAscending,
                                        selectedQuickCategory = uiState.selectedQuickCategory,
                                        selectedPlaylistId = uiState.selectedPlaylistId,
                                        onSelectChip = viewModel::selectLibraryChip,
                                        onCycleSortOption = viewModel::cycleSortOption,
                                        onToggleSortDirection = viewModel::toggleSortDirection,
                                        onOpenQuickCategory = viewModel::openQuickCategory,
                                        onOpenPlaylist = viewModel::openPlaylist,
                                        onCreatePlaylistClick = viewModel::openCreatePlaylistEditor,
                                        onEditPlaylist = viewModel::openEditPlaylistEditor,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onRescanMedia = viewModel::rescanMediaStore,
                                        onOpenReplay = { viewModel.openListeningStats(true) },
                                        onOpenReplayStoryDeck = viewModel::openReplayStoryDeck,
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onOpenDrawer = openDrawer,
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            } else {
                                                currentTab = HexagonTab.EXPLORE
                                                viewModel.openAudioExtractor()
                                            }
                                        },
                                        onShowSongInfo = viewModel::openSongInfo,
                                        onChangeArtistImage = viewModel::saveManualArtistImage,
                                        onRequestPrefetchArtists = viewModel::prefetchArtistImages,
                                        modifier = contentModifier
                                    )

                                    HexagonTab.SEARCH -> SearchScreen(
                                        searchQuery = uiState.searchQuery,
                                        matchingTracks = chartTracks,
                                        currentTrackId = currentTrackId,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onOpenDownloaderSheet = viewModel::openDownloadSheet,
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onOpenDrawer = openDrawer,
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            } else {
                                                currentTab = HexagonTab.EXPLORE
                                                viewModel.openAudioExtractor()
                                            }
                                        },
                                        onShowSongInfo = viewModel::openSongInfo,
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }

                        // Expandable + Quick-Action Studio Dock on Home & Explore screens
                        if (currentTab == HexagonTab.HOME || currentTab == HexagonTab.EXPLORE) {
                            val bottomClearance = when {
                                !useNavigationRail && hasActiveTrack -> 158.dp
                                !useNavigationRail -> 92.dp
                                hasActiveTrack -> 90.dp
                                else -> 24.dp
                            }
                            ExpandableStudioQuickDock(
                                pinnedToolIds = settings.pinnedStudioTools,
                                onTriggerTool = { tool ->
                                    when (tool) {
                                        StudioToolId.DOWNLOAD_URL -> viewModel.openDownloadSheet()
                                        StudioToolId.COMPRESS_VIDEO -> viewModel.openVideoConverter()
                                        StudioToolId.CONVERT_PHOTO -> viewModel.openPhotoConverter()
                                        StudioToolId.EXTRACT_AUDIO -> viewModel.openAudioExtractor()
                                        StudioToolId.SCAN_MEDIA -> viewModel.rescanMediaStore()
                                        StudioToolId.CODEC_RADAR -> viewModel.openDeviceInfo(true)
                                        StudioToolId.EQUALIZER -> viewModel.openEqualizer(true)
                                        StudioToolId.REPLAY_DECK -> viewModel.openReplayStoryDeck()
                                    }
                                },
                                onOpenCustomizeDock = { viewModel.openDockCustomizer(true) },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 18.dp, bottom = bottomClearance)
                            )
                        }

                        // True BitChord Floating Stacked Mini-Player & Navigation Capsule Overlay (Pages 1, 3, 12, 26)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(
                                visible = hasActiveTrack,
                                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                            ) {
                                HexagonMiniPlayerBarHost(
                                    viewModel = viewModel,
                                    showProgressBar = settings.showMiniProgressBar
                                )
                            }
                            if (!useNavigationRail) {
                                HexagonFloatingPillNavBar(
                                    currentTab = currentTab,
                                    onSelectTab = { currentTab = it }
                                )
                            }
                        }
                        }
                    }
                }
            }

            // Full-Screen Dedicated Video Player or Music Now Playing Overlay
            AnimatedVisibility(
                visible = (uiState.isPlayerExpanded || uiState.isInPipMode) && hasActiveTrack,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.fillMaxSize()
            ) {
                ExpandedPlayerOverlayHost(
                    viewModel = viewModel,
                    tracks = tracks,
                    isVideo = isCurrentTrackVideo,
                    isFullScreenVideo = uiState.isFullScreenVideo,
                    isInPipMode = uiState.isInPipMode,
                    settings = settings,
                    onSwitchToExploreTab = { currentTab = HexagonTab.EXPLORE },
                    onEnterPipMode = onEnterPipMode
                )
            }

            // Full-Screen Folders Overlay
            AnimatedVisibility(
                visible = uiState.showFoldersScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                FoldersScreen(
                    tracks = tracks,
                    currentTrackId = currentTrackId,
                    onPlayTrack = viewModel::playTrack,
                    onPlayNext = viewModel::playNextInQueue,
                    onToggleLike = viewModel::toggleLike,
                    onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                    onShowSongInfo = viewModel::openSongInfo,
                    onBack = { viewModel.openFolders(false) }
                )
            }

            // Full-Screen Listening Stats Overlay
            AnimatedVisibility(
                visible = uiState.showListeningStatsScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                ListeningStatsScreen(
                    tracks = tracks,
                    currentTrackId = currentTrackId,
                    onPlayTrack = viewModel::playTrack,
                    onShowSongInfo = viewModel::openSongInfo,
                    onBack = { viewModel.openListeningStats(false) }
                )
            }

            // Full-Screen Animated Replay Story Deck Overlay
            AnimatedVisibility(
                visible = uiState.showReplayStoryDeck && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                ReplayStoryScreen(
                    tracks = tracks,
                    onPlayTrack = { track, queue ->
                        viewModel.closeReplayStoryDeck()
                        viewModel.playTrack(track, queue)
                    },
                    onClose = viewModel::closeReplayStoryDeck,
                    onShowMessage = viewModel::showStatus
                )
            }

            // Full-Screen Settings Overlay
            AnimatedVisibility(
                visible = uiState.showSettingsScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                SettingsScreen(
                    settings = settings,
                    trackCount = tracks.size,
                    playlistCount = playlists.size,
                    conversionCount = conversionJobs.size,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettings(false) }
                )
            }

            // Full-Screen 10-Band Equalizer & Audio Effects Overlay
            AnimatedVisibility(
                visible = uiState.showEqualizerScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                EqualizerScreen(
                    state = settings.toEqualizerState(),
                    balance = settings.eqBalance,
                    onToggleMaster = viewModel::setEqEnabled,
                    onSelectPreset = viewModel::selectEqPreset,
                    onChangeBandDb = viewModel::setEqBandDb,
                    onApplyTonePadBands = viewModel::setEqAllBands,
                    onChangeBalance = viewModel::setEqBalance,
                    onToggleBassBoost = viewModel::setEqBassBoostEnabled,
                    onChangeBassBoostStrength = viewModel::setEqBassBoostStrength,
                    onToggleVirtualizer = viewModel::setEqVirtualizerEnabled,
                    onChangeVirtualizerStrength = viewModel::setEqVirtualizerStrength,
                    onResetFlat = viewModel::resetEqualizerFlat,
                    onBack = { viewModel.openEqualizer(false) }
                )
            }

            // Full-Screen About Hexagon Overlay
            AnimatedVisibility(
                visible = uiState.showAboutScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AboutScreen(
                    onOpenAutoUpdate = { viewModel.openAutoUpdate(true) },
                    onBack = { viewModel.openAbout(false) }
                )
            }

            // Full-Screen Auto Update Overlay
            AnimatedVisibility(
                visible = uiState.showAutoUpdateScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AutoUpdateScreen(
                    installedVersionLabel = viewModel.getInstalledVersionLabel(),
                    autoUpdateEnabled = settings.autoUpdateEnabled,
                    selectedChannel = settings.updateChannel,
                    updateRepoSlug = settings.updateRepoSlug,
                    directUpdateFeedUrl = settings.directUpdateFeedUrl,
                    isCheckingUpdates = uiState.isCheckingUpdates,
                    updateCheckResultMessage = uiState.updateCheckResultMessage,
                    availableRelease = uiState.availableRelease,
                    latestGitHubRelease = uiState.latestGitHubRelease,
                    isDownloadingUpdate = uiState.isDownloadingUpdate,
                    updateDownloadProgress = uiState.updateDownloadProgress,
                    updateDownloadStage = uiState.updateDownloadStage,
                    downloadedApkPath = uiState.downloadedApkPath,
                    needsInstallPermission = uiState.needsInstallPermission,
                    onToggleAutoUpdate = viewModel::setAutoUpdateEnabled,
                    onSelectChannel = viewModel::setUpdateChannel,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onDownloadAndInstall = { viewModel.downloadAndInstallUpdate() },
                    onForceDownloadRelease = { rel -> viewModel.downloadAndInstallUpdate(rel) },
                    onRetryInstallApk = viewModel::retryInstallDownloadedApk,
                    onOpenUnknownSourcesSettings = viewModel::openUnknownSourcesSettings,
                    onBack = { viewModel.openAutoUpdate(false) }
                )
            }

            // Full-Screen Audio Tag Editor Overlay
            AnimatedVisibility(
                visible = uiState.tagEditorTrack != null && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                uiState.tagEditorTrack?.let { editTrack ->
                    TagEditorScreen(
                        track = editTrack,
                        initialMetadata = uiState.tagEditorInitialMetadata,
                        onSaveCompleted = { tags, artUri, writtenToFile ->
                            viewModel.onTagEditorSaved(editTrack, tags, artUri, writtenToFile)
                        },
                        onShowMessage = viewModel::showStatus,
                        onBack = viewModel::dismissTagEditor
                    )
                }
            }

            // Bottom Sheets & Dialogs
            uiState.downloadSheetUrl?.let { initialUrl ->
                MediaDownloaderSheet(
                    initialUrl = initialUrl,
                    defaultMode = settings.downloadMode,
                    defaultPreset = settings.defaultDownloadPreset,
                    defaultPreferredVideoFormat = settings.preferredVideoFormat,
                    defaultPreferredCodec = settings.preferredDownloadCodec,
                    defaultVideoContainer = settings.downloadVideoContainer,
                    defaultVideoQualityLimit = settings.videoQualityLimit,
                    defaultAudioFormat = settings.downloadAudioFormat,
                    defaultAudioQuality = settings.downloadAudioQuality,
                    defaultMp3Bitrate = settings.mp3Bitrate,
                    defaultConvertAudio = settings.convertDownloadedAudio,
                    defaultEmbedSubtitles = settings.embedSubtitles,
                    defaultSaveThumbnail = settings.saveDownloadThumbnail,
                    onSaveConfigurePrefs = viewModel::saveDownloadConfigurePrefs,
                    onDismiss = viewModel::dismissDownloadSheet,
                    onStartDownload = viewModel::startDownload
                )
            }

            if (uiState.showPhotoConverterSheet) {
                PhotoConverterSheet(
                    defaultFormat = settings.defaultPhotoFormat,
                    defaultQuality = settings.defaultPhotoQuality,
                    defaultScalePercent = settings.defaultPhotoScalePercent,
                    defaultSkipSmall = settings.skipSmallCompressionSavings,
                    onDismiss = viewModel::dismissConverterSheets,
                    onStartConvert = viewModel::startPhotoBatchConvert
                )
            }

            if (uiState.showVideoConverterSheet) {
                VideoCompressorSheet(
                    preselectedUri = uiState.preselectedConverterUri,
                    preselectedTitle = uiState.preselectedConverterTitle,
                    inspectedMetrics = uiState.inspectedVideoMetrics,
                    defaultPreset = settings.defaultVideoPreset,
                    defaultCodec = settings.defaultVideoCodec,
                    defaultContainer = settings.defaultVideoContainer,
                    defaultBitrateMbps = settings.defaultVideoBitrateMbps,
                    defaultStripAudio = settings.stripVideoAudioByDefault,
                    defaultSkipSmall = settings.skipSmallCompressionSavings,
                    onInspectVideo = viewModel::inspectVideoForSheet,
                    onDismiss = viewModel::dismissConverterSheets,
                    onStartCompress = viewModel::startVideoCompress
                )
            }

            if (uiState.showAudioExtractorSheet) {
                AudioExtractorSheet(
                    preselectedUri = uiState.preselectedConverterUri,
                    preselectedTitle = uiState.preselectedConverterTitle,
                    defaultMp3Bitrate = settings.mp3Bitrate,
                    onDismiss = viewModel::dismissConverterSheets,
                    onStartExtract = viewModel::startAudioExtract
                )
            }

            if (uiState.showDeviceInfoDialog) {
                CodecDiagnosticSheet(
                    onDismiss = { viewModel.openDeviceInfo(false) }
                )
            }

            if (uiState.showCreatePlaylistDialog) {
                CreatePlaylistDialog(
                    onDismiss = viewModel::dismissCreatePlaylistDialog,
                    onCreate = { name -> viewModel.createPlaylist(name) }
                )
            }

            if (uiState.showPlaylistEditorSheet) {
                val liveEditingPlaylist = uiState.editingPlaylist?.let { edit ->
                    playlists.find { it.id == edit.id } ?: edit
                }
                PlaylistEditorSheet(
                    editingPlaylist = liveEditingPlaylist,
                    allTracks = tracks,
                    onSave = viewModel::savePlaylistEditor,
                    onDelete = viewModel::deletePlaylist,
                    onDismiss = viewModel::dismissPlaylistEditor
                )
            }

            if (uiState.showDockCustomizerSheet) {
                DockCustomizerSheet(
                    currentPinnedIds = settings.pinnedStudioTools,
                    onSavePinnedIds = viewModel::setPinnedStudioTools,
                    onDismiss = { viewModel.openDockCustomizer(false) }
                )
            }

            uiState.trackForPlaylistDialog?.let { track ->
                AddToPlaylistDialog(
                    track = track,
                    playlists = playlists,
                    onDismiss = viewModel::dismissPlaylistPicker,
                    onSelectPlaylist = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track) },
                    onCreateNewPlaylist = { name -> viewModel.createPlaylist(name, track.id) }
                )
            }

            uiState.songInfoTrack?.let { infoTrack ->
                val liveTrack = tracks.find { it.id == infoTrack.id } ?: infoTrack
                SongInfoBottomSheet(
                    track = liveTrack,
                    onEditTags = { details -> viewModel.openTagEditor(liveTrack, details) },
                    onDismiss = viewModel::dismissSongInfo
                )
            }

            uiState.activeTopSheet?.let { sheetType ->
                HexagonTopActionSheet(
                    sheetType = sheetType,
                    tracks = tracks,
                    downloads = downloads,
                    onOpenNewDownload = { viewModel.openDownloadSheet() },
                    onRetryDownload = { taskId ->
                        downloads.find { it.id == taskId }?.let { viewModel.retryDownload(it) }
                    },
                    onDismissDownload = viewModel::dismissDownload,
                    onPlayTrack = { track -> viewModel.playTrack(track, tracks) },
                    onDismiss = { viewModel.openTopSheet(null) }
                )
            }
        }
    }
}

@Composable
private fun HexagonMiniPlayerBarHost(
    viewModel: HexagonViewModel,
    showProgressBar: Boolean
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val track = playbackState.currentTrack
    val palette = rememberArtworkPalette(
        artworkUri = track?.artworkUriString,
        artworkResId = track?.artworkResId,
        fallbackAccent = MaterialTheme.colorScheme.primary
    )
    HexagonMiniPlayerBar(
        playbackState = playbackState,
        showProgressBar = showProgressBar,
        accentColor = palette.vibrant,
        onExpand = { viewModel.setPlayerExpanded(true) },
        onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
        onSkipNext = { viewModel.playbackController.skipNext() },
        onSkipPrevious = { viewModel.playbackController.skipPrevious() },
        onDismiss = viewModel::dismissPlayback
    )
}

@Composable
private fun ExpandedPlayerOverlayHost(
    viewModel: HexagonViewModel,
    tracks: List<MediaTrack>,
    isVideo: Boolean,
    isFullScreenVideo: Boolean,
    isInPipMode: Boolean,
    settings: HexagonSettings,
    onSwitchToExploreTab: () -> Unit,
    onEnterPipMode: () -> Unit
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()

    if (isVideo) {
        val videoLibrary = remember(tracks) {
            tracks.filter { it.mediaType == MediaType.VIDEO }
        }
        VideoPlayerScreen(
            playbackState = playbackState,
            player = viewModel.playbackController.playerOrNull,
            allVideos = videoLibrary,
            isFullScreen = isFullScreenVideo,
            isInPipMode = isInPipMode,
            onBack = { viewModel.setPlayerExpanded(false) },
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onPause = { viewModel.playbackController.pause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onSkipNext = { viewModel.playbackController.skipNext() },
            onSkipPrevious = { viewModel.playbackController.skipPrevious() },
            onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
            onSetRepeatMode = { viewModel.playbackController.setRepeatMode(it) },
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
            onSelectVideo = { selectedVideo ->
                viewModel.playTrack(selectedVideo, videoLibrary.ifEmpty { listOf(selectedVideo) })
            },
            onToggleFullScreen = { viewModel.setFullScreenVideo(!isFullScreenVideo) },
            onEnterPipMode = onEnterPipMode
        )
    } else {
        val appUiState by viewModel.uiState.collectAsStateWithLifecycle()
        NowPlayingScreen(
            playbackState = playbackState,
            lyricsState = lyricsState,
            isFullBleedMode = settings.fullBleedPlayer,
            playerBlurBackground = settings.playerBlurBackground,
            blurUnfocusedLyrics = settings.blurUnfocusedLyrics,
            showTotalDuration = settings.showTotalDuration,
            showQualityBadge = settings.showQualityBadge,
            showSongDnaBadge = settings.showSongDnaBadge,
            wordByWordLyrics = settings.wordByWordLyrics,
            autoPlaySimilar = settings.autoPlaySimilar,
            sleepTimerRemainingMs = appUiState.sleepTimerRemainingMs,
            sleepTimerEndOfTrack = appUiState.sleepTimerEndOfTrack,
            onCollapse = { viewModel.setPlayerExpanded(false) },
            onToggleFullBleed = viewModel::toggleFullBleedPlayer,
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onSkipNext = { viewModel.playbackController.skipNext() },
            onSkipPrevious = { viewModel.playbackController.skipPrevious() },
            onToggleLike = viewModel::toggleLike,
            onDownloadTrack = { track ->
                viewModel.openDownloadSheet(
                    if (track.uriString.startsWith("http")) track.uriString else ""
                )
            },
            onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
            onSetPitch = viewModel::setPlaybackPitch,
            onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
            onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
            onConvertOrExtract = { track ->
                viewModel.setPlayerExpanded(false)
                onSwitchToExploreTab()
                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
            },
            onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
            onSelectQueueTrack = { track ->
                viewModel.playTrack(track, playbackState.queue)
            },
            onMoveQueueItem = viewModel::moveQueueItem,
            onRemoveQueueItems = viewModel::removeQueueItems,
            onClearQueue = viewModel::clearQueue,
            onToggleAutoPlaySimilar = viewModel::setAutoPlaySimilar,
            onSetSleepTimerMinutes = viewModel::setSleepTimerMinutes,
            onSetSleepTimerEndOfTrack = viewModel::setSleepTimerEndOfTrack,
            onCancelSleepTimer = viewModel::cancelSleepTimer,
            onBuildDiagnosticLog = viewModel::buildPlaybackDiagnosticLog,
            onLoadLyrics = viewModel::loadLyricsForTrack,
            onSelectLyricsProvider = viewModel::selectLyricsProvider,
            onSearchLyricsManually = viewModel::searchLyricsManually,
            onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
            onResetLyricsOffset = viewModel::resetLyricsOffset,
            onOpenEqualizer = {
                viewModel.openEqualizer(true)
            },
            onOpenSongInfo = viewModel::openSongInfo,
            onOpenSettings = {
                viewModel.setPlayerExpanded(false)
                viewModel.openSettings(true)
            }
        )
    }
}

/**
 * Exact BitChord Floating Capsule Navigation Bar (Pages 1, 3, 12, 26):
 * CircleShape, 16dp horizontal padding, 10dp vertical padding, 10dp shadow elevation,
 * monochrome pill highlight (#E5E5EA Light / #3A3A3C Dark) — zero pink tint.
 */
@Composable
private fun HexagonFloatingPillNavBar(
    currentTab: HexagonTab,
    onSelectTab: (HexagonTab) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val haptics = LocalHexagonHaptics.current
    val activePillBg = MaterialTheme.colorScheme.hexagonNavActiveColor()
    val activeContentColor = if (isLight) Color(0xFF000000) else Color(0xFFFFFFFF)
    val inactiveContentColor = Color(0xFF8E8E93)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .hexagonGlassSurface(
                shape = CircleShape,
                elevated = true,
                shadowElevation = 10.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HexagonTab.entries.forEach { tab ->
                val selected = currentTab == tab
                Surface(
                    shape = CircleShape,
                    color = if (selected) activePillBg else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
                        .clip(CircleShape)
                        .clickable {
                            haptics.play(GlassFeel.Tick)
                            onSelectTab(tab)
                        }
                        .testTag(tab.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) activeContentColor else inactiveContentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) activeContentColor else inactiveContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
