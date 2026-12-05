/*
 * OneCraft — ScanCraft Offline Document & ID Card Scanner Studio
 * Copyright (C) 2025-2026 Tanmay Datta
 * Powered by ML Kit Document Scanner + Bundled Latin & Devanagari OCR + Scan Filters + A4/ID 2-Up PDF.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

@Composable
fun ScanCraftScreen(
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onOpenToolWithUri: (CraftStudioTool, Uri) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val scannedUris = remember { mutableStateListOf<Uri>() }
    var selectedPageIdx by remember { mutableIntStateOf(0) }
    var filterMode by remember { mutableStateOf(ScanFilterMode.DOCUMENT_CRISP) }
    var idCardTwoUp by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var ocrResultText by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(24)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scannedUris.addAll(uris)
            selectedPageIdx = (scannedUris.size - uris.size).coerceAtLeast(0)
        }
    }

    val gmsScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(res.data)
            val pages = scanResult?.pages?.map { it.imageUri }.orEmpty()
            if (pages.isNotEmpty()) {
                scannedUris.addAll(pages)
                selectedPageIdx = (scannedUris.size - pages.size).coerceAtLeast(0)
            }
        }
    }

    fun launchDocumentScanner() {
        val activity = context.findActivity()
        if (activity == null) {
            galleryPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            return
        }
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(24)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG, GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                gmsScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(context, "Camera scanner unavailable — using Photo Picker", Toast.LENGTH_SHORT).show()
                galleryPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
    }

    // Re-render active page with chosen ScanFilterMode
    LaunchedEffect(scannedUris.size, selectedPageIdx, filterMode) {
        val uri = scannedUris.getOrNull(selectedPageIdx)
        if (uri == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        previewBitmap = withContext(Dispatchers.IO) {
            val decoded = PdfToolsEngine.decodeSampledBitmap(context, uri, 1280) ?: return@withContext null
            if (filterMode == ScanFilterMode.ORIGINAL) decoded
            else PdfToolsEngine.applyScanFilter(decoded, filterMode).also { decoded.recycle() }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("scan_craft_screen"),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("scan_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ScanCraft Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Camera Scanner • ID 2-Up • Bundled Offline OCR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            // Capture Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { launchDocumentScanner() },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("scan_camera_btn")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Document")
                }
                OutlinedButton(
                    onClick = {
                        galleryPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("scan_gallery_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Photos")
                }
            }

            if (scannedUris.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("Ready to Scan Offline", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Capture multi-page receipts, notes, books, or front/back ID cards. Apply crisp enhancement filters and extract English or Devanagari text offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Active Preview Canvas
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.78f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Scanned page ${selectedPageIdx + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator()
                        }
                    }
                }

                // Multi-page strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(scannedUris) { idx, _ ->
                        val active = idx == selectedPageIdx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.clickable { selectedPageIdx = idx }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Page ${idx + 1}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove page",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            scannedUris.removeAt(idx)
                                            selectedPageIdx = selectedPageIdx.coerceIn(0, (scannedUris.size - 1).coerceAtLeast(0))
                                        }
                                )
                            }
                        }
                    }
                }

                // Scan Filter Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(ScanFilterMode.entries) { _, mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                // ID Card 2-Up Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ID Card Front + Back 2-Up", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text("Combines first 2 captures onto 1 clean A4 page", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = idCardTwoUp, onCheckedChange = { idCardTwoUp = it })
                    }
                }

                // Save PDF + Bundled OCR Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val name = "Scan_${System.currentTimeMillis() % 100000}.pdf"
                                PdfToolsEngine.imagesToPdf(context, scannedUris.toList(), name, idCardTwoUp)
                                    .onSuccess { outUri ->
                                        onDocumentSaved(outUri, name)
                                        Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                                        onOpenToolWithUri(CraftStudioTool.PDF_CRAFT, outUri)
                                    }
                                    .onFailure { Toast.makeText(context, "PDF failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                                isBusy = false
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("scan_save_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF")
                    }

                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val text = withContext(Dispatchers.IO) {
                                    val sb = StringBuilder()
                                    scannedUris.forEachIndexed { idx, uri ->
                                        val bmp = PdfToolsEngine.decodeSampledBitmap(context, uri, 1400) ?: return@forEachIndexed
                                        val filtered = if (filterMode == ScanFilterMode.ORIGINAL) bmp else PdfToolsEngine.applyScanFilter(bmp, filterMode).also { bmp.recycle() }
                                        val recognized = PdfToolsEngine.recognizeBitmapText(filtered)
                                        filtered.recycle()
                                        if (recognized.isNotBlank()) {
                                            if (sb.isNotEmpty()) sb.append("\n\n")
                                            sb.append(recognized)
                                        }
                                    }
                                    sb.toString()
                                }
                                ocrResultText = text.ifBlank { "No recognizable text detected in scan." }
                                isBusy = false
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("scan_run_ocr_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Extract OCR")
                    }
                }

                if (isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Processing offline scan…", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (ocrResultText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Extracted Text (Latin + Devanagari Offline OCR)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(ocrResultText, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val fileName = "OCR_Scan_${System.currentTimeMillis() % 10000}.docx"
                                        val rich = OfficeDocumentEngine.parsePlainOrLegacyToRichDoc("Scanned Document", ocrResultText)
                                        val bytes = OfficeDocumentEngine.writeRichDocxBytes(rich)
                                        OneCraftStorageExporter.saveBytesToDocuments(
                                            context, fileName, DocumentRepository.mimeForExtension("docx"), bytes
                                        ).onSuccess { uri ->
                                            onDocumentSaved(uri, fileName)
                                            onOpenToolWithUri(CraftStudioTool.WORD_CRAFT, uri)
                                        }
                                    }
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export & Open in WordCraft (.docx)")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
