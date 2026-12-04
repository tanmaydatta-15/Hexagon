package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SlideModel(
    val id: String,
    val title: String,
    val body: String,
    val speakerNotes: String = "",
    val themeId: String = "MIDNIGHT",
    val imageUriString: String? = null,
    val shapes: List<String> = emptyList() // e.g., "RECT", "CIRCLE", "ARROW"
)

/**
 * Lightweight, zero-bloat pure Kotlin OOXML (.docx, .xlsx, .pptx) & CSV/MD/RTF/PDF engine.
 * Reads and writes standards-compliant ZIP/XML OpenXML packages without pulling heavy Apache POI jars.
 */
object OfficeDocumentEngine {

    // =========================================================================
    // WORD (.docx / .md / .txt / .rtf)
    // =========================================================================

    fun readWordOrText(context: Context, uri: Uri, displayName: String): Result<String> = runCatching {
        val ext = displayName.substringAfterLast('.', "txt").lowercase()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open document")
        when (ext) {
            "docx" -> readDocxBytes(bytes)
            "rtf" -> stripRtfControlWords(bytes.toString(Charsets.UTF_8))
            else -> bytes.toString(Charsets.UTF_8)
        }
    }

    fun readDocxBytes(bytes: ByteArray): String {
        var documentXml: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    documentXml = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                entry = zis.nextEntry
            }
        }
        val xml = documentXml ?: return bytes.toString(Charsets.UTF_8)
        val paragraphs = Regex("""<w:p\b[^>]*>(.*?)</w:p>""", setOf(RegexOption.DOT_MATCHES_ALL))
            .findAll(xml)
            .map { match ->
                val pXml = match.groupValues[1]
                val isHeading1 = pXml.contains("Heading1", ignoreCase = true)
                val isHeading2 = pXml.contains("Heading2", ignoreCase = true)
                val isHeading3 = pXml.contains("Heading3", ignoreCase = true)
                val text = Regex("""<w:t\b[^>]*>(.*?)</w:t>""", setOf(RegexOption.DOT_MATCHES_ALL))
                    .findAll(pXml)
                    .joinToString("") { unescapeXml(it.groupValues[1]) }
                when {
                    text.isBlank() -> ""
                    isHeading1 -> "# $text"
                    isHeading2 -> "## $text"
                    isHeading3 -> "### $text"
                    else -> text
                }
            }
            .toList()
        return paragraphs.joinToString("\n").trim()
    }

    fun writeDocxBytes(title: String, markdownContent: String): ByteArray {
        val paragraphsXml = buildString {
            val lines = markdownContent.replace("\r\n", "\n").split('\n')
            lines.forEach { rawLine ->
                val trimmed = rawLine.trim()
                val (style, text) = when {
                    trimmed.startsWith("### ") -> "Heading3" to trimmed.removePrefix("### ")
                    trimmed.startsWith("## ") -> "Heading2" to trimmed.removePrefix("## ")
                    trimmed.startsWith("# ") -> "Heading1" to trimmed.removePrefix("# ")
                    else -> null to rawLine
                }
                val cleanText = text.replace("**", "").replace("__", "").replace("~~", "")
                val bold = text.contains("**")
                append("<w:p>")
                if (style != null) {
                    append("<w:pPr><w:pStyle w:val=\"$style\"/></w:pPr>")
                }
                append("<w:r>")
                if (bold || style != null) {
                    append("<w:rPr><w:b/>")
                    when (style) {
                        "Heading1" -> append("<w:sz w:val=\"36\"/>")
                        "Heading2" -> append("<w:sz w:val=\"28\"/>")
                        "Heading3" -> append("<w:sz w:val=\"24\"/>")
                    }
                    append("</w:rPr>")
                }
                append("<w:t xml:space=\"preserve\">${escapeXml(cleanText)}</w:t></w:r></w:p>")
            }
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $paragraphsXml
    <w:sectPr><w:pgSz w:w="12240" w:h="15840"/></w:sectPr>
  </w:body>
</w:document>"""

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rootRels)
            putZipText(zos, "word/document.xml", documentXml)
        }
        return out.toByteArray()
    }

    fun stripRtfControlWords(rtf: String): String {
        return rtf
            .replace(Regex("""\\par\b\s?"""), "\n")
            .replace(Regex("""\\[a-zA-Z]+-?\d*\s?"""), "")
            .replace("{", "")
            .replace("}", "")
            .trim()
    }

    // =========================================================================
    // EXCEL (.xlsx / .csv)
    // =========================================================================

    fun readSpreadsheetBytes(bytes: ByteArray, isXlsx: Boolean): List<List<String>> {
        if (!isXlsx) {
            return parseCsvText(bytes.toString(Charsets.UTF_8))
        }
        val entries = readZipEntries(ByteArrayInputStream(bytes))
        val sharedStringsXml = entries["xl/sharedStrings.xml"]
        val sharedStrings = if (sharedStringsXml != null) {
            Regex("""<si\b[^>]*>(.*?)</si>""", setOf(RegexOption.DOT_MATCHES_ALL))
                .findAll(sharedStringsXml)
                .map { si ->
                    Regex("""<t\b[^>]*>(.*?)</t>""", setOf(RegexOption.DOT_MATCHES_ALL))
                        .findAll(si.groupValues[1])
                        .joinToString("") { unescapeXml(it.groupValues[1]) }
                }
                .toList()
        } else {
            emptyList()
        }

        val sheetXml = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }?.value
            ?: return emptyList()

        val rows = mutableListOf<List<String>>()
        Regex("""<row\b[^>]*>(.*?)</row>""", setOf(RegexOption.DOT_MATCHES_ALL))
            .findAll(sheetXml)
            .forEach { rowMatch ->
                val rowMap = linkedMapOf<Int, String>()
                var maxCol = 0
                var fallbackCol = 0
                Regex("""<c\b([^>]*)>(.*?)</c>""", setOf(RegexOption.DOT_MATCHES_ALL))
                    .findAll(rowMatch.groupValues[1])
                    .forEach { cellMatch ->
                        val attrs = cellMatch.groupValues[1]
                        val body = cellMatch.groupValues[2]
                        val ref = Regex("""r="([A-Za-z]+)\d+"""").find(attrs)?.groupValues?.get(1)
                        val colIdx = if (ref != null) columnLettersToIndex(ref) else fallbackCol
                        fallbackCol = colIdx + 1
                        maxCol = maxOf(maxCol, colIdx)

                        val cellType = Regex("""t="([^"]+)"""").find(attrs)?.groupValues?.get(1)
                        val formula = Regex("""<f[^>]*>(.*?)</f>""", setOf(RegexOption.DOT_MATCHES_ALL))
                            .find(body)?.groupValues?.get(1)?.let { unescapeXml(it) }
                        val valueRaw = Regex("""<v[^>]*>(.*?)</v>""", setOf(RegexOption.DOT_MATCHES_ALL))
                            .find(body)?.groupValues?.get(1)?.let { unescapeXml(it) }
                        val inlineText = Regex("""<t[^>]*>(.*?)</t>""", setOf(RegexOption.DOT_MATCHES_ALL))
                            .find(body)?.groupValues?.get(1)?.let { unescapeXml(it) }

                        val cellValue = when {
                            !formula.isNullOrBlank() -> if (formula.startsWith("=")) formula else "=$formula"
                            cellType == "s" && valueRaw != null -> sharedStrings.getOrNull(valueRaw.toIntOrNull() ?: -1).orEmpty()
                            cellType == "inlineStr" -> inlineText.orEmpty()
                            else -> valueRaw ?: inlineText.orEmpty()
                        }
                        rowMap[colIdx] = cellValue
                    }
                val rowList = List(maxCol + 1) { idx -> rowMap[idx].orEmpty() }
                rows += rowList
            }
        return rows
    }

    fun writeXlsxBytes(rows: List<List<String>>, sheetName: String = "Sheet1"): ByteArray {
        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, row ->
                val rowNum = rIdx + 1
                append("""<row r="$rowNum">""")
                row.forEachIndexed { cIdx, rawVal ->
                    if (rawVal.isNotEmpty()) {
                        val ref = "${indexToColumnLetters(cIdx)}$rowNum"
                        val trimmed = rawVal.trim()
                        val numeric = trimmed.toDoubleOrNull()
                        when {
                            trimmed.startsWith("=") -> {
                                append("""<c r="$ref"><f>${escapeXml(trimmed.removePrefix("="))}</f></c>""")
                            }
                            numeric != null -> {
                                append("""<c r="$ref"><v>$trimmed</v></c>""")
                            }
                            else -> {
                                append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(rawVal)}</t></is></c>""")
                            }
                        }
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="${escapeXml(sheetName.take(31).ifBlank { "Sheet1" })}" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rootRels)
            putZipText(zos, "xl/workbook.xml", workbookXml)
            putZipText(zos, "xl/_rels/workbook.xml.rels", workbookRels)
            putZipText(zos, "xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    fun parseCsvText(csv: String): List<List<String>> {
        val lines = csv.replace("\r\n", "\n").split('\n').filter { it.isNotBlank() }
        return lines.map { line ->
            val cells = mutableListOf<String>()
            val sb = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' -> {
                        if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                            sb.append('"')
                            i++
                        } else {
                            inQuotes = !inQuotes
                        }
                    }
                    ch == ',' && !inQuotes -> {
                        cells += sb.toString()
                        sb.clear()
                    }
                    else -> sb.append(ch)
                }
                i++
            }
            cells += sb.toString()
            cells
        }
    }

    // =========================================================================
    // POWERPOINT (.pptx)
    // =========================================================================

    fun readPptxBytes(bytes: ByteArray): List<SlideModel> {
        val entries = readZipEntries(ByteArrayInputStream(bytes))
        val slideFiles = entries.keys
            .filter { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
            .sortedBy { name ->
                Regex("""slide(\d+)\.xml""").find(name)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            }

        if (slideFiles.isEmpty()) return emptyList()

        return slideFiles.mapIndexed { idx, path ->
            val slideXml = entries[path].orEmpty()
            val textChunks = Regex("""<a:t\b[^>]*>(.*?)</a:t>""", setOf(RegexOption.DOT_MATCHES_ALL))
                .findAll(slideXml)
                .map { unescapeXml(it.groupValues[1]).trim() }
                .filter { it.isNotBlank() }
                .toList()
            val title = textChunks.firstOrNull() ?: "Slide ${idx + 1}"
            val body = textChunks.drop(1).joinToString("\n")
            val notesKey = "ppt/notesSlides/notesSlide${idx + 1}.xml"
            val notes = entries[notesKey]?.let { nXml ->
                Regex("""<a:t\b[^>]*>(.*?)</a:t>""", setOf(RegexOption.DOT_MATCHES_ALL))
                    .findAll(nXml)
                    .map { unescapeXml(it.groupValues[1]).trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
            }.orEmpty()
            SlideModel(
                id = "slide_${idx + 1}",
                title = title,
                body = body,
                speakerNotes = notes
            )
        }
    }

    fun writePptxBytes(slides: List<SlideModel>): ByteArray {
        val safeSlides = slides.ifEmpty { listOf(SlideModel("slide_1", "Untitled Deck", "Created offline in OneCraft DeckCraft")) }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            val slideOverrides = safeSlides.indices.joinToString("\n") { i ->
                """  <Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>"""
            }
            val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
$slideOverrides
</Types>"""
            putZipText(zos, "[Content_Types].xml", contentTypes)

            val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""
            putZipText(zos, "_rels/.rels", rootRels)

            val sldIdList = safeSlides.indices.joinToString("\n") { i ->
                """    <p:sldId id="${256 + i}" r:id="rId${i + 1}"/>"""
            }
            val presentationXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldIdLst>
$sldIdList
  </p:sldIdLst>
  <p:sldSz cx="9144000" cy="5143500" type="screen16x9"/>
</p:presentation>"""
            putZipText(zos, "ppt/presentation.xml", presentationXml)

            val presRels = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                safeSlides.indices.forEach { i ->
                    append("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>""")
                }
                append("</Relationships>")
            }
            putZipText(zos, "ppt/_rels/presentation.xml.rels", presRels)

            safeSlides.forEachIndexed { idx, slide ->
                val bodyParas = slide.body.split('\n').joinToString("") { line ->
                    """<a:p><a:r><a:t>${escapeXml(line)}</a:t></a:r></a:p>"""
                }
                val slideXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr/>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="Title"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:txBody><a:bodyPr/><a:p><a:r><a:t>${escapeXml(slide.title)}</a:t></a:r></a:p></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="Body"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:txBody><a:bodyPr/>$bodyParas</p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>"""
                putZipText(zos, "ppt/slides/slide${idx + 1}.xml", slideXml)
            }
        }
        return out.toByteArray()
    }

    // =========================================================================
    // PDF EXPORT HELPERS (Android PdfDocument — 100% offline)
    // =========================================================================

    fun renderSlidesToPdfBytes(slides: List<SlideModel>): ByteArray {
        val doc = PdfDocument()
        val width = 960
        val height = 540
        slides.forEachIndexed { idx, slide ->
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, idx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            val bgColor = when (slide.themeId) {
                "CRIMSON" -> Color.parseColor("#2B0A12")
                "EMERALD" -> Color.parseColor("#0A261E")
                "PAPER" -> Color.parseColor("#FAF8F2")
                else -> Color.parseColor("#0F172A")
            }
            val fgColor = if (slide.themeId == "PAPER") Color.parseColor("#111827") else Color.WHITE
            val subColor = if (slide.themeId == "PAPER") Color.parseColor("#4B5563") else Color.parseColor("#CBD5E1")
            canvas.drawColor(bgColor)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = subColor
                textSize = 20f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = subColor
                textSize = 13f
            }

            canvas.drawText(slide.title.take(55), 56f, 92f, titlePaint)
            var y = 152f
            slide.body.split('\n').forEach { line ->
                if (y < height - 60f) {
                    canvas.drawText(line.take(86), 56f, y, bodyPaint)
                    y += 30f
                }
            }
            canvas.drawText("Slide ${idx + 1} / ${slides.size}  •  OneCraft DeckCraft", 56f, height - 24f, footerPaint)
            doc.finishPage(page)
        }
        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    fun renderMarkdownToPdfBytes(title: String, markdown: String): ByteArray {
        val doc = PdfDocument()
        val pageW = 595
        val pageH = 842
        val margin = 44f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18181B")
            textSize = 12f
        }
        val h1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val wrappedLines = mutableListOf<Pair<Paint, String>>()
        if (title.isNotBlank() && !markdown.trimStart().startsWith("# ")) {
            wrappedLines += h1Paint to title
            wrappedLines += bodyPaint to ""
        }
        markdown.replace("\r\n", "\n").split('\n').forEach { raw ->
            val trimmed = raw.trim()
            val (paint, text) = when {
                trimmed.startsWith("# ") -> h1Paint to trimmed.removePrefix("# ")
                trimmed.startsWith("## ") -> h2Paint to trimmed.removePrefix("## ")
                trimmed.startsWith("### ") -> h2Paint to trimmed.removePrefix("### ")
                else -> bodyPaint to raw.replace("**", "").replace("__", "")
            }
            val maxChars = if (paint === h1Paint) 44 else if (paint === h2Paint) 58 else 78
            if (text.isBlank()) {
                wrappedLines += paint to ""
            } else {
                var remaining = text
                while (remaining.length > maxChars) {
                    val splitAt = remaining.lastIndexOf(' ', maxChars).takeIf { it > 10 } ?: maxChars
                    wrappedLines += paint to remaining.substring(0, splitAt).trimEnd()
                    remaining = remaining.substring(splitAt).trimStart()
                }
                wrappedLines += paint to remaining
            }
        }

        var pageNum = 1
        var idx = 0
        while (idx < wrappedLines.size || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            var y = 58f
            while (idx < wrappedLines.size) {
                val (paint, line) = wrappedLines[idx]
                val step = when {
                    paint === h1Paint -> 28f
                    paint === h2Paint -> 22f
                    else -> 17f
                }
                if (y + step > pageH - 46f) break
                if (line.isNotEmpty()) {
                    canvas.drawText(line, margin, y, paint)
                }
                y += step
                idx++
            }
            doc.finishPage(page)
            pageNum++
            if (idx >= wrappedLines.size) break
        }

        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    // =========================================================================
    // INTERNAL XML / ZIP UTILITIES
    // =========================================================================

    private fun readZipEntries(input: InputStream): Map<String, String> {
        val map = linkedMapOf<String, String>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".xml", ignoreCase = true)) {
                    map[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun putZipText(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun columnLettersToIndex(letters: String): Int {
        var result = 0
        for (c in letters.uppercase()) {
            if (c in 'A'..'Z') {
                result = result * 26 + (c - 'A' + 1)
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun indexToColumnLetters(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }
}
