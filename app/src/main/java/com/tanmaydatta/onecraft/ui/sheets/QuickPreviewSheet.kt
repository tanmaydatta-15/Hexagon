/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Floating Liquid Glass Quick Preview sheet for ACTION_VIEW intents (audio, video, images, PDFs, Markdown, CSV).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.ui.components.formatBytes
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.OneCraftGreenDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class QuickPreviewKind(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video"),
    IMAGE("Image"),
    PDF("PDF Document"),
    TEXT_MARKDOWN("Word / Markdown / Text"),
    SPREADSHEET("Spreadsheet / CSV"),
    PRESENTATION("Presentation / PPTX")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPreviewSheet(
    uri: Uri,
    mimeType: String?,
    onOpenInCraftStudio: (CraftStudioTool, Uri) -> Unit,
    onPlayExternalMedia: (Uri, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var displayName by remember(uri) { mutableStateOf(uri.lastPathSegment ?: "External File") }
    var fileSizeBytes by remember(uri) { mutableStateOf(0L) }
    var textSnippet by remember(uri) { mutableStateOf<String?>(null) }
    var pdfPreviewBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    val resolvedMime = remember(uri, mimeType) {
        mimeType?.lowercase()
            ?: context.contentResolver.getType(uri)?.lowercase()
            ?: ""
    }

    val previewKind = remember(uri, displayName, resolvedMime) {
        val name = displayName.lowercase()
        when {
            resolvedMime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".flac") ||
                name.endsWith(".opus") || name.endsWith(".m4a") || name.endsWith(".wav") -> QuickPreviewKind.AUDIO
            resolvedMime.startsWith("video/") || name.endsWith(".mp4") || name.endsWith(".mkv") ||
                name.endsWith(".webm") || name.endsWith(".mov") -> QuickPreviewKind.VIDEO
            resolvedMime.startsWith("image/") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                name.endsWith(".png") || name.endsWith(".webp") -> QuickPreviewKind.IMAGE
            resolvedMime == "application/pdf" || name.endsWith(".pdf") -> QuickPreviewKind.PDF
            name.endsWith(".pptx") || name.endsWith(".ppt") ||
                resolvedMime.contains("presentation") || resolvedMime.contains("powerpoint") -> QuickPreviewKind.PRESENTATION
            name.endsWith(".csv") || name.endsWith(".tsv") || name.endsWith(".xlsx") || name.endsWith(".xls") ||
                resolvedMime.contains("csv") || resolvedMime.contains("spreadsheet") || resolvedMime.contains("excel") -> QuickPreviewKind.SPREADSHEET
            else -> QuickPreviewKind.TEXT_MARKDOWN
        }
    }

    LaunchedEffect(uri, previewKind) {
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                        if (sizeIdx >= 0) fileSizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
            when (previewKind) {
                QuickPreviewKind.TEXT_MARKDOWN, QuickPreviewKind.SPREADSHEET -> {
                    textSnippet = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                            reader.readText().take(2400)
                        }
                    }.getOrNull()
                }
                QuickPreviewKind.PDF -> {
                    pdfPreviewBitmap = runCatching {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                if (renderer.pageCount > 0) {
                                    renderer.openPage(0).use { page ->
                                        val bmp = Bitmap.createBitmap(
                                            (page.width * 1.5f).toInt().coerceIn(320, 1200),
                                            (page.height * 1.5f).toInt().coerceIn(400, 1600),
                                            Bitmap.Config.ARGB_8888
                                        )
                                        bmp.eraseColor(android.graphics.Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        bmp
                                    }
                                } else null
                            }
                        }
                    }.getOrNull()
                }
                else -> Unit
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("quick_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFA1101D).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (previewKind) {
                            QuickPreviewKind.AUDIO -> Icons.Rounded.AudioFile
                            QuickPreviewKind.VIDEO -> Icons.Rounded.Videocam
                            QuickPreviewKind.IMAGE -> Icons.Rounded.Image
                            QuickPreviewKind.PDF -> Icons.Rounded.PictureAsPdf
                            QuickPreviewKind.TEXT_MARKDOWN -> Icons.Rounded.Description
                            QuickPreviewKind.SPREADSHEET -> Icons.Rounded.GridOn
                            QuickPreviewKind.PRESENTATION -> Icons.Rounded.Slideshow
                        },
                        contentDescription = null,
                        tint = Color(0xFFA1101D),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("Quick Preview • ${previewKind.label}")
                            if (fileSizeBytes > 0L) append(" • ${formatBytes(fileSizeBytes)}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close quick preview")
                }
            }

            // Content Preview Viewport
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
            ) {
                when (previewKind) {
                    QuickPreviewKind.IMAGE -> {
                        AsyncImage(
                            model = uri,
                            contentDescription = displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    QuickPreviewKind.PDF -> {
                        val bmp = pdfPreviewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF first page preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Ready to inspect & sign in PdfCraft", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    QuickPreviewKind.TEXT_MARKDOWN, QuickPreviewKind.SPREADSHEET -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = textSnippet ?: "Opening document...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (previewKind == QuickPreviewKind.SPREADSHEET) FontFamily.Monospace else FontFamily.Default
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    QuickPreviewKind.PRESENTATION -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Slideshow,
                                contentDescription = null,
                                tint = Color(0xFFEA580C),
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "Ready to view, present, or export to PDF in DeckCraft",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    QuickPreviewKind.AUDIO, QuickPreviewKind.VIDEO -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (previewKind == QuickPreviewKind.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = OneCraftGreenDark,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = if (previewKind == QuickPreviewKind.VIDEO) {
                                    "Ready for Media3 ExoPlayer video playback"
                                } else {
                                    "Ready for instant Media3 ExoPlayer audio playback"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(0.8f)
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        when (previewKind) {
                            QuickPreviewKind.AUDIO -> onPlayExternalMedia(uri, displayName, false)
                            QuickPreviewKind.VIDEO -> onPlayExternalMedia(uri, displayName, true)
                            QuickPreviewKind.IMAGE -> onOpenInCraftStudio(CraftStudioTool.SCAN_CRAFT, uri)
                            QuickPreviewKind.PDF -> onOpenInCraftStudio(CraftStudioTool.PDF_CRAFT, uri)
                            QuickPreviewKind.TEXT_MARKDOWN -> onOpenInCraftStudio(CraftStudioTool.WORD_CRAFT, uri)
                            QuickPreviewKind.SPREADSHEET -> onOpenInCraftStudio(CraftStudioTool.GRID_CRAFT, uri)
                            QuickPreviewKind.PRESENTATION -> onOpenInCraftStudio(CraftStudioTool.DECK_CRAFT, uri)
                        }
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OneCraftGreenDark,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("quick_preview_primary_action")
                ) {
                    Icon(
                        imageVector = if (previewKind == QuickPreviewKind.AUDIO || previewKind == QuickPreviewKind.VIDEO) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.Rounded.OpenInNew
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (previewKind) {
                            QuickPreviewKind.AUDIO -> "Play Now"
                            QuickPreviewKind.VIDEO -> "Watch Video"
                            QuickPreviewKind.IMAGE -> "Scan / Image to PDF"
                            QuickPreviewKind.PDF -> "Open in PdfCraft"
                            QuickPreviewKind.TEXT_MARKDOWN -> "Edit in WordCraft"
                            QuickPreviewKind.SPREADSHEET -> "Open in GridCraft"
                            QuickPreviewKind.PRESENTATION -> "Open in DeckCraft"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
