/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * WordCraft Distraction-Free Markdown, Synced .lrc Lyrics & Rich Document Writer
 * with Bold/Italic/H1-H3/Lists/Blockquote/LRC timestamps, Undo/Redo, Find & Replace,
 * Live Styled Preview, and SAF .md/.pdf export.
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
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

enum class WordCraftFormatAction(val label: String) {
    BOLD("Bold"),
    ITALIC("Italic"),
    UNDERLINE("Underline"),
    STRIKE("Strike"),
    H1("H1"),
    H2("H2"),
    H3("H3"),
    BULLET("Bullet"),
    NUMBERED("1. List"),
    CHECKLIST("Checklist"),
    TABLE("Table"),
    QUOTE("Quote"),
    CODE("Code"),
    LRC_TIMESTAMP("[00:00] LRC")
}

object WordCraftMarkdownHelper {

    /**
     * Pure deterministic formatter supporting inline wrapping (e.g. *text* for Italic, **text** for Bold)
     * and line-prefix actions without ever corrupting Italic into "## *text*".
     */
    fun applyAction(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        action: WordCraftFormatAction,
        lrcTimestampMs: Long = 0L
    ): Pair<String, Int> {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val selected = text.substring(start, end)

        fun wrapInline(prefix: String, suffix: String, placeholder: String): Pair<String, Int> {
            val inner = selected.ifEmpty { placeholder }
            val inserted = "$prefix$inner$suffix"
            val updated = text.substring(0, start) + inserted + text.substring(end)
            val newCursor = start + inserted.length
            return updated to newCursor
        }

        fun insertLinePrefix(linePrefix: String): Pair<String, Int> {
            val needsNewline = start > 0 && text[start - 1] != '\n'
            val insertion = (if (needsNewline) "\n" else "") + linePrefix + selected
            val updated = text.substring(0, start) + insertion + text.substring(end)
            return updated to (start + insertion.length)
        }

        return when (action) {
            WordCraftFormatAction.BOLD -> wrapInline("**", "**", "bold text")
            WordCraftFormatAction.ITALIC -> wrapInline("*", "*", "italic text")
            WordCraftFormatAction.UNDERLINE -> wrapInline("__", "__", "underlined")
            WordCraftFormatAction.STRIKE -> wrapInline("~~", "~~", "strikethrough")
            WordCraftFormatAction.CODE -> wrapInline("`", "`", "code")
            WordCraftFormatAction.H1 -> insertLinePrefix("# ")
            WordCraftFormatAction.H2 -> insertLinePrefix("## ")
            WordCraftFormatAction.H3 -> insertLinePrefix("### ")
            WordCraftFormatAction.BULLET -> insertLinePrefix("- ")
            WordCraftFormatAction.NUMBERED -> insertLinePrefix("1. ")
            WordCraftFormatAction.CHECKLIST -> insertLinePrefix("- [ ] ")
            WordCraftFormatAction.TABLE -> insertLinePrefix("| Column 1 | Column 2 |\n| --- | --- |\n| Value A | Value B |\n")
            WordCraftFormatAction.QUOTE -> insertLinePrefix("> ")
            WordCraftFormatAction.LRC_TIMESTAMP -> insertLinePrefix("${formatLrcTimestamp(lrcTimestampMs)} ")
        }
    }

    fun formatLrcTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val minutes = (clamped / 60_000L)
        val seconds = (clamped % 60_000L) / 1000L
        val centis = (clamped % 1000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
    }

    fun renderInlineMarkdown(line: String): AnnotatedString = buildAnnotatedString {
        var i = 0
        while (i < line.length) {
            when {
                line.startsWith("**", i) -> {
                    val close = line.indexOf("**", i + 2)
                    if (close > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(line.substring(i + 2, close))
                        }
                        i = close + 2
                    } else {
                        append(line[i])
                        i++
                    }
                }
                line[i] == '*' -> {
                    val close = line.indexOf('*', i + 1)
                    if (close > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(line.substring(i + 1, close))
                        }
                        i = close + 1
                    } else {
                        append(line[i])
                        i++
                    }
                }
                line[i] == '`' -> {
                    val close = line.indexOf('`', i + 1)
                    if (close > i + 1) {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)) {
                            append(line.substring(i + 1, close))
                        }
                        i = close + 1
                    } else {
                        append(line[i])
                        i++
                    }
                }
                else -> {
                    append(line[i])
                    i++
                }
            }
        }
    }
}

@Composable
fun WordCraftScreen(
    initialUri: Uri? = null,
    initialTemplate: OfflineDocTemplate? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.starterDocumentTitle ?: "Untitled Document")
    }
    var editorValue by remember(initialTemplate) {
        mutableStateOf(
            TextFieldValue(
                text = initialTemplate?.starterMarkdown
                    ?: "# OneCraft Document\n\nWrite `.docx` documents, Markdown, synced `.lrc` lyrics, or clean notes completely offline.\n\n- **Bold** & *Italic* inline formatting\n- [ ] Checklist task item\n- Instant `.docx`, `.md`, and `.pdf` export\n"
            )
        )
    }
    var paperTheme by remember { mutableStateOf("Default") } // Default, Sepia, Mint, Night
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }
    var lrcStepCounter by remember { mutableIntStateOf(0) }
    var previewMode by remember { mutableStateOf(false) }

    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun pushChange(newText: String, newCursor: Int = newText.length) {
        if (newText != editorValue.text) {
            undoStack.add(editorValue.text)
            if (undoStack.size > 50) undoStack.removeAt(0)
            redoStack.clear()
        }
        editorValue = TextFieldValue(text = newText, selection = TextRange(newCursor.coerceIn(0, newText.length)))
    }

    LaunchedEffect(initialUri) {
        val u = initialUri ?: return@LaunchedEffect
        val displayName = u.lastPathSegment?.substringAfterLast('/') ?: "Document.txt"
        val loaded = withContext(Dispatchers.IO) {
            OfficeDocumentEngine.readWordOrText(context, u, displayName).getOrNull()
        }
        if (loaded != null) {
            editorValue = TextFieldValue(loaded)
            title = displayName.substringBeforeLast('.').ifBlank { title }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Document.docx"
            val loaded = withContext(Dispatchers.IO) {
                OfficeDocumentEngine.readWordOrText(context, uri, displayName).getOrNull()
            }
            if (loaded != null) {
                pushChange(loaded)
                title = displayName.substringBeforeLast('.').ifBlank { title }
                onShowMessage("Loaded $title")
            }
        }
    }

    val saveMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                }
                onShowMessage(if (res.isSuccess) "Saved Markdown document" else "Save failed")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                }
                onShowMessage(if (res.isSuccess) "Saved PDF document" else "PDF export failed")
            }
        }
    }

    val wordCount = remember(editorValue.text) {
        editorValue.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = editorValue.text.length
    val matchCount = remember(editorValue.text, findQuery) {
        if (findQuery.isBlank()) 0
        else Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).findAll(editorValue.text).count()
    }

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
                subtitle = "$wordCount words • $charCount chars • Offline Markdown / LRC / PDF",
                onBack = onBack,
                backTestTag = "word_craft_back_btn"
            )

            // Title + Open + Undo / Redo + Find/Replace
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(editorValue.text)
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            editorValue = TextFieldValue(prev, TextRange(prev.length))
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.testTag("wordcraft_undo_btn")
                ) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(editorValue.text)
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            editorValue = TextFieldValue(next, TextRange(next.length))
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.testTag("wordcraft_redo_btn")
                ) {
                    Icon(Icons.Rounded.Redo, contentDescription = "Redo")
                }
                IconButton(
                    onClick = { showFindReplace = !showFindReplace },
                    modifier = Modifier.testTag("wordcraft_find_btn")
                ) {
                    Icon(Icons.Rounded.FindReplace, contentDescription = "Find and replace")
                }
                IconButton(
                    onClick = {
                        openDocLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/rtf",
                                "text/*",
                                "application/octet-stream"
                            )
                        )
                    },
                    modifier = Modifier.testTag("wordcraft_open_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open document")
                }
            }

            // Expandable Find & Replace Panel
            AnimatedVisibility(visible = showFindReplace) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                label = { Text("Find ($matchCount)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                label = { Text("Replace") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (findQuery.isNotBlank()) {
                                        val idx = editorValue.text.indexOf(findQuery, ignoreCase = true)
                                        if (idx >= 0) {
                                            val updated = editorValue.text.substring(0, idx) + replaceQuery + editorValue.text.substring(idx + findQuery.length)
                                            pushChange(updated, idx + replaceQuery.length)
                                        }
                                    }
                                },
                                enabled = matchCount > 0,
                                shape = CircleShape
                            ) { Text("Replace Next") }
                            Button(
                                onClick = {
                                    if (findQuery.isNotBlank()) {
                                        val updated = Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE)
                                            .replace(editorValue.text, Regex.escapeReplacement(replaceQuery))
                                        pushChange(updated)
                                        onShowMessage("Replaced $matchCount occurrence(s)")
                                    }
                                },
                                enabled = matchCount > 0,
                                shape = CircleShape
                            ) { Text("Replace All") }
                        }
                    }
                }
            }

            // Markdown & LRC Formatting Toolbar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        selected = previewMode,
                        onClick = { previewMode = !previewMode },
                        label = { Text(if (previewMode) "Edit" else "Reflow View") },
                        modifier = Modifier.testTag("wordcraft_preview_toggle")
                    )
                }
                item {
                    FilterChip(
                        selected = paperTheme != "Default",
                        onClick = {
                            paperTheme = when (paperTheme) {
                                "Default" -> "Sepia"
                                "Sepia" -> "Mint"
                                "Mint" -> "Night"
                                else -> "Default"
                            }
                        },
                        label = { Text("Paper: $paperTheme") }
                    )
                }
                WordCraftFormatAction.entries.forEach { action ->
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                previewMode = false
                                val lrcMs = if (action == WordCraftFormatAction.LRC_TIMESTAMP) {
                                    (lrcStepCounter++ * 4000L)
                                } else 0L
                                val (updated, cursor) = WordCraftMarkdownHelper.applyAction(
                                    text = editorValue.text,
                                    selectionStart = editorValue.selection.start,
                                    selectionEnd = editorValue.selection.end,
                                    action = action,
                                    lrcTimestampMs = lrcMs
                                )
                                pushChange(updated, cursor)
                            },
                            label = { Text(action.label) },
                            modifier = Modifier.testTag("wordcraft_fmt_${action.name.lowercase()}")
                        )
                    }
                }
            }

            if (!previewMode) {
                OutlinedTextField(
                    value = editorValue,
                    onValueChange = { updated ->
                        if (updated.text != editorValue.text) {
                            undoStack.add(editorValue.text)
                            if (undoStack.size > 50) undoStack.removeAt(0)
                            redoStack.clear()
                        }
                        editorValue = updated
                    },
                    placeholder = { Text("Start writing in Markdown, plain text, or .lrc lyrics…") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("wordcraft_editor_field")
                )
            } else {
                val paperBg = when (paperTheme) {
                    "Sepia" -> Color(0xFFFBE4C6)
                    "Mint" -> Color(0xFFC8E6C9)
                    "Night" -> Color(0xFF0F172A)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = paperBg,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        editorValue.text.lines().forEach { line ->
                            when {
                                line.startsWith("### ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown(line.removePrefix("### ")),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                line.startsWith("## ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown(line.removePrefix("## ")),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                line.startsWith("# ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown(line.removePrefix("# ")),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                line.startsWith("- [x] ", ignoreCase = true) -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown("☑ " + line.drop(6)),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                line.startsWith("- [ ] ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown("☐ " + line.drop(6)),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                line.startsWith("> ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown("❝ " + line.removePrefix("> ")),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                line.startsWith("- ") -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown("• " + line.removePrefix("- ")),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                else -> Text(
                                    WordCraftMarkdownHelper.renderInlineMarkdown(line),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(title).ifBlank { "OneCraft_Doc" }
                            val fileName = "$safe.docx"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.writeDocxBytes(title, editorValue.text)
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context, fileName, DocumentRepository.mimeForExtension("docx"), bytes
                                )
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                onShowMessage("Saved $fileName to Documents/OneCraft")
                            }.onFailure {
                                onShowMessage("DOCX save failed: ${it.message}")
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("wordcraft_export_docx_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(".docx")
                }

                OutlinedButton(
                    onClick = {
                        val safe = OneCraftCoreBridge.sanitizeFilename(title).ifBlank { "OneCraft_Note" }
                        pendingSaveBytes = editorValue.text.toByteArray(Charsets.UTF_8)
                        saveMdLauncher.launch("$safe.md")
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("wordcraft_export_md_btn")
                ) {
                    Text(".md")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(title).ifBlank { "OneCraft_Note" }
                            val fileName = "$safe.pdf"
                            val res = withContext(Dispatchers.IO) {
                                val pdfBytes = OfficeDocumentEngine.renderMarkdownToPdfBytes(title, editorValue.text)
                                OneCraftStorageExporter.saveBytesToDocuments(context, fileName, "application/pdf", pdfBytes)
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                onShowMessage("Saved $fileName to Documents/OneCraft")
                            }.onFailure {
                                onShowMessage("PDF export failed: ${it.message}")
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("wordcraft_export_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(".pdf")
                }
            }
        }
    }
}

private fun buildWordCraftPdfBytes(title: String, body: String): ByteArray? = runCatching {
    val doc = PdfDocument()
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
    var y = 60f
    page.canvas.drawText(title.take(64), 44f, y, titlePaint)
    y += 30f

    body.lines().forEach { rawLine ->
        val wrapped = rawLine.chunked(82).ifEmpty { listOf("") }
        wrapped.forEach { chunk ->
            if (y > 785f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                y = 56f
            }
            val isHeading = chunk.startsWith("#")
            val cleaned = chunk.trimStart('#', ' ')
            page.canvas.drawText(cleaned, 44f, y, if (isHeading) hPaint else bodyPaint)
            y += if (isHeading) 22f else 17f
        }
    }
    doc.finishPage(page)
    val bos = ByteArrayOutputStream()
    doc.writeTo(bos)
    doc.close()
    bos.toByteArray()
}.getOrNull()
