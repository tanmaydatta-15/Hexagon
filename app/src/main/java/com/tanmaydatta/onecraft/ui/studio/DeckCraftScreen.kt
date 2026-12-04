/*
 * OneCraft — DeckCraft Offline Slides Studio (PPTX Viewer, Builder, Presenter & Laser Pointer)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SpeakerNotes
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.SlideModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DeckThemeSpec(
    val id: String,
    val label: String,
    val bg: Color,
    val fg: Color,
    val accent: Color
)

private val DeckThemes = listOf(
    DeckThemeSpec("MIDNIGHT", "Midnight", Color(0xFF0F172A), Color.White, Color(0xFF38BDF8)),
    DeckThemeSpec("CRIMSON", "Crimson", Color(0xFF2B0A12), Color.White, Color(0xFFFB7185)),
    DeckThemeSpec("EMERALD", "Emerald", Color(0xFF0A261E), Color.White, Color(0xFF34D399)),
    DeckThemeSpec("PAPER", "Paper", Color(0xFFFAF8F2), Color(0xFF111827), Color(0xFF2563EB))
)

@Composable
fun DeckCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val slides = remember {
        mutableStateListOf(
            SlideModel(
                id = "slide_1",
                title = "OneCraft Presentation",
                body = "• 100% offline PPTX creation & viewing\n• Built-in Presenter Mode with red Laser Pointer\n• One-tap export to .pptx and .pdf",
                speakerNotes = "Welcome audience and introduce offline workflow.",
                themeId = "MIDNIGHT"
            ),
            SlideModel(
                id = "slide_2",
                title = "Key Highlights",
                body = "• Fast OOXML slide parser\n• Custom shapes, images & speaker notes\n• Zero cloud sign-in or watermarks",
                speakerNotes = "Walk through each highlight point.",
                themeId = "CRIMSON"
            )
        )
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var presenterMode by remember { mutableStateOf(false) }
    var showSpeakerNotesInPresenter by remember { mutableStateOf(false) }
    var presenterInkEnabled by remember { mutableStateOf(false) }
    var laserPoint by remember { mutableStateOf<Offset?>(null) }
    val presenterStrokes = remember { mutableStateListOf<List<Offset>>() }
    var activePresenterStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    BackHandler {
        if (presenterMode) {
            presenterMode = false
            laserPoint = null
            presenterStrokes.clear()
        } else {
            onBack()
        }
    }

    fun loadPptx(uri: Uri) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching emptyList<SlideModel>()
                    OfficeDocumentEngine.readPptxBytes(bytes)
                }.getOrDefault(emptyList())
            }
            if (loaded.isNotEmpty()) {
                slides.clear()
                slides.addAll(loaded)
                currentIndex = 0
                Toast.makeText(context, "Loaded ${loaded.size} slide(s)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No slides found in selected PPTX", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(initialUri) {
        initialUri?.let { loadPptx(it) }
    }

    val openPptxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { loadPptx(it) } }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && currentIndex in slides.indices) {
            slides[currentIndex] = slides[currentIndex].copy(imageUriString = uri.toString())
        }
    }

    val activeSlide = slides.getOrElse(currentIndex) { slides.first() }
    val activeTheme = DeckThemes.firstOrNull { it.id == activeSlide.themeId } ?: DeckThemes.first()

    // Full-screen Presenter Mode with Red Laser Pointer & Ink Annotations
    if (presenterMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Presenter • Slide ${currentIndex + 1} / ${slides.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = !presenterInkEnabled,
                            onClick = { presenterInkEnabled = false },
                            label = { Text("Laser") }
                        )
                        FilterChip(
                            selected = presenterInkEnabled,
                            onClick = { presenterInkEnabled = true },
                            label = { Text("Ink") }
                        )
                        IconButton(onClick = { showSpeakerNotesInPresenter = !showSpeakerNotesInPresenter }) {
                            Icon(Icons.Rounded.SpeakerNotes, contentDescription = "Speaker notes", tint = Color.White)
                        }
                        IconButton(onClick = {
                            presenterMode = false
                            laserPoint = null
                            presenterStrokes.clear()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit Presenter", tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .pointerInput(presenterInkEnabled, currentIndex) {
                                detectDragGestures(
                                    onDragStart = { pos ->
                                        if (presenterInkEnabled) {
                                            activePresenterStroke = listOf(pos)
                                        } else {
                                            laserPoint = pos
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (presenterInkEnabled) {
                                            activePresenterStroke = activePresenterStroke + change.position
                                        } else {
                                            laserPoint = change.position
                                        }
                                    },
                                    onDragEnd = {
                                        if (presenterInkEnabled && activePresenterStroke.size >= 2) {
                                            presenterStrokes.add(activePresenterStroke)
                                        }
                                        activePresenterStroke = emptyList()
                                        laserPoint = null
                                    }
                                )
                            }
                    ) {
                        SlidePreviewCard(slide = activeSlide, theme = activeTheme, modifier = Modifier.fillMaxSize())
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            (presenterStrokes + listOf(activePresenterStroke)).forEach { pts ->
                                if (pts.size >= 2) {
                                    val p = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    drawPath(p, Color(0xFFFFD60A), style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            }
                            laserPoint?.let { pt ->
                                drawCircle(Color(0x66FF1744), radius = 26f, center = pt)
                                drawCircle(Color(0xFFFF1744), radius = 10f, center = pt)
                            }
                        }
                    }
                }

                if (showSpeakerNotesInPresenter) {
                    Surface(
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = activeSlide.speakerNotes.ifBlank { "No speaker notes for this slide." },
                            color = Color(0xFFE2E8F0),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = currentIndex > 0,
                        onClick = {
                            currentIndex--
                            presenterStrokes.clear()
                        }
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                        Text("Previous")
                    }
                    OutlinedButton(onClick = { presenterStrokes.clear() }) {
                        Text("Clear Ink")
                    }
                    Button(
                        enabled = currentIndex < slides.lastIndex,
                        onClick = {
                            currentIndex++
                            presenterStrokes.clear()
                        }
                    ) {
                        Text("Next")
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
        return
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("deck_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("DeckCraft Slides", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Slide ${currentIndex + 1} / ${slides.size} • Offline PPTX & Presenter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    openPptxLauncher.launch(
                        arrayOf("application/vnd.openxmlformats-officedocument.presentationml.presentation", "*/*")
                    )
                }) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open PPTX")
                }
                Button(
                    onClick = { presenterMode = true },
                    shape = CircleShape,
                    modifier = Modifier.testTag("deck_present_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Present")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 16:9 Live Slide Preview
            SlidePreviewCard(
                slide = activeSlide,
                theme = activeTheme,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            // Multi-Slide Thumbnail Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(slides, key = { idx, s -> "${s.id}_$idx" }) { idx, slide ->
                    val th = DeckThemes.firstOrNull { it.id == slide.themeId } ?: DeckThemes.first()
                    Surface(
                        onClick = { currentIndex = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = th.bg,
                        border = BorderStroke(
                            if (idx == currentIndex) 2.dp else 1.dp,
                            if (idx == currentIndex) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.size(width = 110.dp, height = 64.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                slide.title,
                                color = th.fg,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Slide ${idx + 1}", color = th.accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            slides.add(
                                SlideModel(
                                    id = "slide_${System.currentTimeMillis()}",
                                    title = "Slide ${slides.size + 1}",
                                    body = "• Key point one\n• Key point two",
                                    themeId = activeSlide.themeId
                                )
                            )
                            currentIndex = slides.lastIndex
                        },
                        modifier = Modifier.testTag("deck_add_slide_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Slide")
                    }
                }
            }

            // Theme Picker + Image + Shapes + Delete
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckThemes.forEach { th ->
                    item {
                        FilterChip(
                            selected = activeSlide.themeId == th.id,
                            onClick = { slides[currentIndex] = activeSlide.copy(themeId = th.id) },
                            label = { Text(th.label) }
                        )
                    }
                }
                item {
                    OutlinedButton(onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Image")
                    }
                }
                listOf("RECT", "CIRCLE", "ARROW").forEach { shapeName ->
                    item {
                        FilterChip(
                            selected = shapeName in activeSlide.shapes,
                            onClick = {
                                val next = if (shapeName in activeSlide.shapes) {
                                    activeSlide.shapes - shapeName
                                } else activeSlide.shapes + shapeName
                                slides[currentIndex] = activeSlide.copy(shapes = next)
                            },
                            label = { Text(shapeName) }
                        )
                    }
                }
                if (slides.size > 1) {
                    item {
                        OutlinedButton(onClick = {
                            slides.removeAt(currentIndex)
                            currentIndex = currentIndex.coerceIn(0, slides.lastIndex)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = activeSlide.title,
                onValueChange = { slides[currentIndex] = activeSlide.copy(title = it) },
                label = { Text("Slide Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = activeSlide.body,
                onValueChange = { slides[currentIndex] = activeSlide.copy(body = it) },
                label = { Text("Slide Bullet Points / Body") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = activeSlide.speakerNotes,
                onValueChange = { slides[currentIndex] = activeSlide.copy(speakerNotes = it) },
                label = { Text("Speaker Notes (Shown in Presenter Mode)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Export Actions (.pptx & .pdf)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val name = "DeckCraft_${System.currentTimeMillis() % 10000}.pptx"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.writePptxBytes(slides.toList())
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context, name, DocumentRepository.mimeForExtension("pptx"), bytes
                                )
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, name)
                                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "PPTX save failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("deck_export_pptx_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .pptx")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val name = "DeckCraft_${System.currentTimeMillis() % 10000}.pdf"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.renderSlidesToPdfBytes(slides.toList())
                                OneCraftStorageExporter.saveBytesToDocuments(context, name, "application/pdf", bytes)
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, name)
                                Toast.makeText(context, "Exported $name", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "PDF export failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("deck_export_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PPT to PDF")
                }
            }
        }
    }
}

@Composable
private fun SlidePreviewCard(
    slide: SlideModel,
    theme: DeckThemeSpec,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = theme.bg,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Optional Shapes decorative layer
            if (slide.shapes.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if ("RECT" in slide.shapes) {
                        drawRect(
                            color = theme.accent.copy(alpha = 0.25f),
                            topLeft = Offset(size.width * 0.68f, size.height * 0.16f),
                            size = Size(size.width * 0.26f, size.height * 0.26f),
                            style = Stroke(width = 4f)
                        )
                    }
                    if ("CIRCLE" in slide.shapes) {
                        drawCircle(
                            color = theme.accent.copy(alpha = 0.22f),
                            radius = size.minDimension * 0.18f,
                            center = Offset(size.width * 0.82f, size.height * 0.72f)
                        )
                    }
                    if ("ARROW" in slide.shapes) {
                        val y = size.height * 0.85f
                        drawLine(theme.accent, Offset(size.width * 0.08f, y), Offset(size.width * 0.45f, y), strokeWidth = 5f)
                        drawLine(theme.accent, Offset(size.width * 0.41f, y - 10f), Offset(size.width * 0.45f, y), strokeWidth = 5f)
                        drawLine(theme.accent, Offset(size.width * 0.41f, y + 10f), Offset(size.width * 0.45f, y), strokeWidth = 5f)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = slide.title,
                        color = theme.fg,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.body,
                        color = theme.fg.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!slide.imageUriString.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(slide.imageUriString),
                        contentDescription = "Slide image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 110.dp, height = 110.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}
