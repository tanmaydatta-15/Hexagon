/*
 * Zero Play — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Full-screen ambient Now Playing & synced Lyrics layout inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cleanArtistLabel
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTrackQualityBadge
import com.example.ui.components.rememberSizedImageRequest
import com.example.ui.components.safeDrawableResId
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.LocalDisableBlendEffects
import com.example.ui.theme.LocalReduceAnimation
import com.example.ui.theme.LocalReduceDynamicBlur
import com.example.ui.theme.TabularMonoTextStyle
import com.example.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    isFullBleedMode: Boolean = false,
    playerBlurBackground: Boolean = true,
    showQualityBadge: Boolean = true,
    showSongDnaBadge: Boolean = true,
    wordByWordLyrics: Boolean = true,
    blurUnfocusedLyrics: Boolean = true,
    showTotalDuration: Boolean = false,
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
    val context = LocalContext.current
    val view = LocalView.current

    // Pages: 0 = Player Cover Art, 1 = Full-Screen Synced Lyrics (Page 2), 2 = Up Next Queue
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showTransformSheet by remember { mutableStateOf(false) }

    // Real system AudioManager music stream volume
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVol = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
        mutableFloatStateOf((current.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f))
    }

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

    // Light status bar icons over dark ambient Now Playing canvas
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
    val disableBlendEffects = LocalDisableBlendEffects.current
    val canApplyBackdropBlur = playerBlurBackground && !reduceDynamicBlur && !disableBlendEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
            .testTag("now_playing_screen")
    ) {
        // Artwork blurred ambient backdrop
        if (playerBlurBackground && !reduceDynamicBlur && !disableBlendEffects) {
            val fallbackRes = safeDrawableResId(track.artworkResId, R.drawable.img_cover_midnight_1794995218900)
            val blurModifier = if (canApplyBackdropBlur) {
                Modifier
                    .fillMaxSize()
                    .blur(54.dp)
                    .graphicsLayer { alpha = 0.40f }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.20f }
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

        // Artwork-tinted ambient vertical wash (pure neutral charcoal if blend effects are disabled)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (disableBlendEffects) {
                        Brush.verticalGradient(listOf(Color(0xFF141417), Color(0xFF070709)))
                    } else {
                        Brush.verticalGradient(
                            0.0f to palette.dominant.copy(alpha = 0.80f),
                            0.48f to palette.deepBackdrop.copy(alpha = 0.90f),
                            1.0f to Color(0xFF0B0B0E)
                        )
                    }
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Exact Page 2 Top Drag Pill (tap collapses player)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCollapse)
                    .padding(top = 8.dp, bottom = 6.dp)
                    .testTag("now_playing_collapse_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.36f))
                )
            }

            // Compact Track Header (visible on Lyrics & Queue pages — exact Page 2 top bar!)
            AnimatedContent(
                targetState = pagerState.currentPage != 0,
                label = "np_header_mode"
            ) { showCompactHeader ->
                if (showCompactHeader) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            track = track,
                            cornerRadius = 10.dp,
                            decodeSizePx = 144,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { scope.launch { pagerState.animateScrollToPage(0) } }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { scope.launch { pagerState.animateScrollToPage(0) } }
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cleanArtistLabel(track),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CircularWhiteTranslucentIcon(
                            icon = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_like),
                            iconTint = Color.White,
                            onClick = { onToggleLike(track) },
                            modifier = Modifier.testTag("now_playing_like_btn")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box {
                            CircularWhiteTranslucentIcon(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                iconTint = Color.White,
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("now_playing_more_btn")
                            )
                            NowPlayingOverflowMenu(
                                expanded = showOverflowMenu,
                                isFullBleedMode = isFullBleedMode,
                                onDismiss = { showOverflowMenu = false },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onOpenSongInfo = { onOpenSongInfo(track) },
                                onOpenEqualizer = onOpenEqualizer,
                                onOpenTransform = { showTransformSheet = true },
                                onConvertOrExtract = { onConvertOrExtract(track) },
                                onDownloadTrack = { onDownloadTrack(track) },
                                onToggleFullBleed = onToggleFullBleed,
                                onOpenSettings = onOpenSettings
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Main HorizontalPager: 0 = Cover Art, 1 = Full-Screen Synced Lyrics (Page 2), 2 = Up Next Queue
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> BitChordCoverArtPage(
                        track = track,
                        isPlaying = playbackState.isPlaying,
                        isFullBleedMode = isFullBleedMode,
                        palette = palette,
                        showOverflowMenu = showOverflowMenu,
                        onShowOverflowMenu = { showOverflowMenu = it },
                        onToggleLike = { onToggleLike(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onOpenSongInfo = { onOpenSongInfo(track) },
                        onOpenEqualizer = onOpenEqualizer,
                        onOpenTransform = { showTransformSheet = true },
                        onConvertOrExtract = { onConvertOrExtract(track) },
                        onDownloadTrack = { onDownloadTrack(track) },
                        onToggleFullBleed = onToggleFullBleed,
                        onOpenSettings = onOpenSettings
                    )

                    1 -> BitChordLyricsPage(
                        track = track,
                        positionMs = playbackState.positionMs,
                        lyricsState = lyricsState,
                        wordByWordLyrics = wordByWordLyrics,
                        blurUnfocusedLyrics = blurUnfocusedLyrics,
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

            // Persistent Page 2 Bottom Dock: Scrubber + Quality pill, Transport, Volume Slider, 3 Bottom Icons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Slim White Progress Scrubber (0:35  🎧 High quality  -1:27 / total)
                BitChordScrubberSection(
                    positionMs = playbackState.positionMs,
                    durationMs = playbackState.durationMs,
                    qualityLabel = if (showQualityBadge) formatTrackQualityBadge(track) else "",
                    showTotalDuration = showTotalDuration,
                    onSeekTo = onSeekTo,
                    onTapQualityBadge = { onOpenSongInfo(track) }
                )

                // 2. Centered Transport Row (Shuffle | Prev | Play/Pause | Next | Repeat)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("now_playing_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) Color.White else Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.size(20.dp)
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
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("now_playing_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.action_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(46.dp)
                        )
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
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("now_playing_repeat_btn")
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat mode",
                            tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                Color.White
                            } else {
                                Color.White.copy(alpha = 0.42f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3. Real System AudioManager Volume Slider Row (Page 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeDown,
                        contentDescription = "Volume down",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                    WhiteSlimPillTrack(
                        fraction = volumeFraction,
                        onFractionChange = { next ->
                            volumeFraction = next.coerceIn(0f, 1f)
                            val targetStep = (volumeFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                            runCatching {
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .testTag("now_playing_volume_slider")
                    )
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Volume up",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // 4. Exact Page 2 Bottom 3-Action Row: Lyrics Pill | Output ("This phone") | Queue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val lyricsActive = pagerState.currentPage == 1
                    Surface(
                        shape = CircleShape,
                        color = if (lyricsActive) Color.White else Color.Transparent,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage(if (lyricsActive) 0 else 1)
                                }
                            }
                            .testTag("np_pill_lyrics")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = "Lyrics",
                                tint = if (lyricsActive) Color.Black else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showTransformSheet = true }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("np_pill_transform")
                    ) {
                        Icon(
                            imageVector = if (showSongDnaBadge) Icons.Rounded.SpeakerGroup else Icons.Rounded.Tune,
                            contentDescription = "Output & Audio Transform",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "This phone",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }

                    val queueActive = pagerState.currentPage == 2
                    Surface(
                        shape = CircleShape,
                        color = if (queueActive) Color.White else Color.Transparent,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage(if (queueActive) 0 else 2)
                                }
                            }
                            .testTag("np_pill_queue")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = if (queueActive) Color.Black else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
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
private fun BitChordCoverArtPage(
    track: MediaTrack,
    isPlaying: Boolean,
    isFullBleedMode: Boolean,
    palette: ArtworkPaletteColors,
    showOverflowMenu: Boolean,
    onShowOverflowMenu: (Boolean) -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenSongInfo: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTransform: () -> Unit,
    onConvertOrExtract: () -> Unit,
    onDownloadTrack: () -> Unit,
    onToggleFullBleed: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val reduceAnimation = LocalReduceAnimation.current
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying || isFullBleedMode || reduceAnimation) 1.0f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "now_playing_art_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isFullBleedMode) 12.dp else 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            contentAlignment = Alignment.Center
        ) {
            val artShape = RoundedCornerShape(if (isFullBleedMode) 14.dp else 20.dp)
            val fallbackRes = safeDrawableResId(track.artworkResId, R.drawable.img_cover_midnight_1794995218900)
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isFullBleedMode) 1.0f else 0.94f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    }
                    .shadow(
                        elevation = 24.dp,
                        shape = artShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.65f)
                    )
                    .clip(artShape)
                    .background(Color(0xFF1C1C1E)),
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

        // Title, Artist + Circular Favorite & Overflow pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        letterSpacing = (-0.4).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanArtistLabel(track),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            CircularWhiteTranslucentIcon(
                icon = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.action_like),
                iconTint = Color.White,
                onClick = onToggleLike,
                modifier = Modifier.testTag("now_playing_like_btn")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box {
                CircularWhiteTranslucentIcon(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More options",
                    iconTint = Color.White,
                    onClick = { onShowOverflowMenu(true) },
                    modifier = Modifier.testTag("now_playing_more_btn")
                )
                NowPlayingOverflowMenu(
                    expanded = showOverflowMenu,
                    isFullBleedMode = isFullBleedMode,
                    onDismiss = { onShowOverflowMenu(false) },
                    onAddToPlaylist = onAddToPlaylist,
                    onOpenSongInfo = onOpenSongInfo,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenTransform = onOpenTransform,
                    onConvertOrExtract = onConvertOrExtract,
                    onDownloadTrack = onDownloadTrack,
                    onToggleFullBleed = onToggleFullBleed,
                    onOpenSettings = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun CircularWhiteTranslucentIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun NowPlayingOverflowMenu(
    expanded: Boolean,
    isFullBleedMode: Boolean,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenSongInfo: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTransform: () -> Unit,
    onConvertOrExtract: () -> Unit,
    onDownloadTrack: () -> Unit,
    onToggleFullBleed: () -> Unit,
    onOpenSettings: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Add to playlist") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
            onClick = { onDismiss(); onAddToPlaylist() }
        )
        DropdownMenuItem(
            text = { Text("Song info & Tags") },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            onClick = { onDismiss(); onOpenSongInfo() }
        )
        DropdownMenuItem(
            text = { Text("Equalizer") },
            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
            onClick = { onDismiss(); onOpenEqualizer() }
        )
        DropdownMenuItem(
            text = { Text("Speed & Pitch") },
            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
            onClick = { onDismiss(); onOpenTransform() }
        )
        DropdownMenuItem(
            text = { Text("Convert / Extract Audio") },
            leadingIcon = { Icon(Icons.Rounded.Transform, contentDescription = null) },
            onClick = { onDismiss(); onConvertOrExtract() }
        )
        DropdownMenuItem(
            text = { Text("Download / Save Copy") },
            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
            onClick = { onDismiss(); onDownloadTrack() }
        )
        DropdownMenuItem(
            text = { Text(if (isFullBleedMode) "Standard cover art" else "Full-screen cover art") },
            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
            onClick = { onDismiss(); onToggleFullBleed() }
        )
        DropdownMenuItem(
            text = { Text("Settings") },
            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
            onClick = { onDismiss(); onOpenSettings() }
        )
    }
}

@Composable
private fun BitChordScrubberSection(
    positionMs: Long,
    durationMs: Long,
    qualityLabel: String,
    showTotalDuration: Boolean,
    onSeekTo: (Long) -> Unit,
    onTapQualityBadge: () -> Unit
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
    val remainingMs = (durationMs - displayedPositionMs).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        WhiteSlimPillTrack(
            fraction = displayedFraction,
            onFractionChange = { next ->
                isDragging = true
                dragFraction = next
            },
            onDragEnd = {
                isDragging = false
                onSeekTo((dragFraction * safeDuration).toLong())
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .testTag("now_playing_progress_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(displayedPositionMs),
                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.65f)
            )

            if (qualityLabel.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTapQualityBadge)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = qualityLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }

            Text(
                text = if (showTotalDuration) formatDuration(durationMs) else "-${formatDuration(remainingMs)}",
                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun WhiteSlimPillTrack(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(next)
                    onDragEnd()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, _ ->
                    change.consume()
                    val next = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(next)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
        ) {
            val radius = size.height / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                cornerRadius = CornerRadius(radius, radius)
            )
            val fillWidth = (size.width * clamped).coerceAtLeast(size.height)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset.Zero,
                size = Size(fillWidth.coerceAtMost(size.width), size.height),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
