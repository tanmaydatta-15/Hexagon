/*
 * OneCraft — PdfCraft Companion Sheets, Overlays & Dialogs
 * Copyright (C) 2025-2026 Tanmay Datta
 * Implements 6 paper presets, 4-tab PDF Toolbox sheet, 15+ overflow actions,
 * 2-column Manage Pages organizer, Finger Signature Pad, Stamps, and Symbols.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.docs.PdfDocumentInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfPaperPreset(val label: String, val bgColor: Color, val isDarkPaper: Boolean) {
    WHITE("White", Color(0xFFF8FAFC), false),
    CREAM("Cream", Color(0xFFFFF8E1), false),
    MINT("Mint", Color(0xFFE8F5E9), false),
    SEPIA("Sepia", Color(0xFFF3E5AB), false),
    SLATE("Slate", Color(0xFF1E293B), true),
    NIGHT("Night", Color(0xFF0A0E17), true)
}

enum class PdfActiveTool(val label: String) {
    NONE("Read"),
    PEN("Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser"),
    TEXT_BOX("Text Box"),
    STICKY_NOTE("Sticky Note"),
    WHITEOUT("Whiteout"),
    HIGHLIGHT_AREA("Highlight Area"),
    SHAPE_RECT("Rectangle")
}

enum class PdfToolboxTab(val label: String) {
    TOOLS("Tools"),
    COMMENTS("Comments"),
    FILL_SIGN("Fill & Sign"),
    VIEW("View")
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
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                docInfo?.title ?: "PDF Options",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${docInfo?.pageCount ?: 0} pages • ${(docInfo?.fileSizeBytes ?: 0L) / 1024} KB",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))

            PdfSheetActionRow("Save Edited Copy", Icons.Rounded.SaveAlt) { onDismiss(); onSaveAs() }
            PdfSheetActionRow("Find in PDF", Icons.Rounded.Search) { onDismiss(); onFind() }
            PdfSheetActionRow("Share PDF", Icons.Rounded.Share) { onDismiss(); onShare() }
            PdfSheetActionRow("Print Document", Icons.Rounded.Print) { onDismiss(); onPrint() }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            PdfSheetActionRow("Convert PDF to Word (.docx)", Icons.Rounded.Description) { onDismiss(); onConvertToWord() }
            PdfSheetActionRow("Convert PDF to PPT (.pptx)", Icons.Rounded.Slideshow) { onDismiss(); onConvertToPpt() }
            PdfSheetActionRow("Convert PDF to Excel (.xlsx)", Icons.Rounded.GridOn) { onDismiss(); onConvertToExcel() }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            PdfSheetActionRow("Export as Long Image", Icons.Rounded.Image) { onDismiss(); onExportLongImage() }
            PdfSheetActionRow("Export Page Images", Icons.Rounded.ContentCopy) { onDismiss(); onExportPageImages() }
            PdfSheetActionRow("Extract Embedded Images", Icons.Rounded.Image) { onDismiss(); onExtractImages() }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            PdfSheetActionRow("Add Watermark", Icons.Rounded.WaterDrop) { onDismiss(); onWatermark() }
            PdfSheetActionRow("Toggle Page Numbers on Save", Icons.Rounded.FormatListNumbered) { onDismiss(); onTogglePageNumbers() }
            PdfSheetActionRow("Encrypt with Password (AES-128)", Icons.Rounded.Lock) { onDismiss(); onEncrypt() }
            PdfSheetActionRow("Reduce File Size", Icons.Rounded.Compress) { onDismiss(); onReduceSize() }
            PdfSheetActionRow("Document Information", Icons.Rounded.Info) { onDismiss(); onShowDocInfo() }
            PdfSheetActionRow("Open With Other App", Icons.Rounded.OpenInNew) { onDismiss(); onOpenWithOtherApp() }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PdfSheetActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val tabs = PdfToolboxTab.entries

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                tabs.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, maxLines = 1) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    PdfToolboxTab.TOOLS -> {
                        Text("Document Conversion & OCR", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Offline OCR", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onDismiss(); onRunOcr() }
                            ToolboxTile("PDF to Word", Icons.Rounded.Description, Modifier.weight(1f)) { onDismiss(); onConvertToWord() }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("PDF to PPT", Icons.Rounded.Slideshow, Modifier.weight(1f)) { onDismiss(); onConvertToPpt() }
                            ToolboxTile("PDF to Excel", Icons.Rounded.GridOn, Modifier.weight(1f)) { onDismiss(); onConvertToExcel() }
                        }
                        Text("Pages & Security", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Manage Pages", Icons.Rounded.GridOn, Modifier.weight(1f)) { onDismiss(); onOpenManagePages() }
                            ToolboxTile("Merge PDFs", Icons.Rounded.Merge, Modifier.weight(1f)) { onDismiss(); onOpenMergePdf() }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Watermark", Icons.Rounded.WaterDrop, Modifier.weight(1f)) { onDismiss(); onAddWatermark() }
                            ToolboxTile("Page Numbers", Icons.Rounded.FormatListNumbered, Modifier.weight(1f)) { onDismiss(); onAddPageNumbers() }
                            ToolboxTile("Encrypt PDF", Icons.Rounded.Lock, Modifier.weight(1f)) { onDismiss(); onEncryptPdf() }
                        }
                    }

                    PdfToolboxTab.COMMENTS -> {
                        Text("Annotate & Markup", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Pen", Icons.Rounded.Draw, Modifier.weight(1f), active = activeTool == PdfActiveTool.PEN) {
                                onSelectTool(PdfActiveTool.PEN); onDismiss()
                            }
                            ToolboxTile("Highlighter", Icons.Rounded.Highlight, Modifier.weight(1f), active = activeTool == PdfActiveTool.HIGHLIGHTER) {
                                onSelectTool(PdfActiveTool.HIGHLIGHTER); onDismiss()
                            }
                            ToolboxTile("Eraser", Icons.Rounded.DeleteOutline, Modifier.weight(1f), active = activeTool == PdfActiveTool.ERASER) {
                                onSelectTool(PdfActiveTool.ERASER); onDismiss()
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Sticky Note", Icons.Rounded.EditNote, Modifier.weight(1f), active = activeTool == PdfActiveTool.STICKY_NOTE) {
                                onSelectTool(PdfActiveTool.STICKY_NOTE); onDismiss()
                            }
                            ToolboxTile("Highlight Box", Icons.Rounded.Highlight, Modifier.weight(1f), active = activeTool == PdfActiveTool.HIGHLIGHT_AREA) {
                                onSelectTool(PdfActiveTool.HIGHLIGHT_AREA); onDismiss()
                            }
                            ToolboxTile("Rectangle", Icons.Rounded.BorderColor, Modifier.weight(1f), active = activeTool == PdfActiveTool.SHAPE_RECT) {
                                onSelectTool(PdfActiveTool.SHAPE_RECT); onDismiss()
                            }
                        }
                    }

                    PdfToolboxTab.FILL_SIGN -> {
                        Text("Fill & Sign Forms", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Signature Pad", Icons.Rounded.Draw, Modifier.weight(1f)) { onDismiss(); onOpenSignaturePad() }
                            ToolboxTile("Add Text", Icons.Rounded.TextFields, Modifier.weight(1f), active = activeTool == PdfActiveTool.TEXT_BOX) {
                                onSelectTool(PdfActiveTool.TEXT_BOX); onDismiss()
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Stamps", Icons.Rounded.Verified, Modifier.weight(1f)) { onDismiss(); onOpenStampPicker() }
                            ToolboxTile("Symbols & Date", Icons.Rounded.CheckCircle, Modifier.weight(1f)) { onDismiss(); onOpenSymbolPicker() }
                            ToolboxTile("Whiteout", Icons.Rounded.DeleteOutline, Modifier.weight(1f), active = activeTool == PdfActiveTool.WHITEOUT) {
                                onSelectTool(PdfActiveTool.WHITEOUT); onDismiss()
                            }
                        }
                    }

                    PdfToolboxTab.VIEW -> {
                        Text("Paper Theme", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PdfPaperPreset.entries) { preset ->
                                FilterChip(
                                    selected = paperPreset == preset,
                                    onClick = { onSelectPaper(preset) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(preset.bgColor)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Night Invert Mode", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = nightMode, onCheckedChange = onToggleNightMode)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Continuous Vertical Scroll", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = continuousScroll, onCheckedChange = onToggleContinuous)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Read Aloud (Offline TTS)", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { onToggleReadAloud(); onDismiss() }) {
                                Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSpeaking) "Stop" else "Read Page")
                            }
                        }

                        if (pageCount > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Jump to Page (${currentPage + 1}/$pageCount)", style = MaterialTheme.typography.bodyMedium)
                                Row {
                                    IconButton(enabled = currentPage > 0, onClick = { onJumpToPage(currentPage - 1) }) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                                    }
                                    IconButton(enabled = currentPage < pageCount - 1, onClick = { onJumpToPage(currentPage + 1) }) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolboxTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (active) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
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
    var selectedPositions by remember { mutableStateOf(setOf<Int>()) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pdf_manage_pages_overlay"),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Manage Pages")
                }
                Text(
                    "Manage Pages (${pageOrder.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onSaveOrganizedPdf, shape = CircleShape) {
                    Text("Save")
                }
            }
        },
        bottomBar = {
            Surface(tonalElevation = 6.dp) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedPositions.size == 1) {
                        val pos = selectedPositions.first()
                        item {
                            OutlinedButton(
                                enabled = pos > 0,
                                onClick = {
                                    onMovePage(pos, pos - 1)
                                    selectedPositions = setOf(pos - 1)
                                }
                            ) { Text("Move Left") }
                        }
                        item {
                            OutlinedButton(
                                enabled = pos < pageOrder.lastIndex,
                                onClick = {
                                    onMovePage(pos, pos + 1)
                                    selectedPositions = setOf(pos + 1)
                                }
                            ) { Text("Move Right") }
                        }
                    }
                    if (selectedPositions.isNotEmpty()) {
                        item {
                            OutlinedButton(onClick = {
                                val origSet = selectedPositions.mapNotNull { pageOrder.getOrNull(it) }.toSet()
                                onRotateSelected(origSet)
                            }) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rotate")
                            }
                        }
                        item {
                            OutlinedButton(onClick = {
                                val origList = selectedPositions.sorted().mapNotNull { pageOrder.getOrNull(it) }
                                onExtractSelected(origList)
                            }) { Text("Extract") }
                        }
                        item {
                            OutlinedButton(
                                enabled = pageOrder.size - selectedPositions.size >= 1,
                                onClick = {
                                    onDeleteSelected(selectedPositions)
                                    selectedPositions = emptySet()
                                }
                            ) { Text("Delete") }
                        }
                    }
                    item {
                        OutlinedButton(onClick = onAddBlankPage) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Blank Page")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onAddRuledPage) { Text("+ Ruled Page") }
                    }
                    item {
                        OutlinedButton(onClick = onMergeAnotherPdf) { Text("Merge PDF") }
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
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(pageOrder) { pos, origIdx ->
                val isSelected = pos in selectedPositions
                val rot = pageRotations[origIdx] ?: 0
                val bmp = thumbnails[origIdx]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 2.dp,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 0.75.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedPositions = if (isSelected) selectedPositions - pos else selectedPositions + pos
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(8.dp))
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
                                        .graphicsLayer { rotationZ = rot.toFloat() }
                                )
                            } else {
                                Text("Page ${origIdx + 1}", color = Color.DarkGray)
                            }
                        }
                        Text(
                            "Page ${pos + 1}" + if (rot != 0) " (${rot}°)" else "",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
                Text("Sign inside the box below:", style = MaterialTheme.typography.labelSmall)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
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
                                    if (currentStroke.size >= 2) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size >= 2) {
                                val p = Path().apply {
                                    moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                    pts.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                                }
                                drawPath(p, Color(0xFF0F172A), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                    Text("Clear Signature")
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
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
        "VOID" to Color(0xFF64748B),
        "CONFIDENTIAL" to Color(0xFFB91C1C),
        "VERIFIED ✓" to Color(0xFF059669)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Stamp", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stamps.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (label, color) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = color.copy(alpha = 0.12f),
                                border = BorderStroke(1.2.dp, color),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectStamp(label, color) }
                            ) {
                                Text(
                                    label,
                                    color = color,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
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
    val today = remember { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
    val symbols = listOf(
        "Date: $today",
        "✓",
        "✕",
        "•",
        "☐",
        "—"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Symbol / Date", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                symbols.forEach { sym ->
                    OutlinedButton(
                        onClick = { onSelectSymbol(sym) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(sym, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
