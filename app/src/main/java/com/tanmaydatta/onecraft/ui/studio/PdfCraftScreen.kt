/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * PdfCraft Document Reader & Signer powered by Android PdfRenderer & PdfDocument.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private enum class PdfToolMode(val label: String) {
    VIEW("Read"),
    PEN("Pen"),
    HIGHLIGHT("Highlight"),
    SIGN("Stamp Sign")
}

private data class PdfInkStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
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
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    val pageOrder = remember { mutableStateListOf<Int>() }
    var currentPos by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var darkInvert by remember { mutableStateOf(false) }
    var toolMode by remember { mutableStateOf(PdfToolMode.VIEW) }

    val pageAnnotations = remember { mutableStateMapOf<Int, MutableList<PdfInkStroke>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var savedSignatureStrokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var showSignatureDialog by remember { mutableStateOf(false) }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pdfUri = uri
        }
    }

    DisposableEffect(pdfUri) {
        val uri = pdfUri
        if (uri != null) {
            runCatching {
                val fd = context.contentResolver.openFileDescriptor(uri, "r")
                if (fd != null) {
                    val r = PdfRenderer(fd)
                    pfd = fd
                    renderer = r
                    pageOrder.clear()
                    repeat(r.pageCount) { pageOrder.add(it) }
                    currentPos = 0
                }
            }.onFailure {
                onShowMessage("Unable to open PDF: ${it.message}")
            }
        }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            renderer = null
            pfd = null
        }
    }

    LaunchedEffect(renderer, currentPos, pageOrder.size) {
        val r = renderer ?: return@LaunchedEffect
        val pageIdx = pageOrder.getOrNull(currentPos) ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                r.openPage(pageIdx).use { page ->
                    val scale = 2
                    val bmp = Bitmap.createBitmap(
                        (page.width * scale).coerceAtMost(1600),
                        (page.height * scale).coerceAtMost(2200),
                        Bitmap.Config.ARGB_8888
                    )
                    val c = AndroidCanvas(bmp)
                    c.drawColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
        pageBitmap = rendered
    }

    val activePageIndex = pageOrder.getOrNull(currentPos) ?: 0
    val currentStrokes = pageAnnotations.getOrPut(activePageIndex) { mutableStateListOf() }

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
                title = "PdfCraft Reader",
                subtitle = if (pageOrder.isNotEmpty()) "Page ${currentPos + 1} of ${pageOrder.size} • Native PdfRenderer" else "Open any PDF to read, annotate, reorder & sign",
                onBack = onBack,
                backTestTag = "pdf_craft_back_btn"
            )

            // Toolbar Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                    shape = CircleShape,
                    modifier = Modifier.testTag("pdf_open_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
                FilterChip(
                    selected = darkInvert,
                    onClick = { darkInvert = !darkInvert },
                    label = { Text("Invert") },
                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                OutlinedButton(
                    onClick = { showSignatureDialog = true },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sign")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PdfToolMode.entries.forEach { m ->
                    FilterChip(
                        selected = toolMode == m,
                        onClick = {
                            if (m == PdfToolMode.SIGN && savedSignatureStrokes.isEmpty()) {
                                showSignatureDialog = true
                            }
                            toolMode = m
                        },
                        label = { Text(m.label) }
                    )
                }
            }

            // PDF Viewport + Annotation Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .pointerInput(toolMode, activePageIndex, savedSignatureStrokes) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (toolMode == PdfToolMode.SIGN && savedSignatureStrokes.isNotEmpty()) {
                                    savedSignatureStrokes.forEach { sig ->
                                        val translated = sig.map { pt -> Offset(start.x + pt.x * 0.45f, start.y + pt.y * 0.45f) }
                                        currentStrokes.add(PdfInkStroke(translated, Color(0xFF111111), 4.5f, 1f))
                                    }
                                    onShowMessage("Stamped signature on page ${currentPos + 1}")
                                } else if (toolMode == PdfToolMode.PEN || toolMode == PdfToolMode.HIGHLIGHT) {
                                    activeStroke = listOf(start)
                                }
                            },
                            onDrag = { change, _ ->
                                if (toolMode == PdfToolMode.PEN || toolMode == PdfToolMode.HIGHLIGHT) {
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                }
                            },
                            onDragEnd = {
                                if (activeStroke.size >= 2) {
                                    val stroke = if (toolMode == PdfToolMode.HIGHLIGHT) {
                                        PdfInkStroke(activeStroke, Color(0xFFFACC15), 24f, 0.36f)
                                    } else {
                                        PdfInkStroke(activeStroke, Color(0xFFB80F24), 5f, 1f)
                                    }
                                    currentStrokes.add(stroke)
                                }
                                activeStroke = emptyList()
                            },
                            onDragCancel = { activeStroke = emptyList() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = pageBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF page ${currentPos + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (darkInvert) ColorFilter.colorMatrix(invertColorMatrix) else null,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        currentStrokes.forEach { s -> drawPdfStroke(s) }
                        if (activeStroke.size >= 2) {
                            drawPdfStroke(
                                if (toolMode == PdfToolMode.HIGHLIGHT)
                                    PdfInkStroke(activeStroke, Color(0xFFFACC15), 24f, 0.36f)
                                else
                                    PdfInkStroke(activeStroke, Color(0xFFB80F24), 5f, 1f)
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BorderColor, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("No PDF loaded yet", fontWeight = FontWeight.Bold)
                        Text("Tap Open to inspect, annotate, reorder, or sign a PDF offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Bottom Page Navigation, Reorder & Export Bar
            if (pageOrder.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                if (currentPos < pageOrder.lastIndex) {
                                    val tmp = pageOrder[currentPos]
                                    pageOrder[currentPos] = pageOrder[currentPos + 1]
                                    pageOrder[currentPos + 1] = tmp
                                    onShowMessage("Swapped page ${currentPos + 1} ↔ ${currentPos + 2}")
                                }
                            },
                            enabled = pageOrder.size > 1 && currentPos < pageOrder.lastIndex
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap page order")
                        }
                    }

                    Button(
                        onClick = {
                            val r = renderer ?: return@Button
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val doc = PdfDocument()
                                        pageOrder.forEachIndexed { outIdx, origIdx ->
                                            r.openPage(origIdx).use { p ->
                                                val pageInfo = PdfDocument.PageInfo.Builder(p.width, p.height, outIdx + 1).create()
                                                val outPage = doc.startPage(pageInfo)
                                                val bmp = Bitmap.createBitmap(p.width, p.height, Bitmap.Config.ARGB_8888)
                                                val c = AndroidCanvas(bmp)
                                                c.drawColor(android.graphics.Color.WHITE)
                                                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                                outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                                                bmp.recycle()
                                                pageAnnotations[origIdx]?.forEach { stroke ->
                                                    if (stroke.points.size >= 2) {
                                                        val ap = AndroidPath().apply {
                                                            moveTo(stroke.points.first().x * 0.5f, stroke.points.first().y * 0.5f)
                                                            stroke.points.drop(1).forEach { pt -> lineTo(pt.x * 0.5f, pt.y * 0.5f) }
                                                        }
                                                        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                                            style = AndroidPaint.Style.STROKE
                                                            strokeWidth = stroke.widthPx * 0.5f
                                                            strokeCap = AndroidPaint.Cap.ROUND
                                                            color = stroke.color.toArgb()
                                                            alpha = (stroke.alpha * 255).toInt()
                                                        }
                                                        outPage.canvas.drawPath(ap, paint)
                                                    }
                                                }
                                                doc.finishPage(outPage)
                                            }
                                        }
                                        val bos = ByteArrayOutputStream()
                                        doc.writeTo(bos)
                                        doc.close()
                                        OneCraftStorageExporter.saveBytesToDocuments(
                                            context,
                                            "PdfCraft_Signed_${System.currentTimeMillis()}.pdf",
                                            "application/pdf",
                                            bos.toByteArray()
                                        ).getOrThrow()
                                    }
                                }
                                onShowMessage(if (res.isSuccess) "Saved annotated PDF to Documents/OneCraft/" else "PDF export failed")
                            }
                        },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export PDF")
                    }
                }
            }
        }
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
                            drawPdfStroke(PdfInkStroke(pts, Color(0xFF111111), 6f, 1f))
                        }
                        if (draftCurrent.size >= 2) {
                            drawPdfStroke(PdfInkStroke(draftCurrent, Color(0xFF111111), 6f, 1f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    savedSignatureStrokes = draftStrokes.toList()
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPdfStroke(stroke: PdfInkStroke) {
    if (stroke.points.size < 2) return
    val p = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        for (i in 1 until stroke.points.size) lineTo(stroke.points[i].x, stroke.points[i].y)
    }
    drawPath(
        path = p,
        color = stroke.color.copy(alpha = stroke.alpha),
        style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
