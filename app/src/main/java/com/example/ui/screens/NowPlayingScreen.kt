/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Now Playing ambient gradient & spring artwork layout inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MediaTrack
import com.example.metadata.LyricsProvider
import com.example.metadata.LyricsUiState
import com.example.playback.PlaybackUiState
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTrackQualityBadge
import com.example.ui.components.rememberSizedImageRequest
import com.example.ui.components.safeDrawableResId
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.LocalReduceDynamicBlur
import com.example.ui.theme.TabularMonoTextStyle
import com.example.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    isFullBleedMode: Boolean = false,
    playerBlurBackground: Boolean = true,
    showQualityBadge: Boolean = true,
    showSongDnaBadge: Boolean = true,
    wordByWordLyrics: Boolean = true,
    onCollapse: () -> Unit,
    onToggleFullBleed: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onDownloadTrack: (MediaTrack) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onSelectQueueTrack: (MediaTrack) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onLoadLyrics: (MediaTrack) -> Unit,
    onSelectLyricsProvider: (LyricsProvider, MediaTrack) -> Unit,
    onSearchLyricsManually: (MediaTrack, String, String, LyricsProvider) -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenSongInfo: (MediaTrack) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val track = playbackState.currentTrack ?: return
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    // Pages: 0 = Player, 1 = Lyrics (Genius / LrcLib / Embedded), 2 = Interactive Queue
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showTransformSheet by remember { mutableStateOf(false) }

    val palette = rememberArtworkPalette(
        artworkUri = track.artworkUriString,
        artworkResId = track.artworkResId
    )

    // Pre-fetch multi-source lyrics automatically when opening Lyrics page or changing track
    LaunchedEffect(track.id, pagerState.currentPage) {
        if (pagerState.currentPage == 1) {
            onLoadLyrics(track)
        }
    }

    BackHandler {
        if (pagerState.currentPage != 0) {
            scope.launch { pagerState.animateScrollToPage(0) }
        } else {
            onCollapse()
        }
    }

    // Ensure crisp light status-bar icons over the dark ambient player canvas
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    val reduceDynamicBlur = LocalReduceDynamicBlur.current
    val canApplyBackdropBlur = playerBlurBackground && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0E))
            .testTag("now_playing_screen")
    ) {
        // Optional subtle blurred static backdrop (single hero image, disabled in High Performance Mode)
        if (playerBlurBackground && !reduceDynamicBlur) {
            val fallbackRes = safeDrawableResId(track.artworkResId, R.drawable.img_cover_midnight_1794995218900)
            val blurModifier = if (canApplyBackdropBlur) {
                Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .graphicsLayer { alpha = 0.34f }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.18f }
            }
            if (!track.artworkUriString.isNullOrBlank()) {
                val req = rememberSizedImageRequest(track.artworkUriString, 256)
                AsyncImage(
                    model = req,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = painterResource(id = fallbackRes),
                    modifier = blurModifier
                )
            } else {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = blurModifier
                )
            }
        }

        // Dynamic BitChord Album-Art Ambient Vertical Gradient Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.dominant.copy(alpha = 0.84f),
                        0.45f to palette.deepBackdrop.copy(alpha = 0.92f),
                        1.0f to Color(0xFF09090D)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar: Collapse, Mode Segmented Pill (Player / Lyrics / Queue), Overflow Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("now_playing_collapse_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // BitChord Glass Segmented Pill for Player / Lyrics / Queue
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("Player", "Lyrics", "Queue").forEachIndexed { idx, label ->
                            val selected = pagerState.currentPage == idx
                            Surface(
                                shape = CircleShape,
                                color = if (selected) palette.vibrant else Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                    .testTag("now_playing_tab_${label.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.onAccent else Color.White.copy(alpha = 0.80f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("now_playing_more_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add to playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onAddToPlaylist(track)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Song info & Tags") },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenSongInfo(track)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("10-Band Equalizer") },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenEqualizer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Download / Convert") },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onDownloadTrack(track)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isFullBleedMode) "Standard Artwork Card" else "Full-Bleed Artwork") },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onToggleFullBleed()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }

            // Main HorizontalPager: Player | Lyrics | Queue
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> BitChordPlayerMainPage(
                        track = track,
                        playbackState = playbackState,
                        palette = palette,
                        isFullBleedMode = isFullBleedMode,
                        showQualityBadge = showQualityBadge,
                        showSongDnaBadge = showSongDnaBadge,
                        onToggleLike = { onToggleLike(track) },
                        onTogglePlayPause = onTogglePlayPause,
                        onSeekTo = onSeekTo,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onOpenSongInfo = { onOpenSongInfo(track) }
                    )

                    1 -> BitChordLyricsPage(
                        track = track,
                        positionMs = playbackState.positionMs,
                        lyricsState = lyricsState,
                        wordByWordLyrics = wordByWordLyrics,
                        palette = palette,
                        onSelectProvider = { provider -> onSelectLyricsProvider(provider, track) },
                        onSearchManually = { t, a, p -> onSearchLyricsManually(track, t, a, p) },
                        onAdjustOffset = onAdjustLyricsOffset,
                        onResetOffset = onResetLyricsOffset,
                        onSeekTo = onSeekTo
                    )

                    else -> BitChordQueuePage(
                        playbackState = playbackState,
                        palette = palette,
                        onSelectQueueTrack = onSelectQueueTrack,
                        onMoveQueueItem = onMoveQueueItem
                    )
                }
            }

            // Bottom BitChord Glass Action Pills Bar: Lyrics | Queue | Convert | Transform
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitChordPlayerActionPill(
                    icon = Icons.Rounded.Lyrics,
                    label = "Lyrics",
                    selected = pagerState.currentPage == 1,
                    palette = palette,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(if (pagerState.currentPage == 1) 0 else 1)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("np_pill_lyrics")
                )
                BitChordPlayerActionPill(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Queue",
                    selected = pagerState.currentPage == 2,
                    palette = palette,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(if (pagerState.currentPage == 2) 0 else 2)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("np_pill_queue")
                )
                BitChordPlayerActionPill(
                    icon = Icons.Rounded.Transform,
                    label = "Convert",
                    selected = false,
                    palette = palette,
                    onClick = { onConvertOrExtract(track) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("np_pill_convert")
                )
                BitChordPlayerActionPill(
                    icon = Icons.Rounded.Tune,
                    label = "Transform",
                    selected = showTransformSheet,
                    palette = palette,
                    onClick = { showTransformSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("np_pill_transform")
                )
            }
        }
    }

    if (showTransformSheet) {
        AudioTransformAndInfoSheet(
            track = track,
            playbackSpeed = playbackState.playbackSpeed,
            playbackPitch = playbackState.playbackPitch,
            palette = palette,
            onSetSpeed = onSetSpeed,
            onSetPitch = onSetPitch,
            onOpenEqualizer = onOpenEqualizer,
            onOpenFullSongInfo = { onOpenSongInfo(track) },
            onConvertAudio = { onConvertOrExtract(track) },
            onDismiss = { showTransformSheet = false }
        )
    }
}

@Composable
private fun BitChordPlayerMainPage(
    track: MediaTrack,
    playbackState: PlaybackUiState,
    palette: ArtworkPaletteColors,
    isFullBleedMode: Boolean,
    showQualityBadge: Boolean,
    showSongDnaBadge: Boolean,
    onToggleLike: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSongInfo: () -> Unit
) {
    // Spring-scaled rounded album artwork (0.88f paused -> 1.0f playing)
    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying || isFullBleedMode) 1.0f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "now_playing_art_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isFullBleedMode) 12.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Large Hero Rounded Artwork (20.dp corner radius + spring scale, or edge-to-edge Full-Bleed)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(vertical = if (isFullBleedMode) 4.dp else 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val artShape = RoundedCornerShape(if (isFullBleedMode) 12.dp else 20.dp)
            val fallbackRes = safeDrawableResId(track.artworkResId, R.drawable.img_cover_midnight_1794995218900)
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isFullBleedMode) 1.0f else 0.90f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    }
                    .shadow(
                        elevation = 24.dp,
                        shape = artShape,
                        ambientColor = palette.vibrant.copy(alpha = 0.45f),
                        spotColor = palette.vibrant.copy(alpha = 0.55f)
                    )
                    .clip(artShape)
                    .background(Color(0xFF1A1A22)),
                contentAlignment = Alignment.Center
            ) {
                if (!track.artworkUriString.isNullOrBlank()) {
                    val req = rememberSizedImageRequest(track.artworkUriString, 640)
                    AsyncImage(
                        model = req,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = fallbackRes),
                        placeholder = painterResource(id = fallbackRes),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Title, Artist, Quality/Codec Pill & Favorite Heart
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = cleanArtistLabel(track),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("now_playing_like_btn")
                ) {
                    Icon(
                        imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.action_like),
                        tint = if (track.isLiked) palette.vibrant else Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (showQualityBadge || showSongDnaBadge) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showQualityBadge) {
                        Surface(
                            shape = CircleShape,
                            color = palette.vibrant.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, palette.vibrant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSongInfo)
                        ) {
                            Text(
                                text = formatTrackQualityBadge(track),
                                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (playbackState.playbackSpeed != 1.0f || playbackState.playbackPitch != 1.0f) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.2fx", playbackState.playbackSpeed)} / P ${String.format(java.util.Locale.US, "%.2fx", playbackState.playbackPitch)}",
                                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Isolated Leaf Progress Scrubber with Tabular-Numeral Spline Sans Mono
        PlaybackProgressSection(
            positionMs = playbackState.positionMs,
            durationMs = playbackState.durationMs,
            accentColor = palette.vibrant,
            onSeekTo = onSeekTo
        )

        // Transport Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("now_playing_shuffle_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playbackState.shuffleEnabled) palette.vibrant else Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("now_playing_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.action_skip_previous),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            // Dynamic Accent Hero Play/Pause Pill
            Surface(
                shape = CircleShape,
                color = palette.vibrant,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("now_playing_play_pause_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.action_play_pause),
                        tint = palette.onAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            IconButton(
                onClick = onSkipNext,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("now_playing_next_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.action_skip_next),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("now_playing_repeat_btn")
            ) {
                Icon(
                    imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = "Repeat mode",
                    tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                        palette.vibrant
                    } else {
                        Color.White.copy(alpha = 0.58f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Isolated leaf composable for smooth 60fps progress updates without recomposing artwork or backdrop.
 */
@Composable
private fun PlaybackProgressSection(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeekTo: (Long) -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val displayedFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val displayedPositionMs = if (isDragging) {
        (dragFraction * safeDuration).toLong()
    } else {
        positionMs
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = displayedFraction,
            onValueChange = { value ->
                isDragging = true
                dragFraction = value
            },
            onValueChangeFinished = {
                isDragging = false
                onSeekTo((dragFraction * safeDuration).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("now_playing_progress_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayedPositionMs),
                style = TabularMonoTextStyle,
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = formatDuration(durationMs),
                style = TabularMonoTextStyle,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun BitChordPlayerActionPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    palette: ArtworkPaletteColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) palette.vibrant.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.vibrant.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
