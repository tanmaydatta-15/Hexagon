/*
 * OneCraft — PdfCraft Studio (Viewer, OCR, Annotator, Signer, TTS & Page Manager)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Powered by Android PdfRenderer, Apache PDFBox-Android, ML Kit Text Recognition & TextToSpeech.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.docs.PdfDocumentInfo
import com.tanmaydatta.onecraft.docs.PdfInkStroke
import com.tanmaydatta.onecraft.docs.PdfOverlayItem
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.hypot

/**
 * Parses 1-based user page range strings such as "1, 3-5, 2" into sorted 0-based page indices.
 */
fun parsePageRange(input: String, totalPages: Int): List<Int> {
    if (totalPages <= 0) return emptyList()
    val result = sortedSetOf<Int>()
    input.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { token ->
        if (token.contains("-")) {
            val parts = token.split("-")
            if (parts.size == 2) {
                val a = parts[0].trim().toIntOrNull()
                val b = parts[1].trim().toIntOrNull()
                if (a != null && b != null) {
                    val start = minOf(a, b).coerceIn(1, totalPages)
                    val end = maxOf(a, b).coerceIn(1, totalPages)
                    for (p in start..end) result.add(p - 1)
                }
            }
        } else {
            val p = token.toIntOrNull()
            if (p != null && p in 1..totalPages) result.add(p - 1)
        }
    }
    return result.toList()
}

private sealed class PdfUndoOp {
    data class AddStroke(val stroke: PdfInkStroke) : PdfUndoOp()
    data class AddOverlay(val overlay: PdfOverlayItem) : PdfUndoOp()
}

@Composable
fun PdfCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onOpenConvertedTool: (CraftStudioTool, Uri) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentUri by remember(initialUri) { mutableStateOf(initialUri) }
    var docInfo by remember { mutableStateOf<PdfDocumentInfo?>(null) }
    var pageOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    val pageRotations = remember { mutableStateMapOf<Int, Int>() }
    val renderedPages = remember { mutableStateMapOf<Int, Bitmap>() }
    var currentPagePos by remember { mutableIntStateOf(0) }

    // Reading modes
    var continuousScroll by remember { mutableStateOf(false) }
    var reflowMode by remember { mutableStateOf(false) }
    var reflowText by remember { mutableStateOf("") }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var paperPreset by remember { mutableStateOf(PdfPaperPreset.WHITE) }
    var nightMode by remember { mutableStateOf(false) }

    // OCR scanned banner
    var showScannedOcrBanner by remember { mutableStateOf(false) }
    var ocrCompletedText by remember { mutableStateOf<String?>(null) }

    // Find bar
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findMatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    var findCursor by remember { mutableIntStateOf(0) }

    // Annotations + Undo/Redo
    var activeTool by remember { mutableStateOf(PdfActiveTool.NONE) }
    var inkColor by remember { mutableStateOf(Color(0xFFDC2626)) }
    val strokes = remember { mutableStateListOf<PdfInkStroke>() }
    val overlays = remember { mutableStateListOf<PdfOverlayItem>() }
    val undoStack = remember { mutableStateListOf<PdfUndoOp>() }
    val redoStack = remember { mutableStateListOf<PdfUndoOp>() }
    var activeDragPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    // Document extras
    var watermarkText by remember { mutableStateOf<String?>(null) }
    var addPageNumbers by remember { mutableStateOf(false) }

    // Sheets & dialogs
    var showMoreSheet by remember { mutableStateOf(false) }
    var activeToolboxTab by remember { mutableStateOf<PdfToolboxTab?>(null) }
    var showManagePages by remember { mutableStateOf(false) }
    var showSignatureDialog by remember { mutableStateOf(false) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showSymbolDialog by remember { mutableStateOf(false) }
    var pendingTextTapNorm by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var textDialogInput by remember { mutableStateOf("") }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var watermarkDraft by remember { mutableStateOf("CONFIDENTIAL") }
    var showEncryptDialog by remember { mutableStateOf(false) }
    var passwordDraft by remember { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }
    var busyMessage by remember { mutableStateOf<String?>(null) }

    // Offline TTS Read Aloud
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsRate by remember { mutableFloatStateOf(1.0f) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        ttsEngine = engine
        onDispose {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
    }

    fun stopTts() {
        runCatching { ttsEngine?.stop() }
        isSpeaking = false
    }

    fun speakCurrentPage() {
        val uri = currentUri ?: return
        val engine = ttsEngine ?: return
        if (!ttsReady) {
            Toast.makeText(context, "Offline TTS initializing…", Toast.LENGTH_SHORT).show()
            return
        }
        val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
        scope.launch {
            val txt = PdfToolsEngine.extractPageText(context, uri, origIdx).ifBlank {
                ocrCompletedText.orEmpty()
            }
            if (txt.isBlank()) {
                Toast.makeText(context, "No text on this page — run OCR first", Toast.LENGTH_SHORT).show()
                return@launch
            }
            engine.language = Locale.getDefault()
            engine.setSpeechRate(ttsRate)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { isSpeaking = true }
                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                    if (currentPagePos + 1 < pageOrder.size) {
                        currentPagePos += 1
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { isSpeaking = false }
            })
            isSpeaking = true
            engine.speak(txt.take(3500), TextToSpeech.QUEUE_FLUSH, null, "pdf_page_$origIdx")
        }
    }

    BackHandler {
        when {
            showManagePages -> showManagePages = false
            activeTool != PdfActiveTool.NONE -> activeTool = PdfActiveTool.NONE
            else -> {
                stopTts()
                onBack()
            }
        }
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            currentUri = uri
        }
    }

    val mergePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { secondUri ->
        val firstUri = currentUri ?: return@rememberLauncherForActivityResult
        if (secondUri != null) {
            scope.launch {
                busyMessage = "Merging PDFs…"
                val name = "Merged_${System.currentTimeMillis() % 100000}.pdf"
                PdfToolsEngine.mergePdfs(context, listOf(firstUri, secondUri), name)
                    .onSuccess { mergedUri ->
                        onDocumentSaved(mergedUri, name)
                        currentUri = mergedUri
                        Toast.makeText(context, "Merged into $name", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Merge failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                busyMessage = null
            }
        }
    }

    // Load PDF metadata & initial pages whenever currentUri changes
    LaunchedEffect(currentUri) {
        val uri = currentUri ?: return@LaunchedEffect
        stopTts()
        renderedPages.clear()
        pageRotations.clear()
        strokes.clear()
        overlays.clear()
        undoStack.clear()
        redoStack.clear()
        ocrCompletedText = null
        currentPagePos = 0

        busyMessage = "Loading PDF…"
        PdfToolsEngine.inspectPdf(context, uri)
            .onSuccess { info ->
                docInfo = info
                pageOrder = (0 until info.pageCount).toList()
                showScannedOcrBanner = info.isLikelyScanned
            }
            .onFailure {
                Toast.makeText(context, "Could not inspect PDF: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        busyMessage = null
    }

    // Render current page + neighbors lazily
    LaunchedEffect(currentUri, currentPagePos, pageOrder, continuousScroll) {
        val uri = currentUri ?: return@LaunchedEffect
        if (pageOrder.isEmpty()) return@LaunchedEffect
        val indicesToRender = if (continuousScroll) {
            pageOrder.take(18)
        } else {
            val cur = pageOrder.getOrNull(currentPagePos)
            val prev = pageOrder.getOrNull(currentPagePos - 1)
            val next = pageOrder.getOrNull(currentPagePos + 1)
            listOfNotNull(cur, next, prev)
        }
        indicesToRender.forEach { origIdx ->
            if (!renderedPages.containsKey(origIdx)) {
                val bmp = PdfToolsEngine.renderPdfPageBitmap(context, uri, origIdx, maxWidthPx = 1150)
                if (bmp != null) renderedPages[origIdx] = bmp
            }
        }
    }

    // Load thumbnails when Manage Pages opens
    LaunchedEffect(showManagePages, currentUri, pageOrder) {
        val uri = currentUri ?: return@LaunchedEffect
        if (!showManagePages) return@LaunchedEffect
        pageOrder.take(30).forEach { origIdx ->
            if (!renderedPages.containsKey(origIdx)) {
                val bmp = PdfToolsEngine.renderPdfPageBitmap(context, uri, origIdx, maxWidthPx = 420)
                if (bmp != null) renderedPages[origIdx] = bmp
            }
        }
    }

    // Extract text for Reflow view
    LaunchedEffect(reflowMode, currentUri, currentPagePos, ocrCompletedText) {
        if (!reflowMode) return@LaunchedEffect
        val uri = currentUri ?: return@LaunchedEffect
        val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
        val pageTxt = PdfToolsEngine.extractPageText(context, uri, origIdx)
        reflowText = when {
            pageTxt.isNotBlank() -> pageTxt
            !ocrCompletedText.isNullOrBlank() -> ocrCompletedText!!
            else -> "No embedded text found on Page ${currentPagePos + 1}. Tap 'Perform OCR' to extract text offline."
        }
    }

    fun performSaveEdited(
        password: String? = null,
        insertBlank: Boolean = false,
        insertRuled: Boolean = false,
        customOrder: List<Int>? = null,
        suffix: String = "Edited"
    ) {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Saving PDF…"
            val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val name = "${base}_${suffix}_${System.currentTimeMillis() % 10000}.pdf"
            PdfToolsEngine.saveEditedPdf(
                context = context,
                sourceUri = uri,
                outputName = name,
                strokes = strokes.toList(),
                overlays = overlays.toList(),
                watermarkText = watermarkText,
                addPageNumbers = addPageNumbers,
                password = password,
                pageOrder = customOrder ?: pageOrder,
                pageRotations = pageRotations.toMap(),
                insertBlankAtEnd = insertBlank,
                insertRuledAtEnd = insertRuled
            ).onSuccess { savedUri ->
                onDocumentSaved(savedUri, name)
                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                if (insertBlank || insertRuled) {
                    currentUri = savedUri
                }
            }.onFailure {
                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
            busyMessage = null
        }
    }

    fun runOcrAction() {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Running on-device ML Kit OCR…"
            PdfToolsEngine.runOcrOnPdfPages(context, uri)
                .onSuccess { extracted ->
                    ocrCompletedText = extracted
                    showScannedOcrBanner = false
                    reflowText = extracted
                    reflowMode = true
                    Toast.makeText(context, "OCR complete — document text extracted", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(context, "OCR failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun convertCurrentPdf(targetExt: String, targetTool: CraftStudioTool) {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Converting PDF to .${targetExt}…"
            val base = (docInfo?.title ?: "PDF").substringBeforeLast('.')
            PdfToolsEngine.convertPdfToOffice(context, uri, base, targetExt)
                .onSuccess { outUri ->
                    val name = "$base.$targetExt"
                    onDocumentSaved(outUri, name)
                    Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                    onOpenConvertedTool(targetTool, outUri)
                }
                .onFailure {
                    Toast.makeText(context, "Convert failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun shareCurrentPdf() {
        val uri = currentUri ?: return
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF"))
        }.onFailure {
            Toast.makeText(context, "Unable to share PDF", Toast.LENGTH_SHORT).show()
        }
    }

    // Manage Pages full-screen overlay
    if (showManagePages && currentUri != null) {
        PdfManagePagesOverlay(
            pageOrder = pageOrder,
            pageRotations = pageRotations,
            thumbnails = renderedPages,
            onClose = { showManagePages = false },
            onMovePage = { from, to ->
                if (from in pageOrder.indices && to in pageOrder.indices) {
                    val mutable = pageOrder.toMutableList()
                    val item = mutable.removeAt(from)
                    mutable.add(to, item)
                    pageOrder = mutable
                }
            },
            onRotateSelected = { origSet ->
                origSet.forEach { orig ->
                    pageRotations[orig] = ((pageRotations[orig] ?: 0) + 90) % 360
                }
            },
            onDeleteSelected = { positions ->
                pageOrder = pageOrder.filterIndexed { idx, _ -> idx !in positions }
                currentPagePos = currentPagePos.coerceIn(0, (pageOrder.size - 1).coerceAtLeast(0))
            },
            onExtractSelected = { origList ->
                performSaveEdited(customOrder = origList, suffix = "Extracted")
            },
            onAddBlankPage = {
                showManagePages = false
                performSaveEdited(insertBlank = true, suffix = "PlusBlank")
            },
            onAddRuledPage = {
                showManagePages = false
                performSaveEdited(insertRuled = true, suffix = "PlusRuled")
            },
            onMergeAnotherPdf = {
                showManagePages = false
                mergePdfLauncher.launch(arrayOf("application/pdf"))
            },
            onSaveOrganizedPdf = {
                showManagePages = false
                performSaveEdited(suffix = "Organized")
            }
        )
        return
    }

    val invertMatrix = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { stopTts(); onBack() }, modifier = Modifier.testTag("pdf_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = docInfo?.title ?: "PdfCraft Studio",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (pageOrder.isNotEmpty()) {
                                "Page ${currentPagePos + 1} / ${pageOrder.size} • ${activeTool.label}"
                            } else {
                                "Offline PDF Reader & Editor"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (currentUri != null) {
                        IconButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                val op = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(op)
                                when (op) {
                                    is PdfUndoOp.AddStroke -> strokes.remove(op.stroke)
                                    is PdfUndoOp.AddOverlay -> overlays.remove(op.overlay)
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                        }
                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                val op = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(op)
                                when (op) {
                                    is PdfUndoOp.AddStroke -> strokes.add(op.stroke)
                                    is PdfUndoOp.AddOverlay -> overlays.add(op.overlay)
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                        }
                        IconButton(onClick = { reflowMode = !reflowMode }) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = "Reflow Text View",
                                tint = if (reflowMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { shareCurrentPdf() }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share PDF")
                        }
                        IconButton(
                            onClick = { showMoreSheet = true },
                            modifier = Modifier.testTag("pdf_more_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More PDF options")
                        }
                    } else {
                        IconButton(onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) }) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Open PDF")
                        }
                    }
                }

                // Scanned PDF OCR Detection Banner (PDF Page 1)
                if (showScannedOcrBanner && currentUri != null) {
                    Surface(
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_scanned_ocr_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                            Text(
                                text = "This is a scanned PDF. Perform OCR to make the document searchable.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { runOcrAction() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                modifier = Modifier.testTag("pdf_perform_ocr_button")
                            ) {
                                Text("Perform OCR", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { showScannedOcrBanner = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Find in PDF Bar
                if (showFindBar && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { q ->
                                findQuery = q
                                scope.launch {
                                    findMatches = PdfToolsEngine.searchTextPages(context, currentUri!!, q)
                                    findCursor = 0
                                    findMatches.firstOrNull()?.let { matchedOrig ->
                                        val pos = pageOrder.indexOf(matchedOrig)
                                        if (pos >= 0) currentPagePos = pos
                                    }
                                }
                            },
                            placeholder = { Text("Find text in PDF…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (findMatches.isEmpty()) "0" else "${findCursor + 1}/${findMatches.size}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        IconButton(
                            enabled = findMatches.isNotEmpty(),
                            onClick = {
                                findCursor = (findCursor + 1) % findMatches.size
                                val pos = pageOrder.indexOf(findMatches[findCursor])
                                if (pos >= 0) currentPagePos = pos
                            }
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next match")
                        }
                        IconButton(onClick = { showFindBar = false; findQuery = ""; findMatches = emptyList() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close find")
                        }
                    }
                }

                // Active Annotation Tool Strip
                if (activeTool != PdfActiveTool.NONE && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Tool: ${activeTool.label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        listOf(Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF16A34A), Color(0xFFEAB308), Color(0xFF0F172A)).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .clickable { inkColor = c }
                            )
                        }
                        TextButton(onClick = { activeTool = PdfActiveTool.NONE }) { Text("Done") }
                    }
                }
            }
        },
        bottomBar = {
            if (currentUri != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Read Aloud Mini-Player Bar
                    if (isSpeaking) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Reading Page ${currentPagePos + 1} (${ttsRate}x)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    ttsRate = when (ttsRate) {
                                        0.75f -> 1.0f
                                        1.0f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 0.75f
                                    }
                                    speakCurrentPage()
                                }) { Text("${ttsRate}x") }
                                IconButton(onClick = { stopTts() }) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop reading")
                                }
                            }
                        }
                    }

                    // Bottom 4-Tab Toolbox Bar (Tools, Comments, Fill & Sign, View + Pages + Save)
                    Surface(
                        tonalElevation = 6.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PdfBottomTabBtn("Tools", Icons.Rounded.Build) { activeToolboxTab = PdfToolboxTab.TOOLS }
                            PdfBottomTabBtn("Comments", Icons.Rounded.Comment) { activeToolboxTab = PdfToolboxTab.COMMENTS }
                            PdfBottomTabBtn("Fill & Sign", Icons.Rounded.Edit) { activeToolboxTab = PdfToolboxTab.FILL_SIGN }
                            PdfBottomTabBtn("View", Icons.Rounded.Visibility) { activeToolboxTab = PdfToolboxTab.VIEW }
                            PdfBottomTabBtn("Pages", Icons.Rounded.GridView) { showManagePages = true }
                            PdfBottomTabBtn("Save", Icons.Rounded.SaveAlt) { performSaveEdited() }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(if (nightMode) Color(0xFF0A0A0E) else paperPreset.bgColor.copy(alpha = 0.85f))
        ) {
            if (currentUri == null) {
                // Empty landing state to pick any local PDF
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFDC2626).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "PdfCraft Offline Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Open any local PDF to read, run offline ML Kit OCR, annotate, sign, watermark, encrypt, convert to Word/PPT/Excel, or manage pages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.testTag("pdf_open_document_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Local PDF")
                    }
                }
            } else if (reflowMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (nightMode || paperPreset.isDarkPaper) Color(0xFF101218) else paperPreset.bgColor)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Reading Reflow — Page ${currentPagePos + 1}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (nightMode || paperPreset.isDarkPaper) Color.White else Color(0xFF0F172A)
                    )
                    Text(
                        text = reflowText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (nightMode || paperPreset.isDarkPaper) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                    )
                }
            } else if (continuousScroll) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(pageOrder) { pos, origIdx ->
                        PdfInteractivePageView(
                            pagePos = pos,
                            bitmap = renderedPages[origIdx],
                            rotationDeg = pageRotations[origIdx] ?: 0,
                            zoomScale = zoomScale,
                            nightMode = nightMode,
                            invertFilter = invertMatrix,
                            activeTool = activeTool,
                            inkColor = inkColor,
                            pageStrokes = strokes.filter { it.pageIndex == pos },
                            pageOverlays = overlays.filter { it.pageIndex == pos },
                            activeDragPoints = if (pos == currentPagePos) activeDragPoints else emptyList(),
                            onPageActive = { currentPagePos = pos },
                            onDragPointsChange = { activeDragPoints = it },
                            onCommitStroke = { st ->
                                strokes.add(st)
                                undoStack.add(PdfUndoOp.AddStroke(st))
                                redoStack.clear()
                            },
                            onEraseNear = { nx, ny ->
                                strokes.removeAll { s ->
                                    s.pageIndex == pos && s.pointsNorm.any { hypot(it.first - nx, it.second - ny) < 0.05f }
                                }
                            },
                            onTapOverlay = { nx, ny ->
                                currentPagePos = pos
                                when (activeTool) {
                                    PdfActiveTool.TEXT_BOX, PdfActiveTool.STICKY_NOTE -> {
                                        pendingTextTapNorm = nx to ny
                                        textDialogInput = ""
                                    }
                                    PdfActiveTool.WHITEOUT -> {
                                        val item = PdfOverlayItem(pos, "WHITEOUT", "", nx, ny, 0.24f, 0.06f, Color.White.toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    PdfActiveTool.HIGHLIGHT_AREA -> {
                                        val item = PdfOverlayItem(pos, "HIGHLIGHT_AREA", "", nx, ny, 0.30f, 0.05f, Color(0xFFFFF176).toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    PdfActiveTool.SHAPE_RECT -> {
                                        val item = PdfOverlayItem(pos, "SHAPE", "", nx, ny, 0.26f, 0.12f, inkColor.toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    else -> Unit
                                }
                            }
                        )
                    }
                }
            } else {
                // Single-Page View with prev/next & zoom controls
                val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PdfInteractivePageView(
                            pagePos = currentPagePos,
                            bitmap = renderedPages[origIdx],
                            rotationDeg = pageRotations[origIdx] ?: 0,
                            zoomScale = zoomScale,
                            nightMode = nightMode,
                            invertFilter = invertMatrix,
                            activeTool = activeTool,
                            inkColor = inkColor,
                            pageStrokes = strokes.filter { it.pageIndex == currentPagePos },
                            pageOverlays = overlays.filter { it.pageIndex == currentPagePos },
                            activeDragPoints = activeDragPoints,
                            onPageActive = {},
                            onDragPointsChange = { activeDragPoints = it },
                            onCommitStroke = { st ->
                                strokes.add(st)
                                undoStack.add(PdfUndoOp.AddStroke(st))
                                redoStack.clear()
                            },
                            onEraseNear = { nx, ny ->
                                strokes.removeAll { s ->
                                    s.pageIndex == currentPagePos && s.pointsNorm.any { hypot(it.first - nx, it.second - ny) < 0.05f }
                                }
                            },
                            onTapOverlay = { nx, ny ->
                                when (activeTool) {
                                    PdfActiveTool.TEXT_BOX, PdfActiveTool.STICKY_NOTE -> {
                                        pendingTextTapNorm = nx to ny
                                        textDialogInput = ""
                                    }
                                    PdfActiveTool.WHITEOUT -> {
                                        val item = PdfOverlayItem(currentPagePos, "WHITEOUT", "", nx, ny, 0.24f, 0.06f, Color.White.toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    PdfActiveTool.HIGHLIGHT_AREA -> {
                                        val item = PdfOverlayItem(currentPagePos, "HIGHLIGHT_AREA", "", nx, ny, 0.30f, 0.05f, Color(0xFFFFF176).toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    PdfActiveTool.SHAPE_RECT -> {
                                        val item = PdfOverlayItem(currentPagePos, "SHAPE", "", nx, ny, 0.26f, 0.12f, inkColor.toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                    else -> Unit
                                }
                            }
                        )
                    }

                    // Floating page nav + zoom pill
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                enabled = currentPagePos > 0,
                                onClick = { currentPagePos -= 1 },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page") }
                            Text(
                                "${currentPagePos + 1} / ${pageOrder.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                enabled = currentPagePos < pageOrder.lastIndex,
                                onClick = { currentPagePos += 1 },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page") }
                            IconButton(
                                onClick = { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.8f) },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out") }
                            IconButton(
                                onClick = { zoomScale = (zoomScale + 0.2f).coerceAtMost(2.4f) },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in") }
                        }
                    }
                }
            }

            if (busyMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 8.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(busyMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    // Overflow More Sheet
    if (showMoreSheet && currentUri != null) {
        PdfMoreOverflowSheet(
            docInfo = docInfo,
            onDismiss = { showMoreSheet = false },
            onSaveAs = { performSaveEdited() },
            onFind = { showFindBar = true },
            onShare = { shareCurrentPdf() },
            onPrint = {
                PdfToolsEngine.printPdfUri(context, currentUri!!, docInfo?.title ?: "OneCraft_Document")
            },
            onExportLongImage = {
                scope.launch {
                    busyMessage = "Exporting long image…"
                    PdfToolsEngine.exportPdfAsImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'), true)
                        .onSuccess { Toast.makeText(context, "Saved long image to Pictures/OneCraft", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onExportPageImages = {
                scope.launch {
                    busyMessage = "Exporting page images…"
                    PdfToolsEngine.exportPdfAsImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'), false)
                        .onSuccess { Toast.makeText(context, "Exported ${it.size} page images", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onConvertToWord = { convertCurrentPdf("docx", CraftStudioTool.WORD_CRAFT) },
            onConvertToPpt = { convertCurrentPdf("pptx", CraftStudioTool.DECK_CRAFT) },
            onConvertToExcel = { convertCurrentPdf("xlsx", CraftStudioTool.GRID_CRAFT) },
            onExtractImages = {
                scope.launch {
                    busyMessage = "Extracting embedded images…"
                    PdfToolsEngine.extractEmbeddedImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'))
                        .onSuccess { Toast.makeText(context, "Extracted ${it.size} image(s) to Pictures/OneCraft", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Extraction failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onWatermark = { showWatermarkDialog = true },
            onTogglePageNumbers = {
                addPageNumbers = !addPageNumbers
                Toast.makeText(context, if (addPageNumbers) "Page numbers enabled on Save" else "Page numbers disabled", Toast.LENGTH_SHORT).show()
            },
            onEncrypt = { showEncryptDialog = true },
            onReduceSize = {
                scope.launch {
                    busyMessage = "Compressing PDF…"
                    val name = "Compressed_${System.currentTimeMillis() % 10000}.pdf"
                    PdfToolsEngine.reducePdfSize(context, currentUri!!, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { Toast.makeText(context, "Compression failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onShowDocInfo = { showInfoDialog = true },
            onOpenWithOtherApp = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(currentUri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open PDF with"))
                }.onFailure { Toast.makeText(context, "No external PDF viewer available", Toast.LENGTH_SHORT).show() }
            }
        )
    }

    // 4-Tab Bottom Toolbox Sheet
    activeToolboxTab?.let { tab ->
        PdfToolboxBottomSheet(
            initialTab = tab,
            activeTool = activeTool,
            paperPreset = paperPreset,
            nightMode = nightMode,
            continuousScroll = continuousScroll,
            currentPage = currentPagePos,
            pageCount = pageOrder.size,
            isSpeaking = isSpeaking,
            onDismiss = { activeToolboxTab = null },
            onSelectTool = { activeTool = it },
            onSelectPaper = { preset ->
                paperPreset = preset
                nightMode = preset.isDarkPaper
            },
            onToggleNightMode = { nightMode = it },
            onToggleContinuous = { continuousScroll = it },
            onJumpToPage = { currentPagePos = it },
            onToggleReadAloud = {
                if (isSpeaking) stopTts() else speakCurrentPage()
            },
            onOpenManagePages = { showManagePages = true },
            onOpenSignaturePad = { showSignatureDialog = true },
            onOpenStampPicker = { showStampDialog = true },
            onOpenSymbolPicker = { showSymbolDialog = true },
            onOpenMergePdf = { mergePdfLauncher.launch(arrayOf("application/pdf")) },
            onRunOcr = { runOcrAction() },
            onConvertToWord = { convertCurrentPdf("docx", CraftStudioTool.WORD_CRAFT) },
            onConvertToPpt = { convertCurrentPdf("pptx", CraftStudioTool.DECK_CRAFT) },
            onConvertToExcel = { convertCurrentPdf("xlsx", CraftStudioTool.GRID_CRAFT) },
            onAddWatermark = { showWatermarkDialog = true },
            onAddPageNumbers = {
                addPageNumbers = !addPageNumbers
                Toast.makeText(context, if (addPageNumbers) "Page numbers will be added on Save" else "Page numbers off", Toast.LENGTH_SHORT).show()
            },
            onEncryptPdf = { showEncryptDialog = true }
        )
    }

    // Signature Pad Dialog
    if (showSignatureDialog) {
        PdfSignaturePadDialog(
            onDismiss = { showSignatureDialog = false },
            onConfirmSignature = { sigStrokes ->
                sigStrokes.forEach { pts ->
                    val mapped = pts.map { (x, y) -> (0.55f + x * 0.35f) to (0.76f + y * 0.14f) }
                    val st = PdfInkStroke(currentPagePos, mapped, Color(0xFF0F172A).toArgb(), 5f, false)
                    strokes.add(st)
                    undoStack.add(PdfUndoOp.AddStroke(st))
                }
                redoStack.clear()
                showSignatureDialog = false
                Toast.makeText(context, "Signature placed on Page ${currentPagePos + 1}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Stamp Picker
    if (showStampDialog) {
        PdfStampPickerDialog(
            onDismiss = { showStampDialog = false },
            onSelectStamp = { label, color ->
                val item = PdfOverlayItem(currentPagePos, "STAMP", label, 0.5f, 0.35f, 0.32f, 0.08f, color.toArgb())
                overlays.add(item)
                undoStack.add(PdfUndoOp.AddOverlay(item))
                redoStack.clear()
                showStampDialog = false
            }
        )
    }

    // Symbol Picker
    if (showSymbolDialog) {
        PdfSymbolPickerDialog(
            onDismiss = { showSymbolDialog = false },
            onSelectSymbol = { sym ->
                val item = PdfOverlayItem(currentPagePos, "SYMBOL", sym, 0.45f, 0.5f, 0.2f, 0.06f, Color(0xFF0F172A).toArgb())
                overlays.add(item)
                undoStack.add(PdfUndoOp.AddOverlay(item))
                redoStack.clear()
                showSymbolDialog = false
            }
        )
    }

    // Tap-to-place Text / Sticky Note Dialog
    pendingTextTapNorm?.let { (nx, ny) ->
        AlertDialog(
            onDismissRequest = { pendingTextTapNorm = null },
            title = { Text(if (activeTool == PdfActiveTool.STICKY_NOTE) "Add Sticky Note" else "Insert Text") },
            text = {
                OutlinedTextField(
                    value = textDialogInput,
                    onValueChange = { textDialogInput = it },
                    placeholder = { Text("Enter text…") },
                    singleLine = false
                )
            },
            confirmButton = {
                Button(onClick = {
                    val txt = textDialogInput.trim()
                    if (txt.isNotEmpty()) {
                        val kind = if (activeTool == PdfActiveTool.STICKY_NOTE) "STICKY" else "TEXT"
                        val item = PdfOverlayItem(currentPagePos, kind, txt, nx, ny, 0.3f, 0.06f, inkColor.toArgb())
                        overlays.add(item)
                        undoStack.add(PdfUndoOp.AddOverlay(item))
                        redoStack.clear()
                    }
                    pendingTextTapNorm = null
                }) { Text("Place") }
            },
            dismissButton = { TextButton(onClick = { pendingTextTapNorm = null }) { Text("Cancel") } }
        )
    }

    // Watermark Dialog
    if (showWatermarkDialog) {
        AlertDialog(
            onDismissRequest = { showWatermarkDialog = false },
            title = { Text("PDF Watermark") },
            text = {
                OutlinedTextField(
                    value = watermarkDraft,
                    onValueChange = { watermarkDraft = it },
                    label = { Text("Watermark text") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    watermarkText = watermarkDraft.trim().ifBlank { null }
                    showWatermarkDialog = false
                    performSaveEdited(suffix = "Watermarked")
                }) { Text("Apply & Save") }
            },
            dismissButton = { TextButton(onClick = { showWatermarkDialog = false }) { Text("Cancel") } }
        )
    }

    // AES Encrypt Dialog
    if (showEncryptDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptDialog = false },
            title = { Text("Encrypt PDF (AES-128)") },
            text = {
                OutlinedTextField(
                    value = passwordDraft,
                    onValueChange = { passwordDraft = it },
                    label = { Text("Document password") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = passwordDraft.length >= 3,
                    onClick = {
                        val pwd = passwordDraft
                        passwordDraft = ""
                        showEncryptDialog = false
                        performSaveEdited(password = pwd, suffix = "Protected")
                    }
                ) { Text("Encrypt & Save") }
            },
            dismissButton = { TextButton(onClick = { showEncryptDialog = false }) { Text("Cancel") } }
        )
    }

    // Document Info Dialog
    if (showInfoDialog) {
        val info = docInfo
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Document Information", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Title: ${info?.title ?: "Unknown"}")
                    Text("Author: ${info?.author ?: "Local"}")
                    Text("Pages: ${info?.pageCount ?: 0}")
                    Text("Size: ${(info?.fileSizeBytes ?: 0L) / 1024} KB")
                    Text("Encrypted: ${if (info?.isEncrypted == true) "Yes" else "No"}")
                    Text("Scanned PDF: ${if (info?.isLikelyScanned == true) "Likely (OCR recommended)" else "Searchable text"}")
                }
            },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun PdfBottomTabBtn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun PdfInteractivePageView(
    pagePos: Int,
    bitmap: Bitmap?,
    rotationDeg: Int,
    zoomScale: Float,
    nightMode: Boolean,
    invertFilter: ColorFilter,
    activeTool: PdfActiveTool,
    inkColor: Color,
    pageStrokes: List<PdfInkStroke>,
    pageOverlays: List<PdfOverlayItem>,
    activeDragPoints: List<Pair<Float, Float>>,
    onPageActive: () -> Unit,
    onDragPointsChange: (List<Pair<Float, Float>>) -> Unit,
    onCommitStroke: (PdfInkStroke) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    onTapOverlay: (Float, Float) -> Unit
) {
    val ratio = if (bitmap != null && bitmap.height > 0) {
        (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.55f, 1.6f)
    } else 0.707f

    val isDrawTool = activeTool == PdfActiveTool.PEN || activeTool == PdfActiveTool.HIGHLIGHTER || activeTool == PdfActiveTool.ERASER
    val isTapTool = activeTool == PdfActiveTool.TEXT_BOX || activeTool == PdfActiveTool.STICKY_NOTE ||
        activeTool == PdfActiveTool.WHITEOUT || activeTool == PdfActiveTool.HIGHLIGHT_AREA || activeTool == PdfActiveTool.SHAPE_RECT

    Surface(
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 4.dp,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                rotationZ = rotationDeg.toFloat()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isDrawTool) {
                        Modifier.pointerInput(activeTool, inkColor, pagePos) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onPageActive()
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    if (activeTool == PdfActiveTool.ERASER) {
                                        onEraseNear(nx, ny)
                                    } else {
                                        onDragPointsChange(listOf(nx to ny))
                                    }
                                },
                                onDrag = { change, _ ->
                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    if (activeTool == PdfActiveTool.ERASER) {
                                        onEraseNear(nx, ny)
                                    } else {
                                        onDragPointsChange(activeDragPoints + (nx to ny))
                                    }
                                },
                                onDragEnd = {
                                    if (activeTool != PdfActiveTool.ERASER && activeDragPoints.size >= 2) {
                                        val isHl = activeTool == PdfActiveTool.HIGHLIGHTER
                                        val colorInt = if (isHl) Color(0x66FFEB3B).toArgb() else inkColor.toArgb()
                                        onCommitStroke(
                                            PdfInkStroke(
                                                pageIndex = pagePos,
                                                pointsNorm = activeDragPoints,
                                                colorArgb = colorInt,
                                                strokeWidthPx = if (isHl) 24f else 6f,
                                                isHighlighter = isHl
                                            )
                                        )
                                    }
                                    onDragPointsChange(emptyList())
                                }
                            )
                        }
                    } else if (isTapTool) {
                        Modifier.pointerInput(activeTool, pagePos) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                onTapOverlay(nx, ny)
                            }
                        }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "PDF Page ${pagePos + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = if (nightMode) invertFilter else null,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }

            // Live Ink & Shape Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                pageStrokes.forEach { st ->
                    if (st.pointsNorm.size >= 2) {
                        val path = Path().apply {
                            moveTo(st.pointsNorm.first().first * size.width, st.pointsNorm.first().second * size.height)
                            st.pointsNorm.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                        }
                        drawPath(
                            path = path,
                            color = Color(st.colorArgb),
                            style = Stroke(width = st.strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                if (activeDragPoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(activeDragPoints.first().first * size.width, activeDragPoints.first().second * size.height)
                        activeDragPoints.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                    }
                    val isHl = activeTool == PdfActiveTool.HIGHLIGHTER
                    drawPath(
                        path = path,
                        color = if (isHl) Color(0x66FFEB3B) else inkColor,
                        style = Stroke(width = if (isHl) 24f else 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                pageOverlays.forEach { item ->
                    val cx = item.normX * size.width
                    val cy = item.normY * size.height
                    val w = item.normW * size.width
                    val h = item.normH * size.height
                    when (item.kind) {
                        "WHITEOUT" -> drawRect(Color.White, Offset(cx - w / 2f, cy - h / 2f), Size(w, h))
                        "HIGHLIGHT_AREA" -> drawRect(Color(0x66FFF176), Offset(cx - w / 2f, cy - h / 2f), Size(w, h))
                        "SHAPE" -> drawRect(Color(item.colorArgb), Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(4f))
                    }
                }
            }

            // Text, Stamp, Sticky Note Overlays
            pageOverlays.filter { it.kind in setOf("TEXT", "STAMP", "SYMBOL", "STICKY") }.forEach { item ->
                val bg = when (item.kind) {
                    "STICKY" -> Color(0xFFFFF59D)
                    "STAMP" -> Color(item.colorArgb).copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
                val border = if (item.kind == "STAMP") BorderStroke(1.5.dp, Color(item.colorArgb)) else null
                Surface(
                    color = bg,
                    border = border,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = (item.normX * 220f).dp.coerceIn(8.dp, 220.dp),
                            top = (item.normY * 320f).dp.coerceIn(8.dp, 340.dp)
                        )
                ) {
                    Text(
                        text = item.text,
                        color = if (item.kind == "STICKY") Color(0xFF1E293B) else Color(item.colorArgb),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
