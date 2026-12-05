/*
 * OneCraft — Offline Document Craft Hub (Docs Tab)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Segmented Workspace (All Tools, PDF, Office, OneNote, Scanner), Hero Cards,
 * 2-Column File Type Dashboard, Offline Templates Gallery & Deduplicated Recent Files.
 * 100% offline/local-first — zero sign-in, zero cloud, zero VIP badges, zero ads.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.docs.OfflineTemplatesCatalog
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.TemplateCategory
import com.tanmaydatta.onecraft.ui.components.OneCraftBrandEmblem
import com.tanmaydatta.onecraft.ui.components.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DocsHubSegment(val label: String) {
    ALL_TOOLS("All Tools"),
    PDF("PDF"),
    OFFICE("Office"),
    ONENOTE("OneNote"),
    SCANNER("Scanner")
}

private data class FileDashboardTile(
    val category: DocCategory,
    val title: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color
)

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
    val haptics = LocalOneCraftHaptics.current

    var selectedSegment by remember { mutableStateOf(DocsHubSegment.ALL_TOOLS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTemplateCategory by remember { mutableStateOf<TemplateCategory?>(null) }

    val dedupedDocs = remember(activeDocuments) {
        DocumentRepository.deduplicateDocuments(activeDocuments)
    }
    val dedupedTrashed = remember(trashedDocuments) {
        DocumentRepository.deduplicateDocuments(trashedDocuments)
    }

    val openAnyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
        onDocumentSaved(uri, name)
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        val targetTool = when (ext) {
            "pdf" -> CraftStudioTool.PDF_CRAFT
            "xlsx", "xls", "csv", "tsv" -> CraftStudioTool.GRID_CRAFT
            "pptx", "ppt" -> CraftStudioTool.DECK_CRAFT
            else -> CraftStudioTool.WORD_CRAFT
        }
        onOpenTool(targetTool, uri)
    }

    val imagesToPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val outName = "Images_${System.currentTimeMillis() % 10000}.pdf"
            PdfToolsEngine.imagesToPdf(context, uris, outName, idCardTwoUp = false)
                .onSuccess { pdfUri ->
                    onDocumentSaved(pdfUri, outName)
                    Toast.makeText(context, "Created $outName", Toast.LENGTH_SHORT).show()
                    onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri)
                }
                .onFailure {
                    Toast.makeText(context, "Images to PDF failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val pdfToWordLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val base = (uri.lastPathSegment?.substringAfterLast('/') ?: "Converted")
                .substringBeforeLast('.')
            PdfToolsEngine.convertPdfToOffice(context, uri, base, "docx")
                .onSuccess { outUri ->
                    val name = "$base.docx"
                    onDocumentSaved(outUri, name)
                    Toast.makeText(context, "Converted to $name", Toast.LENGTH_SHORT).show()
                    onOpenTool(CraftStudioTool.WORD_CRAFT, outUri)
                }
                .onFailure {
                    Toast.makeText(context, "Conversion failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val filteredRecent = remember(dedupedDocs, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) dedupedDocs.take(10)
        else dedupedDocs.filter {
            it.displayName.lowercase(Locale.US).contains(q) ||
                it.parentFolder.lowercase(Locale.US).contains(q)
        }
    }

    val filteredTemplates = remember(selectedTemplateCategory, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        OfflineTemplatesCatalog.allTemplates.filter { tpl ->
            (selectedTemplateCategory == null || tpl.category == selectedTemplateCategory) &&
                (q.isEmpty() || tpl.title.lowercase(Locale.US).contains(q) || tpl.category.label.lowercase(Locale.US).contains(q))
        }
    }

    val dashboardTiles = remember(dedupedDocs, dedupedTrashed) {
        val folderCount = dedupedDocs.map { it.parentFolder }.distinct().size
        listOf(
            FileDashboardTile(DocCategory.ALL, "All Files", dedupedDocs.size, Icons.Rounded.InsertDriveFile, Color(0xFF0EA5E9)),
            FileDashboardTile(DocCategory.PDF, "PDF", dedupedDocs.count { it.category == DocCategory.PDF.key }, Icons.Rounded.PictureAsPdf, Color(0xFFE11D48)),
            FileDashboardTile(DocCategory.WORD, "Word", dedupedDocs.count { it.category == DocCategory.WORD.key }, Icons.Rounded.Description, Color(0xFF2563EB)),
            FileDashboardTile(DocCategory.EXCEL, "Excel", dedupedDocs.count { it.category == DocCategory.EXCEL.key }, Icons.Rounded.GridOn, Color(0xFF10B981)),
            FileDashboardTile(DocCategory.PPT, "PPT", dedupedDocs.count { it.category == DocCategory.PPT.key }, Icons.Rounded.Slideshow, Color(0xFFEA580C)),
            FileDashboardTile(DocCategory.TXT, "TXT / Notes", dedupedDocs.count { it.category == DocCategory.TXT.key }, Icons.Rounded.TextSnippet, Color(0xFF6366F1)),
            FileDashboardTile(DocCategory.DIRECTORIES, "Directories", folderCount, Icons.Rounded.Folder, Color(0xFFF59E0B)),
            FileDashboardTile(DocCategory.FAVORITES, "Favorites", dedupedDocs.count { it.isFavorite }, Icons.Rounded.Favorite, Color(0xFFEC4899)),
            FileDashboardTile(DocCategory.RECYCLE_BIN, "Recycle Bin", dedupedTrashed.size, Icons.Rounded.DeleteOutline, Color(0xFF64748B))
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("docs_hub_screen"),
        contentPadding = PaddingValues(bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "docs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OneCraftBrandEmblem(size = 32.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.docs_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Offline PDF, Office, OneNote & ML Kit OCR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = "Open local file",
                    onClick = {
                        openAnyFileLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                "text/*"
                            )
                        )
                    },
                    modifier = Modifier.testTag("docs_open_file_btn")
                )
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Rescan documents",
                    onClick = onRefreshScan,
                    modifier = Modifier.testTag("docs_rescan_btn")
                )
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("docs_settings_btn")
                )
            }
        }

        // Search Bar
        item(key = "docs_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search documents, folders or templates…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("docs_search_input")
            )
        }

        // Segmented Tabs (All Tools, PDF, Office, OneNote, Scanner)
        item(key = "docs_segments") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DocsHubSegment.entries) { seg ->
                    FilterChip(
                        selected = selectedSegment == seg,
                        onClick = {
                            haptics.play(GlassFeel.Tick)
                            selectedSegment = seg
                        },
                        label = { Text(seg.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("docs_seg_${seg.name.lowercase()}")
                    )
                }
            }
        }

        // Pastel Hero Action Cards (Quick Scan, Images to PDF, PDF to Word)
        item(key = "docs_hero_cards") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    PastelHeroCard(
                        title = "Quick Scan",
                        subtitle = "ML Kit scan, ID card & OCR",
                        bgColor = Color(0xFFEDE9FE),
                        accent = Color(0xFF6D28D9),
                        icon = Icons.Rounded.DocumentScanner,
                        testTag = "docs_hero_quick_scan",
                        onClick = { onOpenTool(CraftStudioTool.SCAN_CRAFT, null) }
                    )
                }
                item {
                    PastelHeroCard(
                        title = "Images to PDF",
                        subtitle = "Combine photos offline",
                        bgColor = Color(0xFFFFE4E6),
                        accent = Color(0xFFBE123C),
                        icon = Icons.Rounded.Image,
                        testTag = "docs_hero_images_to_pdf",
                        onClick = {
                            imagesToPdfLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                item {
                    PastelHeroCard(
                        title = "PDF to Word",
                        subtitle = "Extract text to .docx",
                        bgColor = Color(0xFFDBEAFE),
                        accent = Color(0xFF1D4ED8),
                        icon = Icons.Rounded.AutoAwesome,
                        testTag = "docs_hero_pdf_to_word",
                        onClick = { pdfToWordLauncher.launch(arrayOf("application/pdf")) }
                    )
                }
            }
        }

        // Context-Sensitive Workspace Launchers
        item(key = "docs_segment_launchers") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (selectedSegment) {
                        DocsHubSegment.ALL_TOOLS -> "Document & Office Suite"
                        DocsHubSegment.PDF -> "PdfCraft Studio"
                        DocsHubSegment.OFFICE -> "Office Productivity"
                        DocsHubSegment.ONENOTE -> "NoteCraft Notebooks"
                        DocsHubSegment.SCANNER -> "ScanCraft & ML Kit OCR"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                when (selectedSegment) {
                    DocsHubSegment.ALL_TOOLS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolTile("PdfCraft", "Read, OCR, Sign", Icons.Rounded.PictureAsPdf, Color(0xFFE11D48), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.PDF_CRAFT, null)
                            }
                            QuickToolTile("WordCraft", "WYSIWYG .docx", Icons.Rounded.Description, Color(0xFF2563EB), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.WORD_CRAFT, null)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolTile("GridCraft", "Sheets & Charts", Icons.Rounded.GridOn, Color(0xFF10B981), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.GRID_CRAFT, null)
                            }
                            QuickToolTile("DeckCraft", "PPTX Slides", Icons.Rounded.Slideshow, Color(0xFFEA580C), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.DECK_CRAFT, null)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolTile("NoteCraft", "$notePageCount pages • Ink & Audio", Icons.Rounded.EditNote, Color(0xFF9333EA), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.NOTE_CRAFT, null)
                            }
                            QuickToolTile("ScanCraft", "ID Card & OCR", Icons.Rounded.DocumentScanner, Color(0xFF7C3AED), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.SCAN_CRAFT, null)
                            }
                        }
                    }
                    DocsHubSegment.PDF -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolTile("Open PdfCraft Studio", "OCR, Annotate, Fill & Sign, Watermark, Encrypt", Icons.Rounded.PictureAsPdf, Color(0xFFE11D48), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.PDF_CRAFT, null)
                            }
                            QuickToolTile("Browse PDFs", "${dedupedDocs.count { it.category == DocCategory.PDF.key }} local files", Icons.Rounded.Folder, Color(0xFFDC2626), Modifier.weight(1f)) {
                                onOpenFileBrowser(DocCategory.PDF, null)
                            }
                        }
                    }
                    DocsHubSegment.OFFICE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolTile("New Word Doc", "WYSIWYG Rich Editor", Icons.Rounded.Description, Color(0xFF2563EB), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.WORD_CRAFT, null)
                            }
                            QuickToolTile("New Spreadsheet", "Formulas & Charts", Icons.Rounded.GridOn, Color(0xFF10B981), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.GRID_CRAFT, null)
                            }
                            QuickToolTile("New Deck", "PPTX & Presenter", Icons.Rounded.Slideshow, Color(0xFFEA580C), Modifier.weight(1f)) {
                                onOpenTool(CraftStudioTool.DECK_CRAFT, null)
                            }
                        }
                    }
                    DocsHubSegment.ONENOTE -> {
                        QuickToolTile(
                            title = "Open NoteCraft OneNote Workspace",
                            subtitle = "$notePageCount saved pages • Color Sections • Ink Canvas • Voice Memos • Math Solver",
                            icon = Icons.Rounded.EditNote,
                            accent = Color(0xFF9333EA),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            onOpenTool(CraftStudioTool.NOTE_CRAFT, null)
                        }
                    }
                    DocsHubSegment.SCANNER -> {
                        QuickToolTile(
                            title = "Launch ScanCraft Document & ID Scanner",
                            subtitle = "Bundled English & Devanagari ML Kit OCR • Book De-Shadow • Export PDF/DOCX/XLSX/TXT",
                            icon = Icons.Rounded.DocumentScanner,
                            accent = Color(0xFF7C3AED),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            onOpenTool(CraftStudioTool.SCAN_CRAFT, null)
                        }
                    }
                }
            }
        }

        // 2-Column File Type Dashboard
        item(key = "docs_file_dashboard") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Local Document Vault",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                dashboardTiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenFileBrowser(tile.category, null) }
                                    .testTag("docs_tile_${tile.category.key.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tile.accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(tile.icon, contentDescription = tile.title, tint = tile.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tile.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${tile.count}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Offline Templates Gallery
        item(key = "docs_templates") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Offline WYSIWYG Templates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedTemplateCategory == null,
                            onClick = { selectedTemplateCategory = null },
                            label = { Text("All") }
                        )
                    }
                    items(TemplateCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedTemplateCategory == cat,
                            onClick = { selectedTemplateCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTemplates, key = { it.id }) { tpl ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier
                                .width(196.dp)
                                .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptics.play(GlassFeel.Tap)
                                    onOpenTemplate(tpl)
                                }
                                .testTag("docs_template_${tpl.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(tpl.accentColorHex).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = tpl.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(tpl.accentColorHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tpl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Deduplicated Recent Documents
        item(key = "docs_recent_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent Documents (${filteredRecent.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenFileBrowser(DocCategory.ALL, null) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (filteredRecent.isEmpty()) {
            item(key = "docs_recent_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "No local documents indexed yet. Create a document, scan a page, or tap the folder icon above to open any PDF/Office file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredRecent, key = { it.uriString }) { doc ->
                DocumentListRow(
                    doc = doc,
                    onClick = { onOpenDocumentRecord(doc) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun PastelHeroCard(
    title: String,
    subtitle: String,
    bgColor: Color,
    accent: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = Modifier
            .width(172.dp)
            .height(112.dp)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .glassPressScale(pressedScale = 0.97f, feelOnPress = null)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun DocumentListRow(
    doc: DocumentRecordEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = when (doc.category) {
        DocCategory.PDF.key -> Icons.Rounded.PictureAsPdf to Color(0xFFE11D48)
        DocCategory.WORD.key -> Icons.Rounded.Description to Color(0xFF2563EB)
        DocCategory.EXCEL.key -> Icons.Rounded.GridOn to Color(0xFF10B981)
        DocCategory.PPT.key -> Icons.Rounded.Slideshow to Color(0xFFEA580C)
        else -> Icons.Rounded.TextSnippet to Color(0xFF6366F1)
    }
    val dateText = remember(doc.modifiedAtMs) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(doc.modifiedAtMs))
    }
    val sizeKb = (doc.sizeBytes / 1024L).coerceAtLeast(1L)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = doc.category, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${doc.extension.uppercase(Locale.US)} • ${sizeKb} KB • ${doc.parentFolder} • $dateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (doc.isFavorite) {
                Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = Color(0xFFEC4899), modifier = Modifier.size(16.dp))
            }
        }
    }
}
