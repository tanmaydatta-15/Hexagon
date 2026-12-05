/*
 * OneCraft — Offline Office Document Engine (WYSIWYG DOCX, PDF, XLSX/CSV, PPTX)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Pure Kotlin OOXML (.docx/.xlsx/.pptx) + Android PdfDocument renderer with zero raw Markdown leaks.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class DocTextAlign(val label: String, val ooxmlVal: String) {
    LEFT("Left", "left"),
    CENTER("Center", "center"),
    RIGHT("Right", "right"),
    JUSTIFY("Justify", "both")
}

enum class RichBlockType(val label: String, val ooxmlStyle: String?) {
    TITLE("Title", "Title"),
    H1("H1", "Heading1"),
    H2("H2", "Heading2"),
    H3("H3", "Heading3"),
    PARAGRAPH("Body", null),
    BULLET("Bullet", null),
    NUMBERED("1. List", null),
    CHECKLIST("Checklist", null),
    TABLE("Table", null)
}

data class RichSpanStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val textColorHex: Long? = null,
    val highlightColorHex: Long? = null
)

data class RichDocSpan(
    val text: String,
    val style: RichSpanStyle = RichSpanStyle()
)

data class RichDocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: RichBlockType = RichBlockType.PARAGRAPH,
    val spans: List<RichDocSpan> = listOf(RichDocSpan("")),
    val alignment: DocTextAlign = DocTextAlign.LEFT,
    val checked: Boolean = false,
    val tableRows: List<List<String>> = emptyList()
) {
    fun plainText(): String = when (type) {
        RichBlockType.TABLE -> tableRows.joinToString("\n") { it.joinToString(" | ") }
        else -> spans.joinToString("") { it.text }
    }
}

data class RichDocDocument(
    val title: String,
    val blocks: List<RichDocBlock>
) {
    fun toPlainReadableText(): String = buildString {
        blocks.forEachIndexed { idx, block ->
            val prefix = when (block.type) {
                RichBlockType.BULLET -> "• "
                RichBlockType.NUMBERED -> "${idx + 1}. "
                RichBlockType.CHECKLIST -> if (block.checked) "☑ " else "☐ "
                else -> ""
            }
            append(prefix).append(block.plainText()).append('\n')
        }
    }.trim()
}

data class SlideModel(
    val title: String,
    val bullets: List<String>,
    val speakerNotes: String = ""
)

enum class PptThemePreset(val label: String, val bgHex: Long, val accentHex: Long, val textHex: Long) {
    MIDNIGHT("Midnight", 0xFF0F172A, 0xFF38BDF8, 0xFFF8FAFC),
    CRIMSON("Crimson", 0xFF450A0A, 0xFFF87171, 0xFFFEF2F2),
    IVORY("Ivory", 0xFFFFFBEB, 0xFFD97706, 0xFF1F2937),
    EMERALD("Emerald", 0xFF064E3B, 0xFF34D399, 0xFFECFDF5)
}

object OfficeDocumentEngine {

    private val HIGHLIGHT_OOXML_NAMES = mapOf(
        0xFFFFF59D to "yellow",
        0xFFBBF7D0 to "green",
        0xFFBAE6FD to "cyan",
        0xFFFECDD3 to "magenta"
    )

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun xmlUnescape(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    /**
     * Converts any raw text/legacy markdown string into clean WYSIWYG blocks so no `#`, `**`, or `- [ ]`
     * ever appears inside the WordCraft editor canvas.
     */
    fun parsePlainOrLegacyToRichDoc(title: String, raw: String): RichDocDocument {
        val blocks = mutableListOf<RichDocBlock>()
        var index = 0
        val lines = raw.lines()
        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trim()
            when {
                trimmed.startsWith("|") && trimmed.endsWith("|") -> {
                    val tableRows = mutableListOf<List<String>>()
                    while (index < lines.size) {
                        val tLine = lines[index].trim()
                        if (!tLine.startsWith("|") || !tLine.endsWith("|")) break
                        val cells = tLine.trim('|').split("|").map { it.trim() }
                        val isDivider = cells.all { cell -> cell.isNotEmpty() && cell.all { it == '-' || it == ':' } }
                        if (!isDivider) tableRows += cells
                        index++
                    }
                    if (tableRows.isNotEmpty()) {
                        blocks += RichDocBlock(type = RichBlockType.TABLE, tableRows = tableRows)
                    }
                    continue
                }
                trimmed.startsWith("### ") -> blocks += RichDocBlock(
                    type = RichBlockType.H3,
                    spans = parseCleanInlineSpans(trimmed.removePrefix("### "))
                )
                trimmed.startsWith("## ") -> blocks += RichDocBlock(
                    type = RichBlockType.H2,
                    spans = parseCleanInlineSpans(trimmed.removePrefix("## "))
                )
                trimmed.startsWith("# ") -> blocks += RichDocBlock(
                    type = RichBlockType.H1,
                    spans = parseCleanInlineSpans(trimmed.removePrefix("# "))
                )
                trimmed.startsWith("- [x] ", ignoreCase = true) -> blocks += RichDocBlock(
                    type = RichBlockType.CHECKLIST,
                    checked = true,
                    spans = parseCleanInlineSpans(trimmed.drop(6))
                )
                trimmed.startsWith("- [ ] ") -> blocks += RichDocBlock(
                    type = RichBlockType.CHECKLIST,
                    checked = false,
                    spans = parseCleanInlineSpans(trimmed.drop(6))
                )
                trimmed.startsWith("☑ ") -> blocks += RichDocBlock(
                    type = RichBlockType.CHECKLIST,
                    checked = true,
                    spans = parseCleanInlineSpans(trimmed.removePrefix("☑ "))
                )
                trimmed.startsWith("☐ ") -> blocks += RichDocBlock(
                    type = RichBlockType.CHECKLIST,
                    checked = false,
                    spans = parseCleanInlineSpans(trimmed.removePrefix("☐ "))
                )
                trimmed.startsWith("- ") || trimmed.startsWith("• ") -> blocks += RichDocBlock(
                    type = RichBlockType.BULLET,
                    spans = parseCleanInlineSpans(trimmed.drop(2))
                )
                Regex("""^\d+\.\s+.*""").matches(trimmed) -> blocks += RichDocBlock(
                    type = RichBlockType.NUMBERED,
                    spans = parseCleanInlineSpans(trimmed.replaceFirst(Regex("""^\d+\.\s+"""), ""))
                )
                trimmed.isEmpty() -> {
                    if (blocks.isNotEmpty() && blocks.last().plainText().isNotEmpty()) {
                        blocks += RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan("")))
                    }
                }
                else -> blocks += RichDocBlock(
                    type = RichBlockType.PARAGRAPH,
                    spans = parseCleanInlineSpans(line)
                )
            }
            index++
        }
        if (blocks.isEmpty()) {
            blocks += RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan("")))
        }
        return RichDocDocument(title = title.ifBlank { "Untitled Document" }, blocks = blocks)
    }

    private fun parseCleanInlineSpans(line: String): List<RichDocSpan> {
        val spans = mutableListOf<RichDocSpan>()
        var i = 0
        val buf = StringBuilder()
        fun flushPlain() {
            if (buf.isNotEmpty()) {
                spans += RichDocSpan(buf.toString())
                buf.clear()
            }
        }
        while (i < line.length) {
            when {
                line.startsWith("**", i) -> {
                    val close = line.indexOf("**", i + 2)
                    if (close > i + 2) {
                        flushPlain()
                        spans += RichDocSpan(line.substring(i + 2, close), RichSpanStyle(bold = true))
                        i = close + 2
                    } else {
                        buf.append(line[i]); i++
                    }
                }
                line.startsWith("~~", i) -> {
                    val close = line.indexOf("~~", i + 2)
                    if (close > i + 2) {
                        flushPlain()
                        spans += RichDocSpan(line.substring(i + 2, close), RichSpanStyle(strikethrough = true))
                        i = close + 2
                    } else {
                        buf.append(line[i]); i++
                    }
                }
                line.startsWith("__", i) -> {
                    val close = line.indexOf("__", i + 2)
                    if (close > i + 2) {
                        flushPlain()
                        spans += RichDocSpan(line.substring(i + 2, close), RichSpanStyle(underline = true))
                        i = close + 2
                    } else {
                        buf.append(line[i]); i++
                    }
                }
                line[i] == '*' -> {
                    val close = line.indexOf('*', i + 1)
                    if (close > i + 1) {
                        flushPlain()
                        spans += RichDocSpan(line.substring(i + 1, close), RichSpanStyle(italic = true))
                        i = close + 1
                    } else {
                        buf.append(line[i]); i++
                    }
                }
                else -> {
                    buf.append(line[i]); i++
                }
            }
        }
        flushPlain()
        return spans.ifEmpty { listOf(RichDocSpan("")) }
    }

    fun writeRichDocxBytes(doc: RichDocDocument): ByteArray {
        val bodyXml = buildString {
            doc.blocks.forEachIndexed { idx, block ->
                if (block.type == RichBlockType.TABLE && block.tableRows.isNotEmpty()) {
                    append("<w:tbl><w:tblPr><w:tblBorders>")
                    listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { side ->
                        append("""<w:$side w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""")
                    }
                    append("</w:tblBorders></w:tblPr>")
                    block.tableRows.forEachIndexed { rIdx, row ->
                        append("<w:tr>")
                        row.forEach { cell ->
                            append("<w:tc>")
                            if (rIdx == 0) {
                                append("""<w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/></w:tcPr>""")
                            }
                            append("<w:p><w:r>")
                            if (rIdx == 0) append("<w:rPr><w:b/></w:rPr>")
                            append("<w:t xml:space=\"preserve\">${xmlEscape(cell)}</w:t></w:r></w:p></w:tc>")
                        }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                } else {
                    append("<w:p><w:pPr>")
                    block.type.ooxmlStyle?.let { st -> append("""<w:pStyle w:val="$st"/>""") }
                    if (block.alignment != DocTextAlign.LEFT) {
                        append("""<w:jc w:val="${block.alignment.ooxmlVal}"/>""")
                    }
                    append("</w:pPr>")

                    val listPrefix = when (block.type) {
                        RichBlockType.BULLET -> "• "
                        RichBlockType.NUMBERED -> "${idx + 1}. "
                        RichBlockType.CHECKLIST -> if (block.checked) "☑ " else "☐ "
                        else -> ""
                    }
                    if (listPrefix.isNotEmpty()) {
                        append("""<w:r><w:rPr><w:b/></w:rPr><w:t xml:space="preserve">${xmlEscape(listPrefix)}</w:t></w:r>""")
                    }

                    val runs = block.spans.ifEmpty { listOf(RichDocSpan("")) }
                    runs.forEach { span ->
                        append("<w:r>")
                        val style = span.style
                        val isHeading = block.type in setOf(RichBlockType.TITLE, RichBlockType.H1, RichBlockType.H2, RichBlockType.H3)
                        val hasRPr = style.bold || isHeading || style.italic || style.underline || style.strikethrough ||
                            style.textColorHex != null || style.highlightColorHex != null
                        if (hasRPr) {
                            append("<w:rPr>")
                            if (style.bold || isHeading) append("<w:b/>")
                            if (style.italic) append("<w:i/>")
                            if (style.underline) append("""<w:u w:val="single"/>""")
                            if (style.strikethrough) append("<w:strike/>")
                            val sizeHalfPts = when (block.type) {
                                RichBlockType.TITLE -> 44
                                RichBlockType.H1 -> 36
                                RichBlockType.H2 -> 30
                                RichBlockType.H3 -> 26
                                else -> null
                            }
                            sizeHalfPts?.let { append("""<w:sz w:val="$it"/>""") }
                            style.textColorHex?.let { hex ->
                                val rgb = String.format(Locale.US, "%06X", hex and 0xFFFFFFL)
                                append("""<w:color w:val="$rgb"/>""")
                            }
                            style.highlightColorHex?.let { hl ->
                                val name = HIGHLIGHT_OOXML_NAMES[hl] ?: "yellow"
                                append("""<w:highlight w:val="$name"/>""")
                            }
                            append("</w:rPr>")
                        }
                        append("<w:t xml:space=\"preserve\">${xmlEscape(span.text)}</w:t></w:r>")
                    }
                    append("</w:p>")
                }
            }
        }

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr>
  </w:body>
</w:document>"""

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val wordRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:rPr><w:b/><w:sz w:val="44"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:rPr><w:b/><w:sz w:val="36"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:rPr><w:b/><w:sz w:val="26"/></w:rPr></w:style>
</w:styles>"""

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", rels)
            add("word/_rels/document.xml.rels", wordRels)
            add("word/styles.xml", stylesXml)
            add("word/document.xml", documentXml)
        }
        return bos.toByteArray()
    }

    fun writeDocxBytes(title: String, body: String): ByteArray =
        writeRichDocxBytes(parsePlainOrLegacyToRichDoc(title, body))

    fun readDocxAsRichDoc(bytes: ByteArray, fallbackTitle: String): RichDocDocument {
        var docXml = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    docXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                entry = zis.nextEntry
            }
        }
        if (docXml.isBlank()) {
            return RichDocDocument(fallbackTitle, listOf(RichDocBlock(spans = listOf(RichDocSpan("")))))
        }

        val blocks = mutableListOf<RichDocBlock>()
        // Extract top-level tables and paragraphs in document order
        val tokenRegex = Regex("""<w:tbl\b[^>]*>.*?</w:tbl>|<w:p\b[^>]*>.*?</w:p>""", RegexOption.DOT_MATCHES_ALL)
        tokenRegex.findAll(docXml).forEach { match ->
            val chunk = match.value
            if (chunk.startsWith("<w:tbl")) {
                val rows = Regex("""<w:tr\b[^>]*>(.*?)</w:tr>""", RegexOption.DOT_MATCHES_ALL).findAll(chunk).map { tr ->
                    Regex("""<w:tc\b[^>]*>(.*?)</w:tc>""", RegexOption.DOT_MATCHES_ALL).findAll(tr.groupValues[1]).map { tc ->
                        Regex("""<w:t[^>]*>(.*?)</w:t>""", RegexOption.DOT_MATCHES_ALL)
                            .findAll(tc.groupValues[1])
                            .joinToString("") { xmlUnescape(it.groupValues[1]) }
                    }.toList()
                }.filter { it.isNotEmpty() }.toList()
                if (rows.isNotEmpty()) {
                    blocks += RichDocBlock(type = RichBlockType.TABLE, tableRows = rows)
                }
            } else {
                val pStyle = Regex("""<w:pStyle\s+w:val="([^"]+)"""").find(chunk)?.groupValues?.get(1)
                val jcVal = Regex("""<w:jc\s+w:val="([^"]+)"""").find(chunk)?.groupValues?.get(1)
                val alignment = when (jcVal) {
                    "center" -> DocTextAlign.CENTER
                    "right" -> DocTextAlign.RIGHT
                    "both", "distribute" -> DocTextAlign.JUSTIFY
                    else -> DocTextAlign.LEFT
                }
                val parsedSpans = mutableListOf<RichDocSpan>()
                Regex("""<w:r\b[^>]*>(.*?)</w:r>""", RegexOption.DOT_MATCHES_ALL).findAll(chunk).forEach { rMatch ->
                    val rBody = rMatch.groupValues[1]
                    val rPr = Regex("""<w:rPr>(.*?)</w:rPr>""", RegexOption.DOT_MATCHES_ALL).find(rBody)?.groupValues?.get(1).orEmpty()
                    val text = Regex("""<w:t[^>]*>(.*?)</w:t>""", RegexOption.DOT_MATCHES_ALL)
                        .findAll(rBody)
                        .joinToString("") { xmlUnescape(it.groupValues[1]) }
                    if (text.isNotEmpty()) {
                        val colorHexStr = Regex("""<w:color\s+w:val="([0-9A-Fa-f]{6})"""").find(rPr)?.groupValues?.get(1)
                        val textColor = colorHexStr?.toLongOrNull(16)?.or(0xFF000000L)
                        val hlName = Regex("""<w:highlight\s+w:val="([^"]+)"""").find(rPr)?.groupValues?.get(1)
                        val hlHex = HIGHLIGHT_OOXML_NAMES.entries.firstOrNull { it.value.equals(hlName, true) }?.key
                        parsedSpans += RichDocSpan(
                            text = text,
                            style = RichSpanStyle(
                                bold = rPr.contains("<w:b/>") || rPr.contains("<w:b "),
                                italic = rPr.contains("<w:i/>") || rPr.contains("<w:i "),
                                underline = rPr.contains("<w:u "),
                                strikethrough = rPr.contains("<w:strike/>") || rPr.contains("<w:strike "),
                                textColorHex = textColor,
                                highlightColorHex = hlHex
                            )
                        )
                    }
                }
                val joined = parsedSpans.joinToString("") { it.text }
                var blockType = when (pStyle) {
                    "Title" -> RichBlockType.TITLE
                    "Heading1" -> RichBlockType.H1
                    "Heading2" -> RichBlockType.H2
                    "Heading3" -> RichBlockType.H3
                    else -> RichBlockType.PARAGRAPH
                }
                var isChecked = false
                val finalSpans = parsedSpans.toMutableList()
                if (blockType == RichBlockType.PARAGRAPH && finalSpans.isNotEmpty()) {
                    when {
                        joined.startsWith("• ") -> {
                            blockType = RichBlockType.BULLET
                            stripLeadingChars(finalSpans, 2)
                        }
                        joined.startsWith("☑ ") -> {
                            blockType = RichBlockType.CHECKLIST
                            isChecked = true
                            stripLeadingChars(finalSpans, 2)
                        }
                        joined.startsWith("☐ ") -> {
                            blockType = RichBlockType.CHECKLIST
                            isChecked = false
                            stripLeadingChars(finalSpans, 2)
                        }
                        Regex("""^\d+\.\s+.*""").matches(joined) -> {
                            blockType = RichBlockType.NUMBERED
                            val prefixLen = joined.indexOf(". ") + 2
                            if (prefixLen > 1) stripLeadingChars(finalSpans, prefixLen)
                        }
                    }
                }
                blocks += RichDocBlock(
                    type = blockType,
                    spans = finalSpans.ifEmpty { listOf(RichDocSpan("")) },
                    alignment = alignment,
                    checked = isChecked
                )
            }
        }
        return RichDocDocument(
            title = fallbackTitle,
            blocks = blocks.ifEmpty { listOf(RichDocBlock(spans = listOf(RichDocSpan("")))) }
        )
    }

    private fun stripLeadingChars(spans: MutableList<RichDocSpan>, count: Int) {
        var remaining = count
        while (remaining > 0 && spans.isNotEmpty()) {
            val first = spans.first()
            if (first.text.length <= remaining) {
                remaining -= first.text.length
                spans.removeAt(0)
            } else {
                spans[0] = first.copy(text = first.text.drop(remaining))
                remaining = 0
            }
        }
    }

    fun readRichDocument(context: Context, uri: Uri, displayName: String): Result<RichDocDocument> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open document")
        val lower = displayName.lowercase(Locale.US)
        val baseTitle = displayName.substringBeforeLast('.').ifBlank { "Document" }
        when {
            lower.endsWith(".docx") -> readDocxAsRichDoc(bytes, baseTitle)
            lower.endsWith(".rtf") -> {
                val raw = bytes.toString(Charsets.UTF_8)
                    .replace(Regex("""\\[a-z]+\d*\s?"""), " ")
                    .replace("{", "").replace("}", "")
                parsePlainOrLegacyToRichDoc(baseTitle, raw)
            }
            else -> parsePlainOrLegacyToRichDoc(baseTitle, bytes.toString(Charsets.UTF_8))
        }
    }

    fun readWordOrText(context: Context, uri: Uri, displayName: String): Result<String> =
        readRichDocument(context, uri, displayName).map { it.toPlainReadableText() }

    /**
     * Renders a WYSIWYG [RichDocDocument] directly to a formatted A4 PDF (real typography, colors,
     * alignments, checkboxes, bullet lists, and bordered tables — zero raw markdown characters).
     */
    fun renderRichDocToPdfBytes(doc: RichDocDocument): ByteArray {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 44f
        val contentWidth = (pageWidth - marginX * 2).toInt()

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = 52f

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = 48f
            }
        }

        // Document Header Title
        val docTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            color = Color.parseColor("#0F172A")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        page.canvas.drawText(doc.title.take(64), marginX, y, docTitlePaint)
        y += 28f

        var listNumCounter = 0
        doc.blocks.forEach { block ->
            if (block.type == RichBlockType.NUMBERED) listNumCounter++ else listNumCounter = 0

            if (block.type == RichBlockType.TABLE && block.tableRows.isNotEmpty()) {
                val cols = block.tableRows.maxOf { it.size }.coerceAtLeast(1)
                val colW = contentWidth.toFloat() / cols
                val rowH = 26f
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F1F5F9")
                    style = Paint.Style.FILL
                }
                val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 10.5f
                    color = Color.parseColor("#1E293B")
                }
                block.tableRows.forEachIndexed { rIdx, row ->
                    ensureSpace(rowH + 4f)
                    for (cIdx in 0 until cols) {
                        val rect = RectF(marginX + cIdx * colW, y, marginX + (cIdx + 1) * colW, y + rowH)
                        if (rIdx == 0) page.canvas.drawRect(rect, headerBgPaint)
                        page.canvas.drawRect(rect, borderPaint)
                        cellTextPaint.typeface = if (rIdx == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                        val text = row.getOrNull(cIdx).orEmpty().take(24)
                        page.canvas.drawText(text, rect.left + 6f, rect.top + 17f, cellTextPaint)
                    }
                    y += rowH
                }
                y += 10f
            } else {
                val textSizePt = when (block.type) {
                    RichBlockType.TITLE -> 20f
                    RichBlockType.H1 -> 17f
                    RichBlockType.H2 -> 14.5f
                    RichBlockType.H3 -> 13f
                    else -> 11.5f
                }
                val baseBold = block.type in setOf(RichBlockType.TITLE, RichBlockType.H1, RichBlockType.H2, RichBlockType.H3)
                val ssb = SpannableStringBuilder()
                val prefix = when (block.type) {
                    RichBlockType.BULLET -> "•  "
                    RichBlockType.NUMBERED -> "$listNumCounter.  "
                    RichBlockType.CHECKLIST -> if (block.checked) "☑  " else "☐  "
                    else -> ""
                }
                if (prefix.isNotEmpty()) {
                    val pStart = ssb.length
                    ssb.append(prefix)
                    ssb.setSpan(StyleSpan(Typeface.BOLD), pStart, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                block.spans.forEach { sp ->
                    val start = ssb.length
                    ssb.append(sp.text)
                    val end = ssb.length
                    if (end > start) {
                        val b = sp.style.bold || baseBold
                        val i = sp.style.italic
                        val tf = when {
                            b && i -> Typeface.BOLD_ITALIC
                            b -> Typeface.BOLD
                            i -> Typeface.ITALIC
                            else -> Typeface.NORMAL
                        }
                        if (tf != Typeface.NORMAL) ssb.setSpan(StyleSpan(tf), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (sp.style.underline) ssb.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (sp.style.strikethrough) ssb.setSpan(StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sp.style.textColorHex?.let { c ->
                            ssb.setSpan(ForegroundColorSpan(c.toInt()), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        sp.style.highlightColorHex?.let { hl ->
                            ssb.setSpan(BackgroundColorSpan(hl.toInt()), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                }
                if (ssb.isEmpty()) ssb.append(" ")
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = textSizePt
                    color = Color.parseColor("#1E293B")
                }
                val align = when (block.alignment) {
                    DocTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                    DocTextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                val layout = StaticLayout.Builder.obtain(ssb, 0, ssb.length, tp, contentWidth)
                    .setAlignment(align)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                val h = layout.height.toFloat()
                ensureSpace(h + 8f)
                page.canvas.save()
                page.canvas.translate(marginX, y)
                layout.draw(page.canvas)
                page.canvas.restore()
                y += h + if (baseBold) 10f else 6f
            }
        }

        pdf.finishPage(page)
        val bos = ByteArrayOutputStream()
        pdf.writeTo(bos)
        pdf.close()
        return bos.toByteArray()
    }

    fun renderMarkdownToPdfBytes(title: String, raw: String): ByteArray =
        renderRichDocToPdfBytes(parsePlainOrLegacyToRichDoc(title, raw))

    // --- Spreadsheet (.xlsx / .csv / .tsv) ---

    fun writeXlsxBytes(rows: List<List<String>>): ByteArray {
        val sheetRowsXml = buildString {
            rows.forEachIndexed { rIdx, row ->
                append("""<row r="${rIdx + 1}">""")
                row.forEachIndexed { cIdx, cell ->
                    val ref = "${colLabel(cIdx)}${rIdx + 1}"
                    val num = cell.trim().toDoubleOrNull()
                    if (num != null && !cell.trim().startsWith("=")) {
                        append("""<c r="$ref"><v>$num</v></c>""")
                    } else {
                        append("""<c r="$ref" t="inlineStr"><is><t>${xmlEscape(cell)}</t></is></c>""")
                    }
                }
                append("</row>")
            }
        }
        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>$sheetRowsXml</sheetData>
</worksheet>"""
        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""
        val wbRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", rels)
            add("xl/workbook.xml", workbookXml)
            add("xl/_rels/workbook.xml.rels", wbRels)
            add("xl/worksheets/sheet1.xml", sheetXml)
        }
        return bos.toByteArray()
    }

    fun readSpreadsheetBytes(bytes: ByteArray, isXlsx: Boolean): List<List<String>> {
        if (!isXlsx) {
            val raw = bytes.toString(Charsets.UTF_8)
            val sep = if (raw.contains('\t') && !raw.contains(',')) '\t' else ','
            return raw.lines().filter { it.isNotBlank() }.map { line ->
                parseDelimitedLine(line, sep)
            }
        }
        val sharedStrings = mutableListOf<String>()
        var sheetXml = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                        Regex("""<t[^>]*>(.*?)</t>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).forEach { m ->
                            sharedStrings += xmlUnescape(m.groupValues[1])
                        }
                    }
                    entry.name == "xl/worksheets/sheet1.xml" || (sheetXml.isEmpty() && entry.name.startsWith("xl/worksheets/sheet")) -> {
                        sheetXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
        if (sheetXml.isBlank()) return emptyList()
        val parsed = mutableListOf<List<String>>()
        Regex("""<row\b[^>]*>(.*?)</row>""", RegexOption.DOT_MATCHES_ALL).findAll(sheetXml).forEach { rMatch ->
            val row = mutableListOf<String>()
            Regex("""<c\b([^>]*)>(.*?)</c>""", RegexOption.DOT_MATCHES_ALL).findAll(rMatch.groupValues[1]).forEach { cMatch ->
                val attrs = cMatch.groupValues[1]
                val body = cMatch.groupValues[2]
                val ref = Regex("""r="([A-Z]+)\d+"""").find(attrs)?.groupValues?.get(1)
                val targetCol = ref?.let { colIndex(it) } ?: row.size
                while (row.size < targetCol) row += ""
                val isShared = attrs.contains("""t="s"""")
                val inlineText = Regex("""<t[^>]*>(.*?)</t>""", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
                val valText = Regex("""<v>(.*?)</v>""", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
                val cellValue = when {
                    inlineText != null -> xmlUnescape(inlineText)
                    isShared && valText != null -> sharedStrings.getOrNull(valText.toIntOrNull() ?: -1).orEmpty()
                    valText != null -> valText
                    else -> ""
                }
                row += cellValue
            }
            if (row.isNotEmpty()) parsed += row
        }
        return parsed
    }

    private fun parseDelimitedLine(line: String, sep: Char): List<String> {
        val cells = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"'); i++
                    } else inQuotes = !inQuotes
                }
                ch == sep && !inQuotes -> {
                    cells += cur.toString().trim()
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        cells += cur.toString().trim()
        return cells
    }

    private fun colLabel(index: Int): String {
        var c = index + 1
        val sb = StringBuilder()
        while (c > 0) {
            val rem = (c - 1) % 26
            sb.append(('A'.code + rem).toChar())
            c = (c - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun colIndex(label: String): Int {
        var result = 0
        for (ch in label.uppercase(Locale.US)) {
            if (ch in 'A'..'Z') result = result * 26 + (ch - 'A' + 1)
        }
        return (result - 1).coerceAtLeast(0)
    }

    // --- Presentation (.pptx & Slide PDF) ---

    fun writePptxBytes(slides: List<SlideModel>, theme: PptThemePreset = PptThemePreset.MIDNIGHT): ByteArray {
        val safeSlides = slides.ifEmpty { listOf(SlideModel("Presentation", listOf("Created in OneCraft DeckCraft"))) }
        val bgHex = String.format(Locale.US, "%06X", theme.bgHex and 0xFFFFFFL)
        val fgHex = String.format(Locale.US, "%06X", theme.textHex and 0xFFFFFFL)

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val slideRelIds = safeSlides.indices.joinToString("\n") { i ->
                """  <p:sldId id="${256 + i}" r:id="rId${i + 1}"/>"""
            }
            val presXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <p:sldIdLst>$slideRelIds</p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000" type="screen16x9"/>
</p:presentation>"""

            val presRels = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                safeSlides.indices.forEach { i ->
                    append("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>""")
                }
                append("</Relationships>")
            }

            val contentTypes = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
                append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
                append("""<Default Extension="xml" ContentType="application/xml"/>""")
                append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
                safeSlides.indices.forEach { i ->
                    append("""<Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
                }
                append("</Types>")
            }

            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/></Relationships>""")
            add("ppt/presentation.xml", presXml)
            add("ppt/_rels/presentation.xml.rels", presRels)

            safeSlides.forEachIndexed { idx, slide ->
                val bulletsXml = slide.bullets.joinToString("\n") { b ->
                    """<a:p><a:pPr marL="228600" indent="-228600"><a:buChar char="•"/></a:pPr><a:r><a:rPr lang="en-US" sz="2000"><a:solidFill><a:srgbClr val="$fgHex"/></a:solidFill></a:rPr><a:t>${xmlEscape(b)}</a:t></a:r></a:p>"""
                }
                val slideXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="$bgHex"/></a:solidFill></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="12192000" cy="6858000"/><a:chOff x="0" y="0"/><a:chExt cx="12192000" cy="6858000"/></a:xfrm></p:grpSpPr>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="Title"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="457200"/><a:ext cx="11277600" cy="1143000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
        </p:spPr>
        <p:txBody><a:bodyPr wrap="square" anchor="t"/><a:lstStyle/><a:p><a:r><a:rPr lang="en-US" sz="3200" b="1"><a:solidFill><a:srgbClr val="$fgHex"/></a:solidFill></a:rPr><a:t>${xmlEscape(slide.title)}</a:t></a:r></a:p></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="Content"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="457200" y="1828800"/><a:ext cx="11277600" cy="4343400"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
        </p:spPr>
        <p:txBody><a:bodyPr wrap="square" anchor="t"/><a:lstStyle/>$bulletsXml</p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>"""
                add("ppt/slides/slide${idx + 1}.xml", slideXml)
            }
        }
        return bos.toByteArray()
    }

    fun readPptxBytes(bytes: ByteArray): List<SlideModel> {
        val slidesMap = sortedMapOf<Int, SlideModel>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val m = Regex("""ppt/slides/slide(\d+)\.xml""").matchEntire(entry.name)
                if (m != null) {
                    val idx = m.groupValues[1].toIntOrNull() ?: 0
                    val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                    val paragraphs = Regex("""<a:p\b[^>]*>(.*?)</a:p>""", RegexOption.DOT_MATCHES_ALL)
                        .findAll(xml)
                        .map { pMatch ->
                            Regex("""<a:t[^>]*>(.*?)</a:t>""", RegexOption.DOT_MATCHES_ALL)
                                .findAll(pMatch.groupValues[1])
                                .joinToString("") { xmlUnescape(it.groupValues[1]) }
                                .trim()
                        }
                        .filter { it.isNotBlank() }
                        .toList()
                    val title = paragraphs.firstOrNull() ?: "Slide $idx"
                    val bullets = paragraphs.drop(1).map { it.removePrefix("• ").trim() }
                    slidesMap[idx] = SlideModel(title = title, bullets = bullets)
                }
                entry = zis.nextEntry
            }
        }
        return slidesMap.values.toList()
    }

    fun renderSlidesToPdfBytes(slides: List<SlideModel>, theme: PptThemePreset): ByteArray {
        val pdf = PdfDocument()
        val width = 842
        val height = 474
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.bgHex.toInt() }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accentHex.toInt() }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textHex.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textHex.toInt()
            textSize = 18f
        }
        slides.forEachIndexed { idx, slide ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, idx + 1).create())
            val c = page.canvas
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            c.drawRect(0f, 0f, 12f, height.toFloat(), accentPaint)
            c.drawText(slide.title.take(48), 44f, 76f, titlePaint)
            var y = 136f
            slide.bullets.forEach { b ->
                c.drawText("•  ${b.take(72)}", 48f, y, bodyPaint)
                y += 34f
            }
            pdf.finishPage(page)
        }
        val bos = ByteArrayOutputStream()
        pdf.writeTo(bos)
        pdf.close()
        return bos.toByteArray()
    }
}
