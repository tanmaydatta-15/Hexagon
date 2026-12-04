/*
 * OneCraft — Offline WPS Office & One Read Hub (Docs Tab)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.docs.OfflineTemplatesCatalog
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.TemplateCategory
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import kotlinx.coroutines.launch

private enum class DocsWorkspaceSegment(val label: String) {
    ALL_TOOLS("All Tools"),
    PDF("PDF"),
    OFFICE("Office"),
    ONENOTE("OneNote"),
    SCANNER("Scanner")
}

private enum class PendingPdfConversion {
    TO_WORD, TO_PPT, TO_EXCEL, COMPRESS
}

@Composable
fun DocsHubScreen(
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    notePageCount: Int,
    onRefreshScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTool: (CraftStudioTool, Uri?) -> Unit,
    onOpenTemplate: (OfflineDocTemplate) -> Unit,
    onOpenFileBrowser: (DocCategory, String?) -> Unit,
    onOpenDocumentRecord: (DocumentRecordEntity) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()

    var searchQuery by remember { mutableStateOf("") }
    var selectedSegment by remember { mutableStateOf(DocsWorkspaceSegment.ALL_TOOLS) }
    var selectedTemplateCategory by remember { mutableStateOf(TemplateCategory.RESUME) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var pendingConversion by remember { mutableStateOf(PendingPdfConversion.TO_WORD) }

    // Zero-permission Photo Picker for Images to PDF
    val imagesToPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                busyMessage = "Building PDF from ${uris.size} image(s)…"
                val name = "Images_${System.currentTimeMillis() % 100000}.pdf"
                PdfToolsEngine.imagesToPdf(context, uris, name)
                    .onSuccess { pdfUri ->
                        onDocumentSaved(pdfUri, name)
                        Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                        onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri)
                    }
                    .onFailure {
                        Toast.makeText(context, "Image to PDF failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                busyMessage = null
            }
        }
    }

    // SAF single PDF picker for PDF -> Word / PPT / Excel / Compress
    val singlePdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stamp = System.currentTimeMillis() % 100000
                when (pendingConversion) {
                    PendingPdfConversion.TO_WORD -> {
                        busyMessage = "Converting PDF to Word (.docx)…"
                        PdfToolsEngine.convertPdfToOffice(context, uri, "Converted_$stamp", "docx")
                            .onSuccess { outUri ->
                                onDocumentSaved(outUri, "Converted_$stamp.docx")
                                Toast.makeText(context, "Saved Converted_$stamp.docx", Toast.LENGTH_SHORT).show()
                                onOpenTool(CraftStudioTool.WORD_CRAFT, outUri)
                            }
                            .onFailure {
                                Toast.makeText(context, "Conversion failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    PendingPdfConversion.TO_PPT -> {
                        busyMessage = "Converting PDF to Slides (.pptx)…"
                        PdfToolsEngine.convertPdfToOffice(context, uri, "Slides_$stamp", "pptx")
                            .onSuccess { outUri ->
                                onDocumentSaved(outUri, "Slides_$stamp.pptx")
                                Toast.makeText(context, "Saved Slides_$stamp.pptx", Toast.LENGTH_SHORT).show()
                                onOpenTool(CraftStudioTool.DECK_CRAFT, outUri)
                            }
                            .onFailure {
                                Toast.makeText(context, "Conversion failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    PendingPdfConversion.TO_EXCEL -> {
                        busyMessage = "Converting PDF to Excel (.xlsx)…"
                        PdfToolsEngine.convertPdfToOffice(context, uri, "Table_$stamp", "xlsx")
                            .onSuccess { outUri ->
                                onDocumentSaved(outUri, "Table_$stamp.xlsx")
                                Toast.makeText(context, "Saved Table_$stamp.xlsx", Toast.LENGTH_SHORT).show()
                                onOpenTool(CraftStudioTool.GRID_CRAFT, outUri)
                            }
                            .onFailure {
                                Toast.makeText(context, "Conversion failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    PendingPdfConversion.COMPRESS -> {
                        busyMessage = "Reducing PDF file size…"
                        val name = "Compressed_$stamp.pdf"
                        PdfToolsEngine.reducePdfSize(context, uri, name)
                            .onSuccess { outUri ->
                                onDocumentSaved(outUri, name)
                                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                                onOpenTool(CraftStudioTool.PDF_CRAFT, outUri)
                            }
                            .onFailure {
                                Toast.makeText(context, "Compress failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
                busyMessage = null
            }
        }
    }

    // SAF multi-PDF picker for Merge PDF
    val mergePdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size >= 2) {
            scope.launch {
                busyMessage = "Merging ${uris.size} PDFs…"
                val name = "Merged_${System.currentTimeMillis() % 100000}.pdf"
                PdfToolsEngine.mergePdfs(context, uris, name)
                    .onSuccess { outUri ->
                        onDocumentSaved(outUri, name)
                        Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                        onOpenTool(CraftStudioTool.PDF_CRAFT, outUri)
                    }
                    .onFailure {
                        Toast.makeText(context, "Merge failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                busyMessage = null
            }
        } else if (uris.size == 1) {
            Toast.makeText(context, "Select at least 2 PDF files to merge", Toast.LENGTH_SHORT).show()
        }
    }

    val counts = remember(activeDocuments, trashedDocuments) {
        mapOf(
            DocCategory.ALL to activeDocuments.size,
            DocCategory.PDF to activeDocuments.count { it.category == DocCategory.PDF.key },
            DocCategory.WORD to activeDocuments.count { it.category == DocCategory.WORD.key },
            DocCategory.EXCEL to activeDocuments.count { it.category == DocCategory.EXCEL.key },
            DocCategory.PPT to activeDocuments.count { it.category == DocCategory.PPT.key },
            DocCategory.TXT to activeDocuments.count { it.category == DocCategory.TXT.key },
            DocCategory.DIRECTORIES to activeDocuments.map { it.parentFolder }.distinct().size,
            DocCategory.FAVORITES to activeDocuments.count { it.isFavorite },
            DocCategory.RECYCLE_BIN to trashedDocuments.size
        )
    }

    val searchMatches = remember(activeDocuments, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) emptyList()
        else activeDocuments.filter {
            it.displayName.lowercase().contains(q) ||
                it.parentFolder.lowercase().contains(q) ||
                it.extension.lowercase().contains(q)
        }.take(12)
    }

    val recentDocs = remember(activeDocuments) {
        activeDocuments.sortedByDescending { maxOf(it.lastOpenedAtMs, it.modifiedAtMs) }.take(6)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("docs_hub_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header & Instant Local Search Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Docs & Office",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "100% offline • ${activeDocuments.size} local files • $notePageCount notes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onRefreshScan,
                                modifier = Modifier.testTag("docs_refresh_scan_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Scan Local Documents")
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("docs_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("docs_search_input"),
                        placeholder = {
                            Text(
                                "Search PDFs, Word, Excel, PPT, Scans & Notes",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            // Instant Local Search Results
            if (searchQuery.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Local Matches (${searchMatches.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (searchMatches.isEmpty()) {
                                Text(
                                    text = "No matching local documents found.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                searchMatches.forEach { doc ->
                                    CompactDocumentRow(doc = doc, onClick = { onOpenDocumentRecord(doc) })
                                }
                            }
                        }
                    }
                }
            }

            // 2. Segmented Workspace Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DocsWorkspaceSegment.entries.forEach { seg ->
                        val selected = selectedSegment == seg
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSegment = seg },
                            label = {
                                Text(
                                    seg.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("docs_segment_${seg.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // 3. Hero Action Cards (PDF Page 23 Pastel Trio)
            if (selectedSegment == DocsWorkspaceSegment.ALL_TOOLS ||
                selectedSegment == DocsWorkspaceSegment.PDF ||
                selectedSegment == DocsWorkspaceSegment.SCANNER
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroPastelCard(
                            title = "Quick Scan",
                            subtitle = "ID • Book • OCR",
                            icon = Icons.Rounded.DocumentScanner,
                            lightBg = Color(0xFFF1E8FF),
                            darkBg = Color(0xFF2B2140),
                            accent = Color(0xFF7C3AED),
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_quick_scan"),
                            onClick = { onOpenTool(CraftStudioTool.SCAN_CRAFT, null) }
                        )
                        HeroPastelCard(
                            title = "Images to PDF",
                            subtitle = "Multi-photo A4",
                            icon = Icons.Rounded.Image,
                            lightBg = Color(0xFFFFE9E5),
                            darkBg = Color(0xFF3E2220),
                            accent = Color(0xFFE11D48),
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_images_to_pdf"),
                            onClick = {
                                imagesToPdfPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        HeroPastelCard(
                            title = "PDF to Word",
                            subtitle = "DOCX & OCR",
                            icon = Icons.Rounded.Transform,
                            lightBg = Color(0xFFE5F2FF),
                            darkBg = Color(0xFF1C2D42),
                            accent = Color(0xFF2563EB),
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_pdf_to_word"),
                            onClick = {
                                pendingConversion = PendingPdfConversion.TO_WORD
                                singlePdfPicker.launch(arrayOf("application/pdf"))
                            }
                        )
                    }
                }
            }

            // 4. Quick-Launch Colorful Icon Grid (PDF Page 24 — zero cloud/VIP/ads)
            if (selectedSegment == DocsWorkspaceSegment.ALL_TOOLS ||
                selectedSegment == DocsWorkspaceSegment.OFFICE ||
                selectedSegment == DocsWorkspaceSegment.ONENOTE
            ) {
                item {
                    SectionHeaderRow(title = "Office & Notes Suite", trailing = "100% Local")
                    Spacer(Modifier.height(8.dp))
                    val row1 = listOf(
                        QuickAppTile("Docs", "Word", Icons.Rounded.Description, Color(0xFF2563EB)) {
                            onOpenTool(CraftStudioTool.WORD_CRAFT, null)
                        },
                        QuickAppTile("Slides", "PPT", Icons.Rounded.Slideshow, Color(0xFFEA580C)) {
                            onOpenTool(CraftStudioTool.DECK_CRAFT, null)
                        },
                        QuickAppTile("Sheets", "Excel", Icons.Rounded.GridOn, Color(0xFF16A34A)) {
                            onOpenTool(CraftStudioTool.GRID_CRAFT, null)
                        },
                        QuickAppTile("PDF", "Reader", Icons.Rounded.PictureAsPdf, Color(0xFFDC2626)) {
                            onOpenTool(CraftStudioTool.PDF_CRAFT, null)
                        }
                    )
                    val row2 = listOf(
                        QuickAppTile("OneNote", "Notes", Icons.Rounded.EditNote, Color(0xFF7C3AED)) {
                            onOpenTool(CraftStudioTool.NOTE_CRAFT, null)
                        },
                        QuickAppTile("Scanner", "Camera", Icons.Rounded.DocumentScanner, Color(0xFF0891B2)) {
                            onOpenTool(CraftStudioTool.SCAN_CRAFT, null)
                        },
                        QuickAppTile("My Docs", "Folders", Icons.Rounded.FolderOpen, Color(0xFFD97706)) {
                            onOpenFileBrowser(DocCategory.DIRECTORIES, null)
                        },
                        QuickAppTile("Download", "Local", Icons.Rounded.Download, Color(0xFF4F46E5)) {
                            onOpenFileBrowser(DocCategory.ALL, "Download")
                        }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAppRow(row1)
                        QuickAppRow(row2)
                    }
                }
            }

            // 5. OneNote Highlight Banner when ONENOTE segment is chosen
            if (selectedSegment == DocsWorkspaceSegment.ONENOTE) {
                item {
                    Surface(
                        onClick = { onOpenTool(CraftStudioTool.NOTE_CRAFT, null) },
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDark) Color(0xFF2A1D42) else Color(0xFFF3EBFF),
                        border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_notecraft_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF7C3AED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Open NoteCraft Workspace",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "Notebooks, Color Sections, Sticky Notes, Freehand Ink, Voice Memos, Biometric Lock & Offline Math Solver",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 6. Local File Type Dashboard (PDF Page 15 — 2-Column Pastel Cards with Live Room Counts)
            if (selectedSegment == DocsWorkspaceSegment.ALL_TOOLS ||
                selectedSegment == DocsWorkspaceSegment.OFFICE
            ) {
                item {
                    SectionHeaderRow(title = "Local Files", trailing = "Tap to browse")
                    Spacer(Modifier.height(8.dp))
                    val tiles = listOf(
                        FileCategoryTileSpec(DocCategory.ALL, Icons.Rounded.ViewModule, Color(0xFF2563EB), Color(0xFFEFF6FF), Color(0xFF1A2842)),
                        FileCategoryTileSpec(DocCategory.PDF, Icons.Rounded.PictureAsPdf, Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFF3A1D1F)),
                        FileCategoryTileSpec(DocCategory.WORD, Icons.Rounded.Description, Color(0xFF1D4ED8), Color(0xFFDBEAFE), Color(0xFF1A2744)),
                        FileCategoryTileSpec(DocCategory.EXCEL, Icons.Rounded.TableChart, Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFF173123)),
                        FileCategoryTileSpec(DocCategory.PPT, Icons.Rounded.Slideshow, Color(0xFFEA580C), Color(0xFFFFEDD5), Color(0xFF3A2416)),
                        FileCategoryTileSpec(DocCategory.TXT, Icons.Rounded.TextFields, Color(0xFF475569), Color(0xFFF1F5F9), Color(0xFF252A34)),
                        FileCategoryTileSpec(DocCategory.DIRECTORIES, Icons.Rounded.Folder, Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFF382C15)),
                        FileCategoryTileSpec(DocCategory.FAVORITES, Icons.Rounded.Star, Color(0xFFEAB308), Color(0xFFFEF9C3), Color(0xFF352F14)),
                        FileCategoryTileSpec(DocCategory.RECYCLE_BIN, Icons.Rounded.DeleteOutline, Color(0xFF64748B), Color(0xFFF1F5F9), Color(0xFF232730))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tiles.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { spec ->
                                    val count = counts[spec.category] ?: 0
                                    LocalFileTypeCard(
                                        spec = spec,
                                        count = count,
                                        isDark = isDark,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("file_cat_${spec.category.key.lowercase()}"),
                                        onClick = { onOpenFileBrowser(spec.category, null) }
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 7. Create & Convert + Edit & Manage PDF Tool Grids (PDF Page 18)
            if (selectedSegment == DocsWorkspaceSegment.ALL_TOOLS ||
                selectedSegment == DocsWorkspaceSegment.PDF ||
                selectedSegment == DocsWorkspaceSegment.SCANNER
            ) {
                item {
                    SectionHeaderRow(title = "Create & Convert", trailing = "PDFBox + OCR")
                    Spacer(Modifier.height(8.dp))
                    val convertTools = listOf(
                        ToolActionItem("Images → PDF", Icons.Rounded.Image, Color(0xFFE11D48)) {
                            imagesToPdfPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        ToolActionItem("PDF → Word", Icons.Rounded.Description, Color(0xFF2563EB)) {
                            pendingConversion = PendingPdfConversion.TO_WORD
                            singlePdfPicker.launch(arrayOf("application/pdf"))
                        },
                        ToolActionItem("PDF → Slides", Icons.Rounded.Slideshow, Color(0xFFEA580C)) {
                            pendingConversion = PendingPdfConversion.TO_PPT
                            singlePdfPicker.launch(arrayOf("application/pdf"))
                        },
                        ToolActionItem("PDF → Excel", Icons.Rounded.GridOn, Color(0xFF16A34A)) {
                            pendingConversion = PendingPdfConversion.TO_EXCEL
                            singlePdfPicker.launch(arrayOf("application/pdf"))
                        }
                    )
                    ToolActionRow(convertTools)

                    Spacer(Modifier.height(14.dp))
                    SectionHeaderRow(title = "Edit & Manage PDF", trailing = "On-device")
                    Spacer(Modifier.height(8.dp))
                    val manageTools = listOf(
                        ToolActionItem("Merge PDF", Icons.Rounded.MergeType, Color(0xFF7C3AED)) {
                            mergePdfPicker.launch(arrayOf("application/pdf"))
                        },
                        ToolActionItem("Compress PDF", Icons.Rounded.Compress, Color(0xFF0891B2)) {
                            pendingConversion = PendingPdfConversion.COMPRESS
                            singlePdfPicker.launch(arrayOf("application/pdf"))
                        },
                        ToolActionItem("Watermark", Icons.Rounded.WaterDrop, Color(0xFFD97706)) {
                            onOpenTool(CraftStudioTool.PDF_CRAFT, null)
                        },
                        ToolActionItem("Protect / Sign", Icons.Rounded.Lock, Color(0xFFDC2626)) {
                            onOpenTool(CraftStudioTool.PDF_CRAFT, null)
                        }
                    )
                    ToolActionRow(manageTools)
                }
            }

            // 8. Offline Templates Gallery (PDF Page 19)
            if (selectedSegment == DocsWorkspaceSegment.ALL_TOOLS ||
                selectedSegment == DocsWorkspaceSegment.OFFICE
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderRow(title = "Offline Templates", trailing = "WordCraft Ready")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TemplateCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedTemplateCategory == cat,
                                    onClick = { selectedTemplateCategory = cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.testTag("template_cat_${cat.name.lowercase()}")
                                )
                            }
                        }

                        val templates = remember(selectedTemplateCategory) {
                            OfflineTemplatesCatalog.byCategory(selectedTemplateCategory)
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(templates, key = { it.id }) { tpl ->
                                OfflineTemplatePreviewCard(
                                    template = tpl,
                                    onClick = { onOpenTemplate(tpl) }
                                )
                            }
                        }
                    }
                }
            }

            // 9. Recent Local Documents
            if (recentDocs.isNotEmpty() && searchQuery.isBlank()) {
                item {
                    SectionHeaderRow(
                        title = "Recent Documents",
                        trailing = "View all",
                        onTrailingClick = { onOpenFileBrowser(DocCategory.ALL, null) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            recentDocs.forEach { doc ->
                                CompactDocumentRow(doc = doc, onClick = { onOpenDocumentRecord(doc) })
                            }
                        }
                    }
                }
            }
        }

        // Busy overlay while converting/merging
        if (busyMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = busyMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPastelCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    lightBg: Color,
    darkBg: Color,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(108.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) darkBg else lightBg,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.35f else 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class QuickAppTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
private fun QuickAppRow(tiles: List<QuickAppTile>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tiles.forEach { tile ->
            Surface(
                onClick = tile.onClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_app_${tile.title.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tile.color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tile.icon, contentDescription = tile.title, tint = tile.color, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class FileCategoryTileSpec(
    val category: DocCategory,
    val icon: ImageVector,
    val accent: Color,
    val lightBg: Color,
    val darkBg: Color
)

@Composable
private fun LocalFileTypeCard(
    spec: FileCategoryTileSpec,
    count: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) spec.darkBg else spec.lightBg,
        border = BorderStroke(1.dp, spec.accent.copy(alpha = if (isDark) 0.28f else 0.14f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(spec.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(spec.icon, contentDescription = spec.category.label, tint = spec.accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.category.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count ${if (spec.category == DocCategory.DIRECTORIES) "folders" else "files"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class ToolActionItem(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
private fun ToolActionRow(items: List<ToolActionItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Surface(
                onClick = item.onClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_action_${item.label.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = item.color, modifier = Modifier.size(22.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineTemplatePreviewCard(
    template: OfflineDocTemplate,
    onClick: () -> Unit
) {
    val accent = Color(template.accentColorHex)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(184.dp)
            .testTag("template_card_${template.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Mini document paper preview
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFFDF9),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    template.previewLines.forEachIndexed { i, line ->
                        Text(
                            text = line,
                            fontSize = if (i == 0) 9.sp else 8.sp,
                            fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (i == 0) Color(0xFF0F172A) else Color(0xFF475569),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Column {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    trailing: String,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (onTrailingClick != null) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (onTrailingClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (onTrailingClick != null) Modifier.clickable { onTrailingClick() } else Modifier
        )
    }
}

@Composable
private fun CompactDocumentRow(
    doc: DocumentRecordEntity,
    onClick: () -> Unit
) {
    val badgeColor = docBadgeColor(doc.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = docBadgeLabel(doc.category, doc.extension),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = badgeColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = doc.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${doc.parentFolder} • ${formatDocFileSize(doc.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (doc.isFavorite) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = "Favorite",
                tint = Color(0xFFEAB308),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

internal fun docBadgeColor(category: String): Color = when (category) {
    DocCategory.PDF.key -> Color(0xFFDC2626)
    DocCategory.WORD.key -> Color(0xFF2563EB)
    DocCategory.EXCEL.key -> Color(0xFF16A34A)
    DocCategory.PPT.key -> Color(0xFFEA580C)
    DocCategory.TXT.key -> Color(0xFF64748B)
    else -> Color(0xFF7C3AED)
}

internal fun docBadgeLabel(category: String, ext: String): String = when (category) {
    DocCategory.PDF.key -> "PDF"
    DocCategory.WORD.key -> "W"
    DocCategory.EXCEL.key -> "X"
    DocCategory.PPT.key -> "P"
    DocCategory.TXT.key -> "T"
    else -> ext.uppercase().take(3).ifBlank { "DOC" }
}

internal fun formatDocFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Local"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}
