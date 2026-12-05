/*
 * OneCraft — DeckCraft Offline Presentation Studio (.pptx Editor, Presenter & PDF Export)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PptThemePreset
import com.tanmaydatta.onecraft.docs.SlideModel
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DeckCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var deckTitle by remember { mutableStateOf("OneCraft Presentation") }
    val slides = remember {
        mutableStateListOf(
            SlideModel(
                title = "OneCraft Offline Workspace",
                bullets = listOf(
                    "Fast offline presentations in pure .pptx format",
                    "Live presenter mode with laser ink annotations",
                    "Zero cloud lock-in, zero sign-in prompts"
                ),
                speakerNotes = "Welcome to DeckCraft Presenter."
            ),
            SlideModel(
                title = "Key Architecture Highlights",
                bullets = listOf(
                    "Instant Widescreen 16:9 PDF export",
                    "4 built-in curated slide themes",
                    "Works seamlessly with PdfCraft & WordCraft"
                ),
                speakerNotes = "Highlight offline reliability."
            )
        )
    }
    var selectedSlideIndex by remember { mutableIntStateOf(0) }
    var themePreset by remember { mutableStateOf(PptThemePreset.MIDNIGHT) }
    var isPresenterMode by remember { mutableStateOf(false) }

    BackHandler {
        if (isPresenterMode) isPresenterMode = false else onBack()
    }

    LaunchedEffect(initialUri) {
        val u = initialUri ?: return@LaunchedEffect
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return@runCatching null
                OfficeDocumentEngine.readPptxBytes(bytes)
            }.getOrNull()
        }
        if (!parsed.isNullOrEmpty()) {
            slides.clear()
            slides.addAll(parsed)
            selectedSlideIndex = 0
            deckTitle = u.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: deckTitle
        }
    }

    val openPptxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                    OfficeDocumentEngine.readPptxBytes(bytes)
                }.getOrNull()
            }
            if (!loaded.isNullOrEmpty()) {
                slides.clear()
                slides.addAll(loaded)
                selectedSlideIndex = 0
                deckTitle = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Loaded Deck"
                Toast.makeText(context, "Loaded ${loaded.size} slides", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not parse .pptx file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (isPresenterMode) {
        DeckPresenterModeOverlay(
            slides = slides.toList(),
            initialIndex = selectedSlideIndex,
            theme = themePreset,
            onExit = { idx ->
                selectedSlideIndex = idx
                isPresenterMode = false
            }
        )
        return
    }

    val currentIdx = selectedSlideIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val currentSlide = slides.getOrNull(currentIdx) ?: SlideModel("Slide 1", emptyList())

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("deck_craft_screen"),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("deck_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("DeckCraft Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("${slides.size} slides • ${themePreset.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {
                    openPptxLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                            "application/octet-stream"
                        )
                    )
                }) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open PPTX")
                }
                Button(
                    onClick = { isPresenterMode = true },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("deck_present_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Present")
                }
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(deckTitle).ifBlank { "OneCraft_Deck" }
                            val fileName = "$safe.pptx"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.writePptxBytes(slides.toList(), themePreset)
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context, fileName, DocumentRepository.mimeForExtension("pptx"), bytes
                                )
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                Toast.makeText(context, "Saved $fileName", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("deck_export_pptx_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save .pptx")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(deckTitle).ifBlank { "OneCraft_Deck" }
                            val fileName = "${safe}_Slides.pdf"
                            val res = withContext(Dispatchers.IO) {
                                val pdfBytes = OfficeDocumentEngine.renderSlidesToPdfBytes(slides.toList(), themePreset)
                                OneCraftStorageExporter.saveBytesToDocuments(context, fileName, "application/pdf", pdfBytes)
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                Toast.makeText(context, "Saved $fileName", Toast.LENGTH_SHORT).show()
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
                    Text("Export .pdf")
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
            OutlinedTextField(
                value = deckTitle,
                onValueChange = { deckTitle = it },
                label = { Text("Presentation Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Theme Picker
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(PptThemePreset.entries) { _, preset ->
                    FilterChip(
                        selected = themePreset == preset,
                        onClick = { themePreset = preset },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.bgHex))
                            )
                        },
                        label = { Text(preset.label) }
                    )
                }
            }

            // Live 16:9 Slide Canvas Preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(themePreset.bgHex),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .fillMaxSize()
                            .background(Color(themePreset.accentHex))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentSlide.title.ifBlank { "Untitled Slide" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(themePreset.textHex),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        currentSlide.bullets.forEach { bullet ->
                            Text(
                                text = "•  $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(themePreset.textHex).copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Slide Strip + Add/Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(slides) { idx, s ->
                        val active = idx == currentIdx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.clickable { selectedSlideIndex = idx }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Slide ${idx + 1}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(s.title.take(14), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
                IconButton(onClick = {
                    slides.add(SlideModel("Slide ${slides.size + 1}", listOf("Key point")))
                    selectedSlideIndex = slides.lastIndex
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Slide")
                }
                IconButton(
                    enabled = slides.size > 1,
                    onClick = {
                        slides.removeAt(currentIdx)
                        selectedSlideIndex = currentIdx.coerceIn(0, slides.lastIndex)
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Slide")
                }
            }

            // Active Slide Fields
            OutlinedTextField(
                value = currentSlide.title,
                onValueChange = { newTitle ->
                    slides[currentIdx] = currentSlide.copy(title = newTitle)
                },
                label = { Text("Slide Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentSlide.bullets.joinToString("\n"),
                onValueChange = { raw ->
                    val list = raw.lines().filter { it.isNotBlank() }
                    slides[currentIdx] = currentSlide.copy(bullets = list)
                },
                label = { Text("Bullet Points (one per line)") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentSlide.speakerNotes,
                onValueChange = { notes ->
                    slides[currentIdx] = currentSlide.copy(speakerNotes = notes)
                },
                label = { Text("Speaker Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DeckPresenterModeOverlay(
    slides: List<SlideModel>,
    initialIndex: Int,
    theme: PptThemePreset,
    onExit: (Int) -> Unit
) {
    var index by remember { mutableIntStateOf(initialIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))) }
    var laserActive by remember { mutableStateOf(false) }
    var laserPoint by remember { mutableStateOf<Offset?>(null) }
    val inkStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var activeInk by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    val slide = slides.getOrNull(index) ?: SlideModel("End of Deck", emptyList())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(theme.bgHex))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Main Slide Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(theme.textHex)
            )
            Spacer(Modifier.height(18.dp))
            slide.bullets.forEach { bullet ->
                Text(
                    text = "•  $bullet",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(theme.textHex).copy(alpha = 0.92f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        // Laser / Ink Annotation Overlay
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (laserActive) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    laserPoint = offset
                                    activeInk = listOf((offset.x / size.width) to (offset.y / size.height))
                                },
                                onDrag = { change, _ ->
                                    laserPoint = change.position
                                    activeInk = activeInk + ((change.position.x / size.width) to (change.position.y / size.height))
                                },
                                onDragEnd = {
                                    if (activeInk.size >= 2) inkStrokes.add(activeInk)
                                    activeInk = emptyList()
                                    laserPoint = null
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            (inkStrokes + listOf(activeInk)).forEach { pts ->
                if (pts.size >= 2) {
                    val p = Path().apply {
                        moveTo(pts.first().first * size.width, pts.first().second * size.height)
                        pts.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                    }
                    drawPath(p, Color(0xFFEF4444), style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            laserPoint?.let { pt ->
                drawCircle(Color(0xFFEF4444).copy(alpha = 0.35f), radius = 28f, center = pt)
                drawCircle(Color(0xFFEF4444), radius = 10f, center = pt)
            }
        }

        // Presenter Controls Bar
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                IconButton(enabled = index > 0, onClick = { index--; inkStrokes.clear() }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = Color.White)
                }
                Text("${index + 1} / ${slides.size}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                IconButton(enabled = index < slides.lastIndex, onClick = { index++; inkStrokes.clear() }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White)
                }
                IconButton(onClick = { laserActive = !laserActive }) {
                    Icon(
                        Icons.Rounded.Draw,
                        contentDescription = "Laser Ink",
                        tint = if (laserActive) Color(0xFFEF4444) else Color.White
                    )
                }
                if (inkStrokes.isNotEmpty()) {
                    IconButton(onClick = { inkStrokes.clear() }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear ink", tint = Color.White)
                    }
                }
                IconButton(onClick = { onExit(index) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit presenter", tint = Color.White)
                }
            }
        }
    }
}
