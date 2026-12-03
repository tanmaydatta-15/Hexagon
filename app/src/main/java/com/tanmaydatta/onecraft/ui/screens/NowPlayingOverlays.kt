/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Synced blurred lyrics animation & queue UI inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0)
 * and upstream lyrics motion concepts by binimum.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.LyricsProvider
import com.tanmaydatta.onecraft.metadata.LyricsTransliterator
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.ui.components.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.components.OneCraftThickSlider
import com.tanmaydatta.onecraft.ui.components.TrackArtwork
import com.tanmaydatta.onecraft.ui.components.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.components.formatBytes
import com.tanmaydatta.onecraft.ui.components.formatDuration
import com.tanmaydatta.onecraft.ui.components.formatTrackQualityBadge
import com.tanmaydatta.onecraft.ui.theme.ArtworkPaletteColors
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.LocalReduceDynamicBlur
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import java.util.Locale

/**
 * Full-screen BitChord Lyrics surface (Page 2):
 * Large bold white active lines with dimmed & softly blurred inactive lines,
 * underlined provider attribution ("Lyrics by Genius / LrcLib"), provider pills,
 * manual search override, and sync offset controls.
 */
@Composable
fun OneCraftLyricsPage(
    track: MediaTrack,
    positionMs: Long,
    lyricsState: LyricsUiState,
    wordByWordLyrics: Boolean,
    blurUnfocusedLyrics: Boolean = true,
    palette: ArtworkPaletteColors,
    onSelectProvider: (LyricsProvider) -> Unit,
    onSearchManually: (String, String, LyricsProvider) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchDialog by remember { mutableStateOf(false) }
    var showProviderSheet by remember { mutableStateOf(false) }
    var showRomanized by remember(track.id) { mutableStateOf(false) }
    val activeResult = lyricsState.activeResult
    val effectivePosMs = (positionMs + lyricsState.syncOffsetMs).coerceAtLeast(0L)
    val reduceAnimation = LocalReduceAnimation.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current

    // Exact PDF Page 1: Clean full-bleed lyrics body with floating bottom-left Provider (🌐)
    // and floating bottom-right Romanized (文A) circular controls above the attribution footer.
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
            .testTag("now_playing_lyrics_page")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                lyricsState.isLoading && activeResult == null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Fetching ${lyricsState.activeProvider.label} lyrics…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                activeResult != null && activeResult.isSynced && activeResult.lines.isNotEmpty() -> {
                    val lines = activeResult.lines
                    val reduceBlur = LocalReduceDynamicBlur.current
                    val shouldBlurInactive = blurUnfocusedLyrics && !reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val activeIndex = remember(effectivePosMs, lines) {
                        var idx = 0
                        for (i in lines.indices) {
                            if (lines[i].timeMs <= effectivePosMs) idx = i else break
                        }
                        idx
                    }
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIndex) {
                        runCatching {
                            val target = (activeIndex - 2).coerceAtLeast(0)
                            if (reduceAnimation) {
                                listState.scrollToItem(target)
                            } else {
                                listState.animateScrollToItem(target)
                            }
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        itemsIndexed(
                            items = lines,
                            key = { idx, line -> "${idx}_${line.timeMs}" }
                        ) { idx, line ->
                            val isCurrent = idx == activeIndex
                            val distance = kotlin.math.abs(idx - activeIndex)
                            val targetAlpha = when {
                                isCurrent -> 1f
                                distance == 1 -> 0.44f
                                distance == 2 -> 0.28f
                                else -> 0.18f
                            }
                            val textColor by animateColorAsState(
                                targetValue = if (isCurrent) Color.White else Color.White.copy(alpha = targetAlpha),
                                animationSpec = tween(if (reduceAnimation) 0 else 220),
                                label = "lyric_color_$idx"
                            )
                            val lineScale by animateFloatAsState(
                                targetValue = if (isCurrent || reduceAnimation) 1.0f else 0.95f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "lyric_scale_$idx"
                            )
                            val lineModifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .then(
                                    if (!isCurrent && shouldBlurInactive) {
                                        Modifier.blur(if (distance >= 2) 2.5.dp else 1.4.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSeekTo(line.timeMs)
                                }
                                .padding(vertical = 2.dp)

                            val romanizedLine = remember(line.text, showRomanized) {
                                if (showRomanized && LyricsTransliterator.hasNonLatinScript(line.text)) {
                                    LyricsTransliterator.romanize(line.text)
                                } else null
                            }

                            Column(modifier = lineModifier) {
                                if (isCurrent && wordByWordLyrics) {
                                    val nextTime = lines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4000L)
                                    val lineSpan = (nextTime - line.timeMs).coerceAtLeast(600L)
                                    val fraction = ((effectivePosMs - line.timeMs).toFloat() / lineSpan.toFloat()).coerceIn(0f, 1f)
                                    val words = remember(line.text) { line.text.split(" ") }
                                    val litCount = ((words.size * fraction).toInt() + 1).coerceIn(1, words.size)
                                    val styled = buildAnnotatedString {
                                        words.forEachIndexed { wIdx, w ->
                                            withStyle(
                                                SpanStyle(
                                                    color = if (wIdx < litCount) Color.White else Color.White.copy(alpha = 0.46f),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append(w)
                                                if (wIdx < words.lastIndex) append(" ")
                                            }
                                        }
                                    }
                                    Text(
                                        text = styled,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = 26.sp,
                                            lineHeight = 34.sp,
                                            letterSpacing = (-0.4).sp
                                        )
                                    )
                                } else {
                                    Text(
                                        text = line.text,
                                        style = if (isCurrent) {
                                            MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 26.sp,
                                                lineHeight = 34.sp,
                                                letterSpacing = (-0.4).sp
                                            )
                                        } else {
                                            MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 22.sp,
                                                lineHeight = 30.sp,
                                                letterSpacing = (-0.3).sp
                                            )
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                }
                                if (!romanizedLine.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = romanizedLine,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = if (isCurrent) 15.sp else 13.sp,
                                            lineHeight = 20.sp
                                        ),
                                        fontWeight = FontWeight.Medium,
                                        color = if (isCurrent) Color(0xFF30D158) else Color.White.copy(alpha = targetAlpha * 0.85f)
                                    )
                                }
                            }
                        }

                        // Exact PDF Page 1 underlined provider attribution at end of lyrics
                        item(key = "lyrics_attribution_footer") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeResult.attribution.ifBlank { "Lyrics by ${lyricsState.activeProvider.label}" },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = Color.White.copy(alpha = 0.56f),
                                modifier = Modifier.padding(top = 4.dp, bottom = 52.dp)
                            )
                        }
                    }
                }

                activeResult != null && activeResult.plainText.isNotBlank() -> {
                    val plainLines = remember(activeResult.plainText) { activeResult.plainText.lines() }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        plainLines.forEach { rawLine ->
                            if (rawLine.isBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                            } else {
                                Text(
                                    text = rawLine,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 31.sp,
                                        letterSpacing = (-0.2).sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                                if (showRomanized && LyricsTransliterator.hasNonLatinScript(rawLine)) {
                                    Text(
                                        text = LyricsTransliterator.romanize(rawLine),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF30D158).copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = activeResult.attribution.ifBlank { "Lyrics by ${lyricsState.activeProvider.label}" },
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = TextDecoration.Underline
                            ),
                            color = Color.White.copy(alpha = 0.56f)
                        )
                        Spacer(modifier = Modifier.height(62.dp))
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.50f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = lyricsState.errorMessage ?: "No lyrics loaded for \"${track.title}\".",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showSearchDialog = true },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Search Lyrics", fontWeight = FontWeight.SemiBold)
                            }
                            if (lyricsState.activeProvider != LyricsProvider.GENIUS) {
                                OutlinedButton(
                                    onClick = { onSelectProvider(LyricsProvider.GENIUS) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text("Try Genius")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Exact PDF Page 1 Floating Bottom Controls: Bottom-Left Provider (🌐) & Bottom-Right Romanized (文A)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showProviderSheet = true
                    }
                    .testTag("lyrics_provider_picker_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Choose lyrics provider",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (lyricsState.syncOffsetMs != 0L) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.34f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetOffset()
                        }
                ) {
                    Text(
                        text = String.format(Locale.US, "Offset %+.1fs", lyricsState.syncOffsetMs / 1000f),
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (showRomanized) Color.White else Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showRomanized = !showRomanized
                    }
                    .testTag("lyrics_romanize_toggle_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "文A",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (showRomanized) Color.Black else Color.White
                    )
                }
            }
        }
    }

    if (showProviderSheet) {
        ChooseLyricsProviderSheet(
            lyricsState = lyricsState,
            onSelectProvider = { provider ->
                showProviderSheet = false
                onSelectProvider(provider)
            },
            onOpenManualSearch = {
                showProviderSheet = false
                showSearchDialog = true
            },
            onDismiss = { showProviderSheet = false }
        )
    }

    if (showSearchDialog) {
        var titleInput by remember(track.id) {
            mutableStateOf(lyricsState.customQueryTitle.ifBlank { track.title })
        }
        var artistInput by remember(track.id) {
            mutableStateOf(
                lyricsState.customQueryArtist.ifBlank {
                    track.artist.takeUnless { it.equals("<unknown>", true) }.orEmpty()
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search ${lyricsState.activeProvider.label} Lyrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Track title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artistInput,
                        onValueChange = { artistInput = it },
                        label = { Text("Artist (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSearchDialog = false
                        onSearchManually(titleInput, artistInput, lyricsState.activeProvider)
                    },
                    shape = CircleShape
                ) {
                    Text("Search")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Interactive reorderable playback queue page with Up/Down reorder handles wired directly
 * into Media3 [MediaController.moveMediaItem] via [onMoveQueueItem].
 */
@Composable
fun OneCraftQueuePage(
    playbackState: PlaybackUiState,
    palette: ArtworkPaletteColors,
    autoPlaySimilar: Boolean = true,
    onToggleAutoPlaySimilar: (Boolean) -> Unit = {},
    onSelectQueueTrack: (MediaTrack) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItems: (Set<Int>) -> Unit = {},
    onClearQueue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val queue = playbackState.queue
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIndices by remember(queue.size) { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .testTag("now_playing_queue_page")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Playing Queue",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${queue.size} tracks",
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.64f)
                )
            }
            if (queue.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = if (selectionMode) Color.White else Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIndices = emptySet()
                        }
                        .testTag("queue_select_btn")
                ) {
                    Text(
                        text = if (selectionMode) "Done" else "Select",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectionMode) Color.Black else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectionMode = false
                            selectedIndices = emptySet()
                            onClearQueue()
                        }
                        .testTag("queue_clear_btn")
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (selectionMode && selectedIndices.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFF453A).copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onRemoveQueueItems(selectedIndices)
                        selectedIndices = emptySet()
                        selectionMode = false
                    }
                    .testTag("queue_remove_selected_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remove ${selectedIndices.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(
                items = queue,
                key = { idx, item -> "q_${idx}_${item.id}" }
            ) { idx, item ->
                val isCurrent = idx == playbackState.currentIndex || item.id == playbackState.currentTrack?.id
                val isSelected = idx in selectedIndices
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isSelected -> Color(0xFF30D158).copy(alpha = 0.24f)
                        isCurrent -> Color.White.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.08f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (selectionMode) {
                                selectedIndices = if (isSelected) selectedIndices - idx else selectedIndices + idx
                            } else {
                                onSelectQueueTrack(item)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) Color(0xFF30D158) else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(22.dp)
                            )
                        }
                        Box(contentAlignment = Alignment.Center) {
                            TrackArtwork(
                                track = item,
                                cornerRadius = 10.dp,
                                decodeSizePx = 128,
                                modifier = Modifier.size(44.dp)
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.45f)),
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
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cleanArtistLabel(item)} • ${formatDuration(item.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!selectionMode) {
                            IconButton(
                                onClick = { onMoveQueueItem(idx, idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier
                                    .size(34.dp)
                                    .alpha(if (idx > 0) 1f else 0.25f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveQueueItem(idx, idx + 1) },
                                enabled = idx < queue.lastIndex,
                                modifier = Modifier
                                    .size(34.dp)
                                    .alpha(if (idx < queue.lastIndex) 1f else 0.25f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // AutoPlay footer card inside queue
            item(key = "queue_autoplay_footer") {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AutoPlay",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Similar local music will keep playing",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.66f)
                            )
                        }
                        OneCraftSwitch(
                            checked = autoPlaySimilar,
                            onCheckedChange = onToggleAutoPlaySimilar,
                            modifier = Modifier.testTag("queue_autoplay_switch")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Audio Transform & Real-Time Codec Info Modal Bottom Sheet:
 * Speed (0.5x–2.0x), Pitch (0.5x–1.5x), Equalizer shortcut, and Codec / Bitrate / Format readout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioTransformAndInfoSheet(
    track: MediaTrack,
    playbackSpeed: Float,
    playbackPitch: Float,
    palette: ArtworkPaletteColors,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFullSongInfo: () -> Unit,
    onConvertAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio & Output",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onSetSpeed(1.0f)
                        onSetPitch(1.0f)
                    }
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = "Reset speed and pitch",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Real-time Codec & Telemetry Readout Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTrackQualityBadge(track),
                            style = TabularMonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append(formatDuration(track.durationMs))
                                if (track.sizeBytes > 0L) {
                                    append(" • ").append(formatBytes(track.sizeBytes))
                                }
                            },
                            style = TabularMonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "MIME: ${track.mimeType.ifBlank { "audio/*" }} • Source: ${track.source.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Playback Speed Slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Playback Speed", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = String.format(Locale.US, "%.2fx", playbackSpeed),
                        style = TabularMonoTextStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                OneCraftThickSlider(
                    value = playbackSpeed,
                    onValueChange = { onSetSpeed((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..2.0f
                )
            }

            // Playback Pitch Slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pitch Shift", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = String.format(Locale.US, "%.2fx", playbackPitch),
                        style = TabularMonoTextStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                OneCraftThickSlider(
                    value = playbackPitch,
                    onValueChange = { onSetPitch((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..1.5f
                )
            }

            // Quick Actions Row: EQ, Convert, Tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenEqualizer()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("EQ", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onConvertAudio()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Convert", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenFullSongInfo()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Tags", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    remainingMs: Long,
    endOfTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var customMinutes by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val statusText = when {
                        endOfTrack -> "Active: Pause at end of current track"
                        remainingMs > 0L -> "Active: ${formatDuration(remainingMs)} remaining"
                        else -> "Pause playback automatically"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { mins ->
                    FilledTonalButton(
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_timer_${mins}m")
                    ) {
                        Text("${mins}m", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { next -> customMinutes = next.filter { it.isDigit() }.take(3) },
                    label = { Text("Custom minutes") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val mins = customMinutes.toIntOrNull()
                        if (mins != null && mins > 0) {
                            onSelectMinutes(mins)
                            onDismiss()
                        }
                    },
                    enabled = (customMinutes.toIntOrNull() ?: 0) > 0,
                    shape = CircleShape
                ) {
                    Text("Set")
                }
            }

            OutlinedButton(
                onClick = {
                    onSelectEndOfTrack()
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sleep_timer_end_of_track")
            ) {
                Text("End of current track", fontWeight = FontWeight.SemiBold)
            }

            if (remainingMs > 0L || endOfTrack) {
                TextButton(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_timer_cancel")
                ) {
                    Text("Cancel active timer", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseLyricsProviderSheet(
    lyricsState: LyricsUiState,
    onSelectProvider: (LyricsProvider) -> Unit,
    onOpenManualSearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Choose lyrics provider",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LyricsProvider.entries.forEachIndexed { idx, provider ->
                        val isActive = lyricsState.activeProvider == provider
                        val result = lyricsState.results[provider]
                        val hasResult = result != null && (result.lines.isNotEmpty() || result.plainText.isNotBlank())
                        val statusText = when {
                            isActive && hasResult -> "Current provider"
                            hasResult -> "Available"
                            isActive && lyricsState.isLoading -> "Searching…"
                            isActive -> "Lyrics not found"
                            else -> "Tap to fetch"
                        }
                        val statusColor = when {
                            isActive && hasResult -> Color(0xFF30D158)
                            hasResult -> MaterialTheme.colorScheme.onSurfaceVariant
                            isActive && !lyricsState.isLoading -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val displayName = when (provider) {
                            LyricsProvider.LRCLIB -> "LRCLIB (Synced LRC)"
                            LyricsProvider.GENIUS -> "Genius"
                            LyricsProvider.EMBEDDED -> "Embedded ID3 / Vorbis Tags"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectProvider(provider)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("lyrics_provider_${provider.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColor
                                )
                            }
                            if (isActive && hasResult) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Active provider",
                                    tint = Color(0xFF30D158),
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isActive && !lyricsState.isLoading) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Not found",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < LyricsProvider.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenManualSearch()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lyrics_manual_search_btn")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Search manually", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsOffsetBottomSheet(
    syncOffsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Lyrics Sync Offset",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = String.format(Locale.US, "%+.1f s", syncOffsetMs / 1000f),
                style = TabularMonoTextStyle.copy(fontSize = 30.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustOffset(-100L)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lyrics_sheet_offset_minus")
                ) {
                    Text("-0.1s", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onResetOffset()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lyrics_sheet_offset_reset")
                ) {
                    Text("Reset", fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustOffset(100L)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lyrics_sheet_offset_plus")
                ) {
                    Text("+0.1s", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

