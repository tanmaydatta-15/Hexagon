/*
 * OneCraft — PdfCraft Bottom Sheets, Signature Pad, Stamps & Page Manager Overlay
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatShapes
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.docs.PdfDocumentInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfPaperPreset(val label: String, val bgColor: Color, val isDarkPaper: Boolean) {
    WHITE("White", Color(0xFFFFFFFF), false),
    EYE_MINT("Mint", Color(0xFFC8E6C9), false),
    WARM_CREAM("Cream", Color(0xFFFBE4C6), false),
    PARCHMENT("Parchment", Color(0xFFD8C7A0), false),
    SOFT_GRAY("Gray", Color(0xFFBDBDBD), false),
    OLED_BLACK("Black", Color(0xFF000000), true)
}

enum class PdfToolboxTab(val label: String) {
    TOOLS("Tools"),
    COMMENTS("Comments"),
    FILL_SIGN("Fill & Sign"),
    VIEW("View")
}

enum class PdfActiveTool(val label: String) {
    NONE("Read"),
    PEN("Ink Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser"),
    TEXT_BOX("Add Text"),
    WHITEOUT("Whiteout"),
    STICKY_NOTE("Sticky Note"),
    HIGHLIGHT_AREA("Area Highlight"),
    SHAPE_RECT("Rectangle")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfMoreOverflowSheet(
    docInfo: PdfDocumentInfo?,
    onDismiss: () -> Unit,
    onSaveAs: () -> Unit,
    onFind: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onExportLongImage: () -> Unit,
    onExportPageImages: () -> Unit,
    onConvertToWord: () -> Unit,
    onConvertToPpt: () -> Unit,
    onConvertToExcel: () -> Unit,
    onExtractImages: () -> Unit,
    onWatermark: () -> Unit,
    onTogglePageNumbers: () -> Unit,
    onEncrypt: () -> Unit,
    onReduceSize: () -> Unit,
    onShowDocInfo: () -> Unit,
    onOpenWithOtherApp: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = docInfo?.title ?: "PDF Options",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider()

            val actions = listOf(
                Triple("Save As (Bake Edits)", Icons.Rounded.SaveAlt, onSaveAs),
                Triple("Find in Document", Icons.Rounded.Search, onFind),
                Triple("Share PDF", Icons.Rounded.Share, onShare),
                Triple("Print (Android PrintManager)", Icons.Rounded.Print, onPrint),
                Triple("Export as Long Image", Icons.Rounded.Image, onExportLongImage),
                Triple("Export Pages as Images", Icons.Rounded.Image, onExportPageImages),
                Triple("PDF to Word (.docx)", Icons.Rounded.Description, onConvertToWord),
                Triple("PDF to Slides (.pptx)", Icons.Rounded.Slideshow, onConvertToPpt),
                Triple("PDF to Excel (.xlsx)", Icons.Rounded.GridOn, onConvertToExcel),
                Triple("Batch Extract Images", Icons.Rounded.Image, onExtractImages),
                Triple("Add PDF Watermark", Icons.Rounded.WaterDrop, onWatermark),
                Triple("Add / Toggle Page Numbers", Icons.Rounded.Numbers, onTogglePageNumbers),
                Triple("Encrypt PDF (AES Password)", Icons.Rounded.Lock, onEncrypt),
                Triple("Reduce PDF Size", Icons.Rounded.Compress, onReduceSize),
                Triple("Document Information", Icons.Rounded.Info, onShowDocInfo),
                Triple("Open with Another App", Icons.Rounded.OpenInNew, onOpenWithOtherApp)
            )
            actions.forEach { (label, icon, cb) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            cb()
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolboxBottomSheet(
    initialTab: PdfToolboxTab,
    activeTool: PdfActiveTool,
    paperPreset: PdfPaperPreset,
    nightMode: Boolean,
    continuousScroll: Boolean,
    currentPage: Int,
    pageCount: Int,
    isSpeaking: Boolean,
    onDismiss: () -> Unit,
    onSelectTool: (PdfActiveTool) -> Unit,
    onSelectPaper: (PdfPaperPreset) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onToggleContinuous: (Boolean) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenManagePages: () -> Unit,
    onOpenSignaturePad: () -> Unit,
    onOpenStampPicker: () -> Unit,
    onOpenSymbolPicker: () -> Unit,
    onOpenMergePdf: () -> Unit,
    onRunOcr: () -> Unit,
    onConvertToWord: () -> Unit,
    onConvertToPpt: () -> Unit,
    onConvertToExcel: () -> Unit,
    onAddWatermark: () -> Unit,
    onAddPageNumbers: () -> Unit,
    onEncryptPdf: () -> Unit
) {
    var currentTab by remember(initialTab) { mutableStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 4-tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PdfToolboxTab.entries.forEach { tab ->
                    FilterChip(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        label = { Text(tab.label, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            when (currentTab) {
                PdfToolboxTab.TOOLS -> {
                    ToolboxGridSection(
                        title = "Edit & Organize",
                        items = listOf(
                            ToolboxTile("Manage Pages", Icons.Rounded.GridView, Color(0xFF7C3AED)) {
                                onDismiss(); onOpenManagePages()
                            },
                            ToolboxTile("Merge PDF", Icons.Rounded.MergeType, Color(0xFF2563EB)) {
                                onDismiss(); onOpenMergePdf()
                            },
                            ToolboxTile("OCR Scan", Icons.Rounded.TextFields, Color(0xFF0891B2)) {
                                onDismiss(); onRunOcr()
                            },
                            ToolboxTile("Watermark", Icons.Rounded.WaterDrop, Color(0xFFD97706)) {
                                onDismiss(); onAddWatermark()
                            }
                        )
                    )
                    ToolboxGridSection(
                        title = "Convert & Protect",
                        items = listOf(
                            ToolboxTile("To Word", Icons.Rounded.Description, Color(0xFF2563EB)) {
                                onDismiss(); onConvertToWord()
                            },
                            ToolboxTile("To Slides", Icons.Rounded.Slideshow, Color(0xFFEA580C)) {
                                onDismiss(); onConvertToPpt()
                            },
                            ToolboxTile("To Excel", Icons.Rounded.GridOn, Color(0xFF16A34A)) {
                                onDismiss(); onConvertToExcel()
                            },
                            ToolboxTile("Encrypt", Icons.Rounded.Lock, Color(0xFFDC2626)) {
                                onDismiss(); onEncryptPdf()
                            }
                        )
                    )
                    OutlinedButton(
                        onClick = { onDismiss(); onAddPageNumbers() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Numbers, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Toggle Footer Page Numbers (1 / N)")
                    }
                }

                PdfToolboxTab.COMMENTS -> {
                    ToolboxGridSection(
                        title = "Markup & Annotations",
                        items = listOf(
                            ToolboxTile("Highlighter", Icons.Rounded.Highlight, Color(0xFFEAB308), activeTool == PdfActiveTool.HIGHLIGHTER) {
                                onSelectTool(PdfActiveTool.HIGHLIGHTER); onDismiss()
                            },
                            ToolboxTile("Ink Pen", Icons.Rounded.Draw, Color(0xFFDC2626), activeTool == PdfActiveTool.PEN) {
                                onSelectTool(PdfActiveTool.PEN); onDismiss()
                            },
                            ToolboxTile("Sticky Note", Icons.Rounded.StickyNote2, Color(0xFFF59E0B), activeTool == PdfActiveTool.STICKY_NOTE) {
                                onSelectTool(PdfActiveTool.STICKY_NOTE); onDismiss()
                            },
                            ToolboxTile("Area Box", Icons.Rounded.BorderColor, Color(0xFF10B981), activeTool == PdfActiveTool.HIGHLIGHT_AREA) {
                                onSelectTool(PdfActiveTool.HIGHLIGHT_AREA); onDismiss()
                            }
                        )
                    )
                    ToolboxGridSection(
                        title = "Shapes, Text & Eraser",
                        items = listOf(
                            ToolboxTile("Add Text", Icons.Rounded.TextFields, Color(0xFF2563EB), activeTool == PdfActiveTool.TEXT_BOX) {
                                onSelectTool(PdfActiveTool.TEXT_BOX); onDismiss()
                            },
                            ToolboxTile("Rectangle", Icons.Rounded.CropSquare, Color(0xFF7C3AED), activeTool == PdfActiveTool.SHAPE_RECT) {
                                onSelectTool(PdfActiveTool.SHAPE_RECT); onDismiss()
                            },
                            ToolboxTile("Whiteout", Icons.Rounded.FormatShapes, Color(0xFF64748B), activeTool == PdfActiveTool.WHITEOUT) {
                                onSelectTool(PdfActiveTool.WHITEOUT); onDismiss()
                            },
                            ToolboxTile("Eraser", Icons.Rounded.Brush, Color(0xFFE11D48), activeTool == PdfActiveTool.ERASER) {
                                onSelectTool(PdfActiveTool.ERASER); onDismiss()
                            }
                        )
                    )
                }

                PdfToolboxTab.FILL_SIGN -> {
                    ToolboxGridSection(
                        title = "Signatures, Stamps & Forms",
                        items = listOf(
                            ToolboxTile("Sign Pad", Icons.Rounded.Edit, Color(0xFF2563EB)) {
                                onDismiss(); onOpenSignaturePad()
                            },
                            ToolboxTile("Stamps", Icons.Rounded.Verified, Color(0xFFDC2626)) {
                                onDismiss(); onOpenStampPicker()
                            },
                            ToolboxTile("Form Marks", Icons.Rounded.CheckCircle, Color(0xFF16A34A)) {
                                onDismiss(); onOpenSymbolPicker()
                            },
                            ToolboxTile("Fill Text", Icons.Rounded.TextFields, Color(0xFF7C3AED), activeTool == PdfActiveTool.TEXT_BOX) {
                                onSelectTool(PdfActiveTool.TEXT_BOX); onDismiss()
                            }
                        )
                    )
                }

                PdfToolboxTab.VIEW -> {
                    Text("Paper Background", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PdfPaperPreset.entries.forEach { preset ->
                            val selected = paperPreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPaper(preset) }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(preset.bgColor)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null)
                            Text("Night Mode (Invert Page)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = nightMode, onCheckedChange = onToggleNightMode)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ViewAgenda, contentDescription = null)
                            Text("Continuous Vertical Scroll", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = continuousScroll, onCheckedChange = onToggleContinuous)
                    }

                    if (pageCount > 1) {
                        Column {
                            Text(
                                "Reading Progress: Page ${currentPage + 1} of $pageCount",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Slider(
                                value = currentPage.toFloat(),
                                onValueChange = { onJumpToPage(it.toInt().coerceIn(0, pageCount - 1)) },
                                valueRange = 0f..(pageCount - 1).toFloat()
                            )
                        }
                    }

                    Button(
                        onClick = { onToggleReadAloud(); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isSpeaking) "Stop Read Aloud (TTS)" else "Start Read Aloud (Offline TTS)")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private data class ToolboxTile(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val active: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun ToolboxGridSection(title: String, items: List<ToolboxTile>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { tile ->
                Surface(
                    onClick = tile.onClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (tile.active) tile.color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (tile.active) 1.5.dp else 1.dp,
                        if (tile.active) tile.color else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(tile.icon, contentDescription = tile.label, tint = tile.color, modifier = Modifier.size(22.dp))
                        Text(
                            tile.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PdfSignaturePadDialog(
    onDismiss: () -> Unit,
    onConfirmSignature: (List<List<Pair<Float, Float>>>) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var currentStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sign inside the box below. It will be placed on the current PDF page.",
                    style = MaterialTheme.typography.bodySmall
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = listOf(nx to ny)
                                },
                                onDrag = { change, _ ->
                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = currentStroke + (nx to ny)
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke)
                                    }
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val all = strokes + listOf(currentStroke)
                        all.forEach { pts ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                    pts.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF0F172A),
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = strokes.isNotEmpty(),
                onClick = { onConfirmSignature(strokes.toList()) }
            ) { Text("Place Signature") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { strokes.clear() }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun PdfStampPickerDialog(
    onDismiss: () -> Unit,
    onSelectStamp: (String, Color) -> Unit
) {
    val stamps = listOf(
        "APPROVED" to Color(0xFF16A34A),
        "COMPLETED" to Color(0xFF2563EB),
        "DRAFT" to Color(0xFFD97706),
        "FINAL" to Color(0xFF7C3AED),
        "NOT APPROVED" to Color(0xFFDC2626),
        "VOID" to Color(0xFF475569),
        "VERIFIED ✓" to Color(0xFF059669),
        "REJECTED ✕" to Color(0xFFE11D48)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Stamp", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stamps.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, color) ->
                            Surface(
                                onClick = { onSelectStamp(label, color) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = color.copy(alpha = 0.12f),
                                border = BorderStroke(1.5.dp, color)
                            ) {
                                Text(
                                    text = label,
                                    color = color,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PdfSymbolPickerDialog(
    onDismiss: () -> Unit,
    onSelectSymbol: (String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val symbols = listOf(
        "Date ($today)" to today,
        "Checkmark (✓)" to "✓",
        "Cross (✕)" to "✕",
        "Bullet (•)" to "•",
        "Checkbox (☐)" to "☐",
        "Dash (—)" to "—"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Form Symbol", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                symbols.forEach { (label, value) ->
                    OutlinedButton(
                        onClick = { onSelectSymbol(value) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(label) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PdfManagePagesOverlay(
    pageOrder: List<Int>,
    pageRotations: Map<Int, Int>,
    thumbnails: Map<Int, Bitmap>,
    onClose: () -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onRotateSelected: (Set<Int>) -> Unit,
    onDeleteSelected: (Set<Int>) -> Unit,
    onExtractSelected: (List<Int>) -> Unit,
    onAddBlankPage: () -> Unit,
    onAddRuledPage: () -> Unit,
    onMergeAnotherPdf: () -> Unit,
    onSaveOrganizedPdf: () -> Unit
) {
    BackHandler { onClose() }
    var selectedPositions by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showAddMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("manage_pages_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Manage Pages", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${pageOrder.size} pages • ${selectedPositions.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    selectedPositions = if (selectedPositions.size == pageOrder.size) emptySet()
                    else pageOrder.indices.toSet()
                }) {
                    Text(if (selectedPositions.size == pageOrder.size) "Deselect" else "Select all")
                }
                Button(onClick = onSaveOrganizedPdf, modifier = Modifier.testTag("manage_pages_save")) {
                    Text("Save")
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = selectedPositions.isNotEmpty(),
                        onClick = {
                            val origIds = selectedPositions.mapNotNull { pageOrder.getOrNull(it) }
                            onExtractSelected(origIds)
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Extract")
                    }
                    OutlinedButton(
                        enabled = selectedPositions.isNotEmpty(),
                        onClick = {
                            val origIds = selectedPositions.mapNotNull { pageOrder.getOrNull(it) }.toSet()
                            onRotateSelected(origIds)
                        }
                    ) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotate")
                    }
                    OutlinedButton(onClick = { showAddMenu = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                    OutlinedButton(
                        enabled = selectedPositions.isNotEmpty() && selectedPositions.size < pageOrder.size,
                        onClick = {
                            onDeleteSelected(selectedPositions)
                            selectedPositions = emptySet()
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(pageOrder, key = { pos, origIdx -> "${pos}_$origIdx" }) { pos, origIdx ->
                val isSelected = pos in selectedPositions
                val bmp = thumbnails[origIdx]
                val rotation = pageRotations[origIdx] ?: 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.clickable {
                        selectedPositions = if (isSelected) selectedPositions - pos else selectedPositions + pos
                    }
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${pos + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = rotation.toFloat() }
                                )
                            } else {
                                Text("Page ${origIdx + 1}", color = Color.Gray)
                            }
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                enabled = pos > 0,
                                onClick = { onMovePage(pos, pos - 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move earlier", modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "Page ${pos + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                enabled = pos < pageOrder.lastIndex,
                                onClick = { onMovePage(pos, pos + 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move later", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMenu) {
        AlertDialog(
            onDismissRequest = { showAddMenu = false },
            title = { Text("Add Page", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAddMenu = false; onAddBlankPage() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.NoteAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Append Blank A4 Page")
                    }
                    OutlinedButton(onClick = { showAddMenu = false; onAddRuledPage() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.NoteAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Append Ruled Notebook Page")
                    }
                    OutlinedButton(onClick = { showAddMenu = false; onMergeAnotherPdf() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.MergeType, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Merge Another PDF…")
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddMenu = false }) { Text("Close") } }
        )
    }
}
