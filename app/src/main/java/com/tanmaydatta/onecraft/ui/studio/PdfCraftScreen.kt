/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * PdfCraft Reader, Organizer, Text-Reflow & Signer powered by Android PdfRenderer,
 * Apache PDFBox-Android (com.tom-roush:pdfbox-android), and Android TextToSpeech.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

private enum class PdfViewMode(val label: String) {
    SINGLE("Single"),
    SCROLL("Scroll"),
    PAGES("Pages"),
    REFLOW("Reflow")
}

private enum class PdfToolMode(val label: String) {
    VIEW("Pan/Zoom"),
    PEN("Pen"),
    HIGHLIGHT("Highlight"),
    SIGN("Stamp Sign")
}

private enum class ReflowTheme(val label: String, val bg: Color, val fg: Color) {
    LIGHT("Light", Color(0xFFFFFFFF), Color(0xFF1A1A1A)),
    SEPIA("Sepia", Color(0xFFF6EFE1), Color(0xFF3E3022)),
    DARK("Dark", Color(0xFF121214), Color(0xFFEAEAEA))
}

private data class PdfInkStroke(
    val normalizedPoints: List<Offset>, // 0f..1f relative to viewport canvas
    val color: Color,
    val widthNorm: Float,
    val alpha: Float
)

private val invertColorMatrix = ColorMatrix(
    floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f
    )
)

@Composable
fun PdfCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pdfUri by remember { mutableStateOf(initialUri) }
    var activePdfFile by remember { mutableStateOf<File?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    val pageOrder = remember { mutableStateListOf<Int>() }
    val pageRotations = remember { mutableStateMapOf<Int, Int>() }
    var currentPos by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val thumbnailCache = remember { mutableStateMapOf<Int, Bitmap>() }
    var isBusy by remember { mutableStateOf(false) }

    var viewMode by remember { mutableStateOf(PdfViewMode.SINGLE) }
    var toolMode by remember { mutableStateOf(PdfToolMode.VIEW) }
    var darkInvert by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }

    val pageAnnotations = remember { mutableStateMapOf<Int, MutableList<PdfInkStroke>>() }
    var activeStrokePx by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var savedSignatureStrokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var showSignatureDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var splitRangeInput by remember { mutableStateOf("1-1") }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    // Reading Mode (Reflow) + TextToSpeech
    var extractedText by remember { mutableStateOf("") }
    var reflowFontSize by remember { mutableFloatStateOf(18f) }
    var reflowTheme by remember { mutableStateOf(ReflowTheme.DARK) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsSentences by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentSentenceIndex by remember { mutableIntStateOf(0) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        tts.language = Locale.getDefault()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val idx = utteranceId?.removePrefix("s_")?.toIntOrNull()
                if (idx != null) currentSentenceIndex = idx
            }

            override fun onDone(utteranceId: String?) {
                val idx = utteranceId?.removePrefix("s_")?.toIntOrNull() ?: return
                if (idx >= ttsSentences.lastIndex) {
                    isSpeaking = false
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isSpeaking = false
            }
        })
        ttsEngine = tts
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            ttsEngine = null
        }
    }

    fun startTtsFrom(index: Int) {
        val tts = ttsEngine ?: return
        if (!ttsReady) {
            onShowMessage("Text-to-Speech engine initializing…")
            return
        }
        val sentences = extractedText
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (sentences.isEmpty()) {
            onShowMessage("No selectable text found on this PDF")
            return
        }
        ttsSentences = sentences
        val startAt = index.coerceIn(0, sentences.lastIndex)
        currentSentenceIndex = startAt
        isSpeaking = true
        tts.stop()
        for (i in startAt until sentences.size) {
            val mode = if (i == startAt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(sentences[i], mode, null, "s_$i")
        }
    }

    fun stopTts() {
        runCatching { ttsEngine?.stop() }
        isSpeaking = false
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pdfUri = uri
            zoomScale = 1f
            panOffset = Offset.Zero
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingExportBytes
        pendingExportBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("Unable to open output stream")
                    }
                }
                onShowMessage(if (res.isSuccess) "Saved PDF successfully" else "Save failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    val mergePdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size < 2) {
            if (uris.isNotEmpty()) onShowMessage("Select 2 or more PDFs to merge")
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val merger = PDFMergerUtility()
                    val tempFiles = mutableListOf<File>()
                    uris.forEachIndexed { idx, u ->
                        val tmp = File(context.cacheDir, "merge_in_${System.currentTimeMillis()}_$idx.pdf")
                        context.contentResolver.openInputStream(u)?.use { inp ->
                            tmp.outputStream().use { out -> inp.copyTo(out) }
                        }
                        merger.addSource(tmp)
                        tempFiles += tmp
                    }
                    val mergedOut = File(context.cacheDir, "PdfCraft_Merged_${System.currentTimeMillis()}.pdf")
                    merger.destinationFileName = mergedOut.absolutePath
                    merger.mergeDocuments(null)
                    tempFiles.forEach { runCatching { it.delete() } }
                    mergedOut.readBytes() to mergedOut
                }
            }
            isBusy = false
            res.onSuccess { (bytes, outFile) ->
                pendingExportBytes = bytes
                pdfUri = Uri.fromFile(outFile)
                createPdfLauncher.launch("OneCraft_Merged_${System.currentTimeMillis() % 10000}.pdf")
                onShowMessage("Merged ${uris.size} PDFs — choose save location")
            }.onFailure { err ->
                onShowMessage("Merge failed: ${err.message}")
            }
        }
    }

    val imagesToPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val doc = PDDocument()
                    uris.forEach { u ->
                        val bmp = context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) }
                            ?: return@forEach
                        val pageRect = PDRectangle(bmp.width.toFloat(), bmp.height.toFloat())
                        val page = PDPage(pageRect)
                        doc.addPage(page)
                        val pdImage = LosslessFactory.createFromImage(doc, bmp)
                        PDPageContentStream(doc, page).use { cs ->
                            cs.drawImage(pdImage, 0f, 0f, pageRect.width, pageRect.height)
                        }
                        bmp.recycle()
                    }
                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    doc.close()
                    val outFile = File(context.cacheDir, "PdfCraft_Images_${System.currentTimeMillis()}.pdf")
                    val bytes = bos.toByteArray()
                    outFile.writeBytes(bytes)
                    bytes to outFile
                }
            }
            isBusy = false
            res.onSuccess { (bytes, outFile) ->
                pendingExportBytes = bytes
                pdfUri = Uri.fromFile(outFile)
                createPdfLauncher.launch("OneCraft_Images_${System.currentTimeMillis() % 10000}.pdf")
                onShowMessage("Created ${uris.size}-page PDF from images")
            }.onFailure { err ->
                onShowMessage("Images-to-PDF failed: ${err.message}")
            }
        }
    }

    // Load PDF into local cache copy so both PdfRenderer and PDFBox can read/edit reliably
    DisposableEffect(pdfUri) {
        val uri = pdfUri
        if (uri != null) {
            scope.launch {
                isBusy = true
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val localCopy = File(context.cacheDir, "pdfcraft_active_${System.currentTimeMillis()}.pdf")
                        if (uri.scheme == "file" && uri.path != null) {
                            File(uri.path!!).copyTo(localCopy, overwrite = true)
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { inp ->
                                localCopy.outputStream().use { out -> inp.copyTo(out) }
                            } ?: error("Cannot read PDF stream")
                        }
                        localCopy
                    }
                }
                copied.onSuccess { file ->
                    runCatching { renderer?.close() }
                    runCatching { pfd?.close() }
                    thumbnailCache.clear()
                    pageAnnotations.clear()
                    pageRotations.clear()
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val r = PdfRenderer(fd)
                    activePdfFile = file
                    pfd = fd
                    renderer = r
                    pageOrder.clear()
                    repeat(r.pageCount) { pageOrder.add(it) }
                    currentPos = 0
                    splitRangeInput = "1-${r.pageCount.coerceAtLeast(1)}"
                    // Extract text for Reflow & Read Aloud via PDFBox
                    val text = withContext(Dispatchers.IO) {
                        runCatching {
                            PDDocument.load(file).use { doc ->
                                PDFTextStripper().getText(doc).trim()
                            }
                        }.getOrDefault("")
                    }
                    extractedText = text
                }.onFailure { err ->
                    onShowMessage("Unable to open PDF: ${err.message}")
                }
                isBusy = false
            }
        }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            renderer = null
            pfd = null
        }
    }

    val activePageIndex = pageOrder.getOrNull(currentPos) ?: 0
    val activeRotation = pageRotations[activePageIndex] ?: 0
    val currentStrokes = pageAnnotations.getOrPut(activePageIndex) { mutableStateListOf() }

    LaunchedEffect(renderer, currentPos, pageOrder.size, activeRotation) {
        val r = renderer ?: return@LaunchedEffect
        val pageIdx = pageOrder.getOrNull(currentPos) ?: return@LaunchedEffect
        val rot = pageRotations[pageIdx] ?: 0
        val rendered = withContext(Dispatchers.IO) {
            renderPdfPageBitmap(r, pageIdx, maxW = 1600, maxH = 2200, rotationDeg = rot)
        }
        pageBitmap = rendered
    }

    // Populate page thumbnails for Pages Overview / Continuous Scroll
    LaunchedEffect(renderer, viewMode, pageOrder.toList(), pageRotations.toMap()) {
        val r = renderer ?: return@LaunchedEffect
        if (viewMode == PdfViewMode.PAGES || viewMode == PdfViewMode.SCROLL) {
            val targetW = if (viewMode == PdfViewMode.PAGES) 420 else 1200
            val targetH = if (viewMode == PdfViewMode.PAGES) 580 else 1700
            withContext(Dispatchers.IO) {
                pageOrder.forEach { origIdx ->
                    val rot = pageRotations[origIdx] ?: 0
                    val bmp = renderPdfPageBitmap(r, origIdx, maxW = targetW, maxH = targetH, rotationDeg = rot)
                    if (bmp != null) {
                        thumbnailCache[origIdx] = bmp
                    }
                }
            }
        }
    }

    fun exportFlattenedPdf() {
        val srcFile = activePdfFile ?: return
        scope.launch {
            isBusy = true
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    PDDocument.load(srcFile).use { srcDoc ->
                        val outDoc = PDDocument()
                        pageOrder.forEach { origIdx ->
                            if (origIdx !in 0 until srcDoc.numberOfPages) return@forEach
                            val imported = outDoc.importPage(srcDoc.getPage(origIdx))
                            val rot = pageRotations[origIdx] ?: 0
                            if (rot != 0) {
                                imported.rotation = (imported.rotation + rot) % 360
                            }
                            val strokes = pageAnnotations[origIdx].orEmpty()
                            if (strokes.isNotEmpty()) {
                                val box = imported.mediaBox
                                PDPageContentStream(
                                    outDoc,
                                    imported,
                                    PDPageContentStream.AppendMode.APPEND,
                                    true,
                                    true
                                ).use { cs ->
                                    strokes.forEach { stroke ->
                                        if (stroke.normalizedPoints.size < 2) return@forEach
                                        val argb = stroke.color.toArgb()
                                        val red = android.graphics.Color.red(argb)
                                        val green = android.graphics.Color.green(argb)
                                        val blue = android.graphics.Color.blue(argb)
                                        cs.setStrokingColor(red, green, blue)
                                        cs.setLineWidth((stroke.widthNorm * box.width).coerceIn(1.2f, 24f))
                                        cs.setLineCapStyle(1)
                                        cs.setLineJoinStyle(1)
                                        val first = stroke.normalizedPoints.first()
                                        cs.moveTo(first.x * box.width, (1f - first.y) * box.height)
                                        stroke.normalizedPoints.drop(1).forEach { pt ->
                                            cs.lineTo(pt.x * box.width, (1f - pt.y) * box.height)
                                        }
                                        cs.stroke()
                                    }
                                }
                            }
                        }
                        val bos = ByteArrayOutputStream()
                        outDoc.save(bos)
                        outDoc.close()
                        bos.toByteArray()
                    }
                }
            }
            isBusy = false
            res.onSuccess { bytes ->
                pendingExportBytes = bytes
                createPdfLauncher.launch("OneCraft_Edited_${System.currentTimeMillis() % 10000}.pdf")
            }.onFailure { err ->
                onShowMessage("Export failed: ${err.message}")
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("pdf_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "PdfCraft Studio",
                subtitle = if (pageOrder.isNotEmpty()) {
                    "Page ${currentPos + 1} of ${pageOrder.size} • PDFBox + PdfRenderer"
                } else {
                    "Read, Reflow, Read Aloud, Merge, Split, Organize & Sign"
                },
                onBack = {
                    stopTts()
                    onBack()
                },
                backTestTag = "pdf_craft_back_btn"
            )

            // Primary Tools Strip (Open, Merge, Split, Img->PDF, Night, Sign)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    OutlinedButton(
                        onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_open_btn")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { mergePdfsLauncher.launch(arrayOf("application/pdf")) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_merge_btn")
                    ) {
                        Icon(Icons.Rounded.CallMerge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Merge")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showSplitDialog = true },
                        enabled = activePdfFile != null && pageOrder.isNotEmpty(),
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_split_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Split")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { imagesToPdfLauncher.launch(arrayOf("image/*")) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_images_to_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Images→PDF")
                    }
                }
                item {
                    FilterChip(
                        selected = darkInvert,
                        onClick = { darkInvert = !darkInvert },
                        label = { Text("Night") },
                        leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                }
                item {
                    OutlinedButton(
                        onClick = { showSignatureDialog = true },
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_sign_btn")
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign")
                    }
                }
            }

            // View Mode & Annotation Mode Selector
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PdfViewMode.entries.forEach { vm ->
                    item {
                        FilterChip(
                            selected = viewMode == vm,
                            onClick = { viewMode = vm },
                            label = { Text(vm.label) },
                            leadingIcon = {
                                val icon = when (vm) {
                                    PdfViewMode.SINGLE -> Icons.Rounded.BorderColor
                                    PdfViewMode.SCROLL -> Icons.Rounded.ViewAgenda
                                    PdfViewMode.PAGES -> Icons.Rounded.GridView
                                    PdfViewMode.REFLOW -> Icons.Rounded.MenuBook
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        )
                    }
                }
                if (viewMode == PdfViewMode.SINGLE) {
                    PdfToolMode.entries.forEach { tm ->
                        item {
                            FilterChip(
                                selected = toolMode == tm,
                                onClick = {
                                    if (tm == PdfToolMode.SIGN && savedSignatureStrokes.isEmpty()) {
                                        showSignatureDialog = true
                                    }
                                    toolMode = tm
                                },
                                label = { Text(tm.label) }
                            )
                        }
                    }
                }
            }

            // Main Content Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    CircularProgressIndicator()
                } else if (pageOrder.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BorderColor,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("No PDF loaded yet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Open a PDF to read, pinch-zoom, reflow text with Read Aloud, annotate/sign, or use Merge & Images→PDF above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    when (viewMode) {
                        PdfViewMode.SINGLE -> {
                            val bmp = pageBitmap
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { viewportSize = it }
                                    .pointerInput(toolMode, activePageIndex, savedSignatureStrokes) {
                                        if (toolMode == PdfToolMode.VIEW) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                                zoomScale = nextScale
                                                panOffset = if (nextScale > 1.02f) {
                                                    Offset(
                                                        (panOffset.x + pan.x).coerceIn(-600f, 600f),
                                                        (panOffset.y + pan.y).coerceIn(-800f, 800f)
                                                    )
                                                } else {
                                                    Offset.Zero
                                                }
                                            }
                                        } else {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    val w = viewportSize.width.coerceAtLeast(1).toFloat()
                                                    val h = viewportSize.height.coerceAtLeast(1).toFloat()
                                                    if (toolMode == PdfToolMode.SIGN && savedSignatureStrokes.isNotEmpty()) {
                                                        savedSignatureStrokes.forEach { sig ->
                                                            val pts = sig.map { pt ->
                                                                Offset(
                                                                    ((start.x + pt.x * 0.4f) / w).coerceIn(0f, 1f),
                                                                    ((start.y + pt.y * 0.4f) / h).coerceIn(0f, 1f)
                                                                )
                                                            }
                                                            currentStrokes.add(PdfInkStroke(pts, Color(0xFF111111), 0.006f, 1f))
                                                        }
                                                        onShowMessage("Stamped signature on page ${currentPos + 1}")
                                                    } else {
                                                        activeStrokePx = listOf(start)
                                                    }
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    activeStrokePx = activeStrokePx + change.position
                                                },
                                                onDragEnd = {
                                                    if (activeStrokePx.size >= 2) {
                                                        val w = viewportSize.width.coerceAtLeast(1).toFloat()
                                                        val h = viewportSize.height.coerceAtLeast(1).toFloat()
                                                        val normPts = activeStrokePx.map { Offset((it.x / w).coerceIn(0f, 1f), (it.y / h).coerceIn(0f, 1f)) }
                                                        val stroke = if (toolMode == PdfToolMode.HIGHLIGHT) {
                                                            PdfInkStroke(normPts, Color(0xFFFACC15), 0.035f, 0.38f)
                                                        } else {
                                                            PdfInkStroke(normPts, Color(0xFFB80F24), 0.008f, 1f)
                                                        }
                                                        currentStrokes.add(stroke)
                                                    }
                                                    activeStrokePx = emptyList()
                                                },
                                                onDragCancel = { activeStrokePx = emptyList() }
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer(
                                                scaleX = zoomScale,
                                                scaleY = zoomScale,
                                                translationX = panOffset.x,
                                                translationY = panOffset.y
                                            )
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "PDF page ${currentPos + 1}",
                                            contentScale = ContentScale.Fit,
                                            colorFilter = if (darkInvert) ColorFilter.colorMatrix(invertColorMatrix) else null,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            currentStrokes.forEach { s -> drawNormalizedPdfStroke(s) }
                                            if (activeStrokePx.size >= 2) {
                                                drawRawPxStroke(
                                                    points = activeStrokePx,
                                                    color = if (toolMode == PdfToolMode.HIGHLIGHT) Color(0xFFFACC15) else Color(0xFFB80F24),
                                                    widthPx = if (toolMode == PdfToolMode.HIGHLIGHT) 26f else 6f,
                                                    alpha = if (toolMode == PdfToolMode.HIGHLIGHT) 0.38f else 1f
                                                )
                                            }
                                        }
                                    }
                                }
                                // Floating Zoom & Undo Pill
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (currentStrokes.isNotEmpty()) {
                                        IconButton(onClick = { currentStrokes.removeAt(currentStrokes.lastIndex) }) {
                                            Icon(Icons.Rounded.Undo, contentDescription = "Undo stroke", tint = Color.White)
                                        }
                                    }
                                    IconButton(onClick = {
                                        zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                        if (zoomScale <= 1f) panOffset = Offset.Zero
                                    }) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                                    }
                                    Text("${(zoomScale * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) }) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                                    }
                                }
                            }
                        }

                        PdfViewMode.SCROLL -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(pageOrder) { pos, origIdx ->
                                    val bmp = thumbnailCache[origIdx]
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .clickable {
                                                currentPos = pos
                                                viewMode = PdfViewMode.SINGLE
                                            }
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Page ${pos + 1}",
                                                contentScale = ContentScale.FillWidth,
                                                colorFilter = if (darkInvert) ColorFilter.colorMatrix(invertColorMatrix) else null,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(220.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                            }
                                        }
                                        Text(
                                            text = "Page ${pos + 1} of ${pageOrder.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.DarkGray,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        PdfViewMode.PAGES -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(pageOrder) { pos, origIdx ->
                                    val bmp = thumbnailCache[origIdx]
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            if (pos == currentPos) 1.5.dp else 0.5.dp,
                                            if (pos == currentPos) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(0.74f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White)
                                                    .clickable {
                                                        currentPos = pos
                                                        viewMode = PdfViewMode.SINGLE
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = "Thumbnail page ${pos + 1}",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Page ${pos + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (pos > 0) {
                                                            val tmp = pageOrder[pos - 1]
                                                            pageOrder[pos - 1] = pageOrder[pos]
                                                            pageOrder[pos] = tmp
                                                            currentPos = pos - 1
                                                        }
                                                    },
                                                    enabled = pos > 0,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move page up", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (pos < pageOrder.lastIndex) {
                                                            val tmp = pageOrder[pos + 1]
                                                            pageOrder[pos + 1] = pageOrder[pos]
                                                            pageOrder[pos] = tmp
                                                            currentPos = pos + 1
                                                        }
                                                    },
                                                    enabled = pos < pageOrder.lastIndex,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move page down", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val cur = pageRotations[origIdx] ?: 0
                                                        pageRotations[origIdx] = (cur + 90) % 360
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (pageOrder.size > 1) {
                                                            pageOrder.removeAt(pos)
                                                            currentPos = currentPos.coerceIn(0, pageOrder.lastIndex)
                                                            onShowMessage("Deleted page ${pos + 1}")
                                                        }
                                                    },
                                                    enabled = pageOrder.size > 1,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete page",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PdfViewMode.REFLOW -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(reflowTheme.bg)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Reflow Theme + Read Aloud Controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReflowTheme.entries.forEach { t ->
                                        FilterChip(
                                            selected = reflowTheme == t,
                                            onClick = { reflowTheme = t },
                                            label = { Text(t.label) }
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            if (isSpeaking) stopTts() else startTtsFrom(currentSentenceIndex)
                                        },
                                        modifier = Modifier.testTag("pdf_tts_play_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Read aloud",
                                            tint = reflowTheme.fg
                                        )
                                    }
                                    if (isSpeaking) {
                                        IconButton(onClick = { stopTts() }) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Stop reading", tint = reflowTheme.fg)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Font ${reflowFontSize.toInt()}sp", color = reflowTheme.fg, fontSize = 12.sp)
                                    Slider(
                                        value = reflowFontSize,
                                        onValueChange = { reflowFontSize = it },
                                        valueRange = 13f..28f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (isSpeaking && ttsSentences.isNotEmpty()) {
                                    Text(
                                        text = "Reading sentence ${currentSentenceIndex + 1} / ${ttsSentences.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = extractedText.ifBlank { "No extractable text layer found in this PDF (scanned image PDF)." },
                                        color = reflowTheme.fg,
                                        fontSize = reflowFontSize.sp,
                                        lineHeight = (reflowFontSize * 1.48f).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation & Export Bar
            if (pageOrder.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (currentPos > 0) currentPos -= 1 }, enabled = currentPos > 0) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Previous page")
                        }
                        Text("${currentPos + 1}/${pageOrder.size}", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (currentPos < pageOrder.lastIndex) currentPos += 1 }, enabled = currentPos < pageOrder.lastIndex) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = "Next page")
                        }
                        IconButton(
                            onClick = {
                                if (isSpeaking) stopTts() else startTtsFrom(0)
                            }
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = "Toggle read aloud"
                            )
                        }
                    }

                    Button(
                        onClick = { exportFlattenedPdf() },
                        shape = CircleShape,
                        modifier = Modifier.testTag("pdf_export_btn")
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export PDF")
                    }
                }
            }
        }
    }

    if (showSplitDialog && activePdfFile != null) {
        AlertDialog(
            onDismissRequest = { showSplitDialog = false },
            title = { Text("Split PDF Page Range", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a page range (e.g. 1-3) or comma list (e.g. 1,3,5) out of ${pageOrder.size} pages.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = splitRangeInput,
                        onValueChange = { splitRangeInput = it },
                        label = { Text("Pages") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val indices = parsePageRange(splitRangeInput, pageOrder.size)
                    if (indices.isEmpty()) {
                        onShowMessage("Invalid page range")
                        return@Button
                    }
                    showSplitDialog = false
                    val srcFile = activePdfFile ?: return@Button
                    scope.launch {
                        isBusy = true
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                PDDocument.load(srcFile).use { srcDoc ->
                                    val splitDoc = PDDocument()
                                    indices.forEach { zeroIdx ->
                                        val origIdx = pageOrder.getOrNull(zeroIdx) ?: return@forEach
                                        if (origIdx in 0 until srcDoc.numberOfPages) {
                                            splitDoc.importPage(srcDoc.getPage(origIdx))
                                        }
                                    }
                                    val bos = ByteArrayOutputStream()
                                    splitDoc.save(bos)
                                    splitDoc.close()
                                    bos.toByteArray()
                                }
                            }
                        }
                        isBusy = false
                        res.onSuccess { bytes ->
                            pendingExportBytes = bytes
                            createPdfLauncher.launch("OneCraft_Split_${splitRangeInput.replace(",", "_")}.pdf")
                        }.onFailure { err ->
                            onShowMessage("Split failed: ${err.message}")
                        }
                    }
                }) { Text("Split & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSplitDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSignatureDialog) {
        val draftStrokes = remember { mutableStateListOf<List<Offset>>() }
        var draftCurrent by remember { mutableStateOf<List<Offset>>(emptyList()) }
        AlertDialog(
            onDismissRequest = { showSignatureDialog = false },
            title = { Text("Draw Handwritten Signature", fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF6F3EB))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { draftCurrent = listOf(it) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    draftCurrent = draftCurrent + change.position
                                },
                                onDragEnd = {
                                    if (draftCurrent.size >= 2) draftStrokes.add(draftCurrent)
                                    draftCurrent = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        draftStrokes.forEach { pts ->
                            drawRawPxStroke(pts, Color(0xFF111111), 6f, 1f)
                        }
                        if (draftCurrent.size >= 2) {
                            drawRawPxStroke(draftCurrent, Color(0xFF111111), 6f, 1f)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    savedSignatureStrokes = draftStrokes.toList()
                    viewMode = PdfViewMode.SINGLE
                    toolMode = PdfToolMode.SIGN
                    showSignatureDialog = false
                    onShowMessage("Signature saved — tap any page to stamp")
                }) { Text("Save & Stamp") }
            },
            dismissButton = {
                TextButton(onClick = { showSignatureDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun renderPdfPageBitmap(
    renderer: PdfRenderer,
    pageIdx: Int,
    maxW: Int,
    maxH: Int,
    rotationDeg: Int
): Bitmap? = runCatching {
    renderer.openPage(pageIdx).use { page ->
        val scale = minOf(maxW.toFloat() / page.width.coerceAtLeast(1), maxH.toFloat() / page.height.coerceAtLeast(1), 2f)
        val w = (page.width * scale).toInt().coerceIn(120, maxW)
        val h = (page.height * scale).toInt().coerceIn(120, maxH)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        if (rotationDeg % 360 != 0) {
            val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also {
                if (it !== bmp) bmp.recycle()
            }
        } else {
            bmp
        }
    }
}.getOrNull()

internal fun parsePageRange(input: String, totalPages: Int): List<Int> {
    if (totalPages <= 0) return emptyList()
    val result = linkedSetOf<Int>()
    input.split(',').forEach { part ->
        val trimmed = part.trim()
        if (trimmed.contains('-')) {
            val bounds = trimmed.split('-').mapNotNull { it.trim().toIntOrNull() }
            if (bounds.size == 2) {
                val start = bounds[0].coerceIn(1, totalPages)
                val end = bounds[1].coerceIn(1, totalPages)
                val range = if (start <= end) start..end else end..start
                range.forEach { result.add(it - 1) }
            }
        } else {
            trimmed.toIntOrNull()?.let { p ->
                if (p in 1..totalPages) result.add(p - 1)
            }
        }
    }
    return result.sorted()
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNormalizedPdfStroke(stroke: PdfInkStroke) {
    if (stroke.normalizedPoints.size < 2) return
    val p = Path().apply {
        val f = stroke.normalizedPoints.first()
        moveTo(f.x * size.width, f.y * size.height)
        for (i in 1 until stroke.normalizedPoints.size) {
            val pt = stroke.normalizedPoints[i]
            lineTo(pt.x * size.width, pt.y * size.height)
        }
    }
    drawPath(
        path = p,
        color = stroke.color.copy(alpha = stroke.alpha),
        style = Stroke(
            width = (stroke.widthNorm * size.width).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRawPxStroke(
    points: List<Offset>,
    color: Color,
    widthPx: Float,
    alpha: Float
) {
    if (points.size < 2) return
    val p = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
    }
    drawPath(
        path = p,
        color = color.copy(alpha = alpha),
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
