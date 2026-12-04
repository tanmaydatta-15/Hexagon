/*
 * OneCraft — ScanCraft Document Scanner (ML Kit Scanner, ID Card 2-Up, Filters & OCR)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.ScanFilterMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ScanCaptureMode(val label: String, val defaultFilter: ScanFilterMode) {
    DOCUMENT("Document", ScanFilterMode.MAGIC_COLOR),
    ID_CARD("ID Card (2-Up A4)", ScanFilterMode.MAGIC_COLOR),
    BOOK("Book / Notes", ScanFilterMode.SHADOW_REMOVE),
    EXAM_PAPER("Exam Paper", ScanFilterMode.BW_DOC)
}

@Composable
fun ScanCraftScreen(
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onOpenToolWithUri: (CraftStudioTool, Uri) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scanMode by remember { mutableStateOf(ScanCaptureMode.DOCUMENT) }
    var filterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_COLOR) }
    val pageImageUris = remember { mutableStateListOf<Uri>() }
    var ocrResultText by remember { mutableStateOf("") }
    var busyMessage by remember { mutableStateOf<String?>(null) }

    // ML Kit Document Scanner ActivityResult launcher
    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages.orEmpty()
            if (pages.isNotEmpty()) {
                pages.forEach { pageImageUris.add(it.imageUri) }
                Toast.makeText(context, "Scanned ${pages.size} page(s)", Toast.LENGTH_SHORT).show()
            }
            // If ML Kit also produced a PDF directly and mode isn't ID card, register it optionally
            val directPdf = scanResult?.pdf?.uri
            if (directPdf != null && scanMode == ScanCaptureMode.DOCUMENT && pages.isEmpty()) {
                scope.launch {
                    busyMessage = "Saving scanned PDF…"
                    val name = "Scan_${System.currentTimeMillis() % 100000}.pdf"
                    val saved = withContext(Dispatchers.IO) {
                        val bytes = context.contentResolver.openInputStream(directPdf)?.use { it.readBytes() }
                            ?: return@withContext null
                        OneCraftStorageExporter.saveBytesToDocuments(context, name, "application/pdf", bytes).getOrNull()
                    }
                    busyMessage = null
                    if (saved != null) {
                        onDocumentSaved(saved, name)
                        onOpenToolWithUri(CraftStudioTool.PDF_CRAFT, saved)
                    }
                }
            }
        }
    }

    // Zero-permission Photo Picker fallback
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pageImageUris.addAll(uris)
        }
    }

    fun launchMlKitCameraScanner() {
        val activity = context.findActivity()
        if (activity == null) {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            return
        }
        val limit = if (scanMode == ScanCaptureMode.ID_CARD) 2 else 15
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(limit)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(
                    context,
                    "ML Kit camera scanner unavailable on this device — opening Photo Picker",
                    Toast.LENGTH_SHORT
                ).show()
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
    }

    fun exportScannedPdf() {
        if (pageImageUris.isEmpty()) return
        scope.launch {
            busyMessage = "Enhancing & exporting PDF…"
            val prefix = if (scanMode == ScanCaptureMode.ID_CARD) "IDCard" else "Scan"
            val name = "${prefix}_${System.currentTimeMillis() % 100000}.pdf"
            PdfToolsEngine.imagesToPdf(
                context = context,
                imageUris = pageImageUris.toList(),
                outputName = name,
                filterMode = filterMode,
                idCardDualOnSingleA4 = scanMode == ScanCaptureMode.ID_CARD
            ).onSuccess { uri ->
                onDocumentSaved(uri, name)
                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                onOpenToolWithUri(CraftStudioTool.PDF_CRAFT, uri)
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
            busyMessage = null
        }
    }

    fun runOcrOnScannedImages() {
        if (pageImageUris.isEmpty()) return
        scope.launch {
            busyMessage = "Extracting text via on-device ML Kit OCR…"
            val sb = StringBuilder()
            withContext(Dispatchers.IO) {
                pageImageUris.forEachIndexed { idx, uri ->
                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) {
                        val filtered = PdfToolsEngine.applyScanFilter(bmp, filterMode)
                        val text = PdfToolsEngine.recognizeBitmapOcr(filtered).getOrDefault("")
                        if (filtered !== bmp) filtered.recycle()
                        bmp.recycle()
                        if (text.isNotBlank()) {
                            sb.append("--- Page ${idx + 1} ---\n").append(text).append("\n\n")
                        }
                    }
                }
            }
            ocrResultText = sb.toString().trim().ifBlank { "No text recognized in selected scan(s)." }
            busyMessage = null
        }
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("scan_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ScanCraft Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "ML Kit Document Scanner • ID Cards • Books • Offline OCR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mode Selection Chips
                Text("Scan Mode", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanCaptureMode.entries.forEach { m ->
                        item {
                            FilterChip(
                                selected = scanMode == m,
                                onClick = {
                                    scanMode = m
                                    filterMode = m.defaultFilter
                                },
                                label = { Text(m.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (m) {
                                            ScanCaptureMode.DOCUMENT -> Icons.Rounded.DocumentScanner
                                            ScanCaptureMode.ID_CARD -> Icons.Rounded.Badge
                                            ScanCaptureMode.BOOK -> Icons.Rounded.Book
                                            ScanCaptureMode.EXAM_PAPER -> Icons.Rounded.AutoAwesome
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                // Primary Capture Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { launchMlKitCameraScanner() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("scan_mlkit_camera_btn")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Camera Scan")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("scan_import_photos_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Photos")
                    }
                }

                // Filter Enhancement Selector
                Text("Image Filter", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanFilterMode.entries.forEach { f ->
                        item {
                            FilterChip(
                                selected = filterMode == f,
                                onClick = { filterMode = f },
                                label = { Text(f.label) }
                            )
                        }
                    }
                }

                // Scanned Pages Strip
                if (pageImageUris.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Scanned Pages (${pageImageUris.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (scanMode == ScanCaptureMode.ID_CARD) {
                            Text(
                                "Front + Back will merge onto 1 A4 PDF",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(pageImageUris) { idx, uri ->
                            Box(
                                modifier = Modifier
                                    .size(width = 124.dp, height = 166.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Scanned page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { pageImageUris.removeAt(idx) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = if (scanMode == ScanCaptureMode.ID_CARD) {
                                            if (idx == 0) "Front" else "Back"
                                        } else "Page ${idx + 1}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Export & OCR Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { exportScannedPdf() },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("scan_export_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                        OutlinedButton(
                            onClick = { runOcrOnScannedImages() },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("scan_run_ocr_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Extract OCR")
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                "Ready to Scan Offline",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Capture documents, front & back ID cards, books, or exam sheets with auto edge detection, shadow removal, and on-device ML Kit OCR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Extracted OCR Text Panel + Export to Word (.docx) / Excel (.xlsx)
                if (ocrResultText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Extracted OCR Text",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(ocrResultText, style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val name = "ScanOCR_${System.currentTimeMillis() % 10000}.docx"
                                            val res = withContext(Dispatchers.IO) {
                                                val bytes = OfficeDocumentEngine.writeDocxBytes("Scanned Document", ocrResultText)
                                                OneCraftStorageExporter.saveBytesToDocuments(
                                                    context, name, DocumentRepository.mimeForExtension("docx"), bytes
                                                )
                                            }
                                            res.onSuccess { uri ->
                                                onDocumentSaved(uri, name)
                                                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                                                onOpenToolWithUri(CraftStudioTool.WORD_CRAFT, uri)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("To Word")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val name = "ScanTable_${System.currentTimeMillis() % 10000}.xlsx"
                                            val res = withContext(Dispatchers.IO) {
                                                val rows = ocrResultText.split('\n').filter { it.isNotBlank() }.map { line ->
                                                    line.split(Regex("""\s{2,}|\t|,""")).map { it.trim() }
                                                }
                                                val bytes = OfficeDocumentEngine.writeXlsxBytes(rows)
                                                OneCraftStorageExporter.saveBytesToDocuments(
                                                    context, name, DocumentRepository.mimeForExtension("xlsx"), bytes
                                                )
                                            }
                                            res.onSuccess { uri ->
                                                onDocumentSaved(uri, name)
                                                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                                                onOpenToolWithUri(CraftStudioTool.GRID_CRAFT, uri)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("To Excel")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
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
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
