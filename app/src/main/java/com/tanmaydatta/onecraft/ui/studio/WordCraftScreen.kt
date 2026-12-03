/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * WordCraft Distraction-Free Markdown & Rich Document Writer (.md / .txt / .lrc / .pdf export).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun WordCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("Untitled Note") }
    var body by remember {
        mutableStateOf(
            "# OneCraft Document\n\nWrite Markdown, lyrics (`.lrc`), or clean notes completely offline.\n\n- **Bold** & *Italic* formatting\n- Instant `.md` and `.pdf` export\n"
        )
    }
    var previewMode by remember { mutableStateOf(false) }

    LaunchedEffect(initialUri) {
        val u = initialUri ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(u)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
        }
        if (loaded != null) {
            body = loaded
            title = u.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: title
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (loaded != null) {
                body = loaded
                title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: title
                onShowMessage("Loaded $title")
            }
        }
    }

    val wordCount = remember(body) {
        body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = body.length

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("word_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "WordCraft Writer",
                subtitle = "$wordCount words • $charCount chars • Offline Markdown / PDF",
                onBack = onBack,
                backTestTag = "word_craft_back_btn"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { openDocLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Markdown Formatting Toolbar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        selected = previewMode,
                        onClick = { previewMode = !previewMode },
                        label = { Text(if (previewMode) "Edit" else "Preview") }
                    )
                }
                val snippets = listOf(
                    "H1" to "\n# ",
                    "H2" to "\n## ",
                    "Bold" to "**text**",
                    "Italic" to "*text*",
                    "Quote" to "\n> ",
                    "Bullet" to "\n- ",
                    "Code" to "`code`",
                    "Rule" to "\n---\n"
                )
                snippets.forEach { (label, token) ->
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                previewMode = false
                                body += token
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (!previewMode) {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = { Text("Start writing in Markdown, plain text, or .lrc lyrics…") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("wordcraft_editor_field")
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        body.lines().forEach { line ->
                            when {
                                line.startsWith("# ") -> Text(
                                    line.removePrefix("# "),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                line.startsWith("## ") -> Text(
                                    line.removePrefix("## "),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                line.startsWith("> ") -> Text(
                                    "❝ ${line.removePrefix("> ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                line.startsWith("- ") -> Text(
                                    "• ${line.removePrefix("- ")}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                else -> Text(line, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(title)
                            val res = withContext(Dispatchers.IO) {
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context,
                                    "$safe.md",
                                    "text/markdown",
                                    body.toByteArray(Charsets.UTF_8)
                                )
                            }
                            onShowMessage(if (res.isSuccess) "Exported $safe.md to Documents/OneCraft/" else "Save failed")
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .md")
                }

                Button(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(title)
                            val res = withContext(Dispatchers.IO) {
                                runCatching {
                                    val doc = PdfDocument()
                                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                                    val page = doc.startPage(pageInfo)
                                    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        textSize = 20f
                                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                    }
                                    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f }
                                    var y = 60f
                                    page.canvas.drawText(title, 44f, y, titlePaint)
                                    y += 30f
                                    body.lines().forEach { line ->
                                        if (y < 790f) {
                                            page.canvas.drawText(line.take(86), 44f, y, bodyPaint)
                                            y += 18f
                                        }
                                    }
                                    doc.finishPage(page)
                                    val bos = ByteArrayOutputStream()
                                    doc.writeTo(bos)
                                    doc.close()
                                    OneCraftStorageExporter.saveBytesToDocuments(
                                        context,
                                        "$safe.pdf",
                                        "application/pdf",
                                        bos.toByteArray()
                                    ).getOrThrow()
                                }
                            }
                            onShowMessage(if (res.isSuccess) "Exported $safe.pdf to Documents/OneCraft/" else "PDF export failed")
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .pdf")
                }
            }
        }
    }
}
