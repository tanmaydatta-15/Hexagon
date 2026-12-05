/*
 * OneCraft — Offline PDF Tools & Bundled Dual-Script ML Kit OCR Engine
 * Copyright (C) 2025-2026 Tanmay Datta
 * Powered by Android PdfRenderer, Apache PDFBox-Android, and bundled ML Kit Latin + Devanagari OCR.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume

data class PdfDocumentInfo(
    val title: String,
    val author: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val isEncrypted: Boolean,
    val isLikelyScanned: Boolean
)

data class PdfInkStroke(
    val pageIndex: Int,
    val pointsNorm: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val strokeWidthPx: Float,
    val isHighlighter: Boolean
)

data class PdfOverlayItem(
    val pageIndex: Int,
    val kind: String, // TEXT, STICKY, STAMP, SYMBOL, WHITEOUT, HIGHLIGHT_AREA, SHAPE
    val text: String,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float,
    val colorArgb: Int
)

enum class ScanFilterMode(val label: String) {
    ORIGINAL("Original"),
    DOCUMENT_CRISP("Crisp Doc"),
    BOOK_SHADOW_REMOVE("De-Shadow"),
    HIGH_CONTRAST_BW("Exam B&W"),
    GRAYSCALE("Grayscale")
}

object PdfToolsEngine {

    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val devanagariRecognizer by lazy {
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    private fun copyUriToTempPdf(context: Context, uri: Uri): File {
        val temp = File.createTempFile("onecraft_pdf_", ".pdf", context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { out -> input.copyTo(out) }
        } ?: error("Cannot read PDF stream")
        return temp
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name.ifBlank { "Document.pdf" }
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    val name = c.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Document.pdf" } ?: "Document.pdf"
    }

    suspend fun inspectPdf(context: Context, uri: Uri): Result<PdfDocumentInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTempPdf(context, uri)
            try {
                val displayName = resolveDisplayName(context, uri)
                PDDocument.load(temp).use { doc ->
                    val stripper = PDFTextStripper().apply {
                        startPage = 1
                        endPage = minOf(2, doc.numberOfPages.coerceAtLeast(1))
                    }
                    val sampleText = if (doc.numberOfPages > 0) stripper.getText(doc).trim() else ""
                    val title = doc.documentInformation?.title?.takeIf { it.isNotBlank() } ?: displayName
                    val author = doc.documentInformation?.author?.takeIf { it.isNotBlank() } ?: "Local Document"
                    PdfDocumentInfo(
                        title = title,
                        author = author,
                        pageCount = doc.numberOfPages,
                        fileSizeBytes = temp.length(),
                        isEncrypted = doc.isEncrypted,
                        isLikelyScanned = doc.numberOfPages > 0 && sampleText.length < 24
                    )
                }
            } finally {
                temp.delete()
            }
        }
    }

    suspend fun renderPdfPageBitmap(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        maxWidthPx: Int = 1150
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val pfd = if (uri.scheme == "file") {
                ParcelFileDescriptor.open(File(uri.path.orEmpty()), ParcelFileDescriptor.MODE_READ_ONLY)
            } else {
                context.contentResolver.openFileDescriptor(uri, "r")
            } ?: return@runCatching null

            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.4f, 3.0f)
                        val targetW = (page.width * scale).toInt().coerceAtLeast(64)
                        val targetH = (page.height * scale).toInt().coerceAtLeast(64)
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    suspend fun extractPageText(context: Context, uri: Uri, pageIndex: Int): String = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTempPdf(context, uri)
            try {
                PDDocument.load(temp).use { doc ->
                    if (pageIndex !in 0 until doc.numberOfPages) return@use ""
                    val stripper = PDFTextStripper().apply {
                        startPage = pageIndex + 1
                        endPage = pageIndex + 1
                    }
                    stripper.getText(doc).trim()
                }
            } finally {
                temp.delete()
            }
        }.getOrDefault("")
    }

    suspend fun searchTextPages(context: Context, uri: Uri, query: String): List<Int> = withContext(Dispatchers.IO) {
        val needle = query.trim()
        if (needle.isBlank()) return@withContext emptyList()
        runCatching {
            val temp = copyUriToTempPdf(context, uri)
            try {
                PDDocument.load(temp).use { doc ->
                    val matches = mutableListOf<Int>()
                    val stripper = PDFTextStripper()
                    for (p in 1..doc.numberOfPages) {
                        stripper.startPage = p
                        stripper.endPage = p
                        val txt = stripper.getText(doc)
                        if (txt.contains(needle, ignoreCase = true)) {
                            matches += (p - 1)
                        }
                    }
                    matches
                }
            } finally {
                temp.delete()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun mergePdfs(
        context: Context,
        uris: List<Uri>,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temps = uris.map { copyUriToTempPdf(context, it) }
            val outFile = File.createTempFile("onecraft_merged_", ".pdf", context.cacheDir)
            try {
                val merger = PDFMergerUtility()
                temps.forEach { merger.addSource(it) }
                merger.destinationFileName = outFile.absolutePath
                merger.mergeDocuments(null)
                val bytes = outFile.readBytes()
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName,
                    mimeType = "application/pdf",
                    bytes = bytes
                ).getOrThrow()
            } finally {
                temps.forEach { it.delete() }
                outFile.delete()
            }
        }
    }

    suspend fun saveEditedPdf(
        context: Context,
        sourceUri: Uri,
        outputName: String,
        strokes: List<PdfInkStroke>,
        overlays: List<PdfOverlayItem>,
        watermarkText: String?,
        addPageNumbers: Boolean,
        password: String?,
        pageOrder: List<Int>,
        pageRotations: Map<Int, Int>,
        insertBlankAtEnd: Boolean,
        insertRuledAtEnd: Boolean
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTempPdf(context, sourceUri)
            try {
                PDDocument.load(temp).use { srcDoc ->
                    PDDocument().use { outDoc ->
                        val effectiveOrder = pageOrder.filter { it in 0 until srcDoc.numberOfPages }
                            .ifEmpty { (0 until srcDoc.numberOfPages).toList() }

                        effectiveOrder.forEachIndexed { pos, origIdx ->
                            val imported = outDoc.importPage(srcDoc.getPage(origIdx))
                            val rot = (imported.rotation + (pageRotations[origIdx] ?: 0)) % 360
                            imported.rotation = rot

                            val box = imported.mediaBox ?: PDRectangle.A4
                            val pw = box.width
                            val ph = box.height

                            val pageStrokes = strokes.filter { it.pageIndex == pos }
                            val pageOverlays = overlays.filter { it.pageIndex == pos }
                            val needsOverlay = pageStrokes.isNotEmpty() || pageOverlays.isNotEmpty() ||
                                !watermarkText.isNullOrBlank() || addPageNumbers

                            if (needsOverlay) {
                                PDPageContentStream(
                                    outDoc,
                                    imported,
                                    PDPageContentStream.AppendMode.APPEND,
                                    true,
                                    true
                                ).use { cs ->
                                    pageOverlays.forEach { ov ->
                                        val cx = ov.normX * pw
                                        val cy = (1f - ov.normY) * ph
                                        val w = ov.normW * pw
                                        val h = ov.normH * ph
                                        when (ov.kind) {
                                            "WHITEOUT" -> {
                                                cs.setNonStrokingColor(255, 255, 255)
                                                cs.addRect(cx - w / 2f, cy - h / 2f, w, h)
                                                cs.fill()
                                            }
                                            "HIGHLIGHT_AREA" -> {
                                                cs.setNonStrokingColor(255, 241, 118)
                                                cs.addRect(cx - w / 2f, cy - h / 2f, w, h)
                                                cs.fill()
                                            }
                                            "SHAPE" -> {
                                                val r = Color.red(ov.colorArgb)
                                                val g = Color.green(ov.colorArgb)
                                                val b = Color.blue(ov.colorArgb)
                                                cs.setStrokingColor(r, g, b)
                                                cs.setLineWidth(2f)
                                                cs.addRect(cx - w / 2f, cy - h / 2f, w, h)
                                                cs.stroke()
                                            }
                                            else -> {
                                                val r = Color.red(ov.colorArgb)
                                                val g = Color.green(ov.colorArgb)
                                                val b = Color.blue(ov.colorArgb)
                                                if (ov.kind == "STICKY") {
                                                    cs.setNonStrokingColor(255, 245, 157)
                                                    cs.addRect(cx - 4f, cy - 16f, (ov.text.length * 6.5f + 16f).coerceIn(80f, 220f), 26f)
                                                    cs.fill()
                                                }
                                                cs.beginText()
                                                cs.setFont(PDType1Font.HELVETICA_BOLD, 12f)
                                                cs.setNonStrokingColor(r, g, b)
                                                cs.newLineAtOffset(cx.coerceIn(16f, pw - 90f), cy.coerceIn(24f, ph - 24f))
                                                cs.showText(sanitizePdfText(ov.text))
                                                cs.endText()
                                            }
                                        }
                                    }

                                    pageStrokes.forEach { st ->
                                        if (st.pointsNorm.size >= 2) {
                                            val r = Color.red(st.colorArgb)
                                            val g = Color.green(st.colorArgb)
                                            val b = Color.blue(st.colorArgb)
                                            cs.setStrokingColor(r, g, b)
                                            cs.setLineWidth(if (st.isHighlighter) 9f else 2.2f)
                                            val p0 = st.pointsNorm.first()
                                            cs.moveTo(p0.first * pw, (1f - p0.second) * ph)
                                            st.pointsNorm.drop(1).forEach { (nx, ny) ->
                                                cs.lineTo(nx * pw, (1f - ny) * ph)
                                            }
                                            cs.stroke()
                                        }
                                    }

                                    if (!watermarkText.isNullOrBlank()) {
                                        cs.beginText()
                                        cs.setFont(PDType1Font.HELVETICA_BOLD, 34f)
                                        cs.setNonStrokingColor(190, 195, 205)
                                        cs.newLineAtOffset(pw * 0.18f, ph * 0.48f)
                                        cs.showText(sanitizePdfText(watermarkText))
                                        cs.endText()
                                    }

                                    if (addPageNumbers) {
                                        cs.beginText()
                                        cs.setFont(PDType1Font.HELVETICA, 10f)
                                        cs.setNonStrokingColor(90, 96, 110)
                                        cs.newLineAtOffset(pw * 0.45f, 18f)
                                        cs.showText("Page ${pos + 1} / ${effectiveOrder.size}")
                                        cs.endText()
                                    }
                                }
                            }
                        }

                        if (insertBlankAtEnd || insertRuledAtEnd) {
                            val newPage = PDPage(PDRectangle.A4)
                            outDoc.addPage(newPage)
                            if (insertRuledAtEnd) {
                                PDPageContentStream(outDoc, newPage).use { cs ->
                                    cs.setStrokingColor(203, 213, 225)
                                    cs.setLineWidth(0.75f)
                                    var y = PDRectangle.A4.height - 64f
                                    while (y > 48f) {
                                        cs.moveTo(40f, y)
                                        cs.lineTo(PDRectangle.A4.width - 40f, y)
                                        cs.stroke()
                                        y -= 24f
                                    }
                                }
                            }
                        }

                        if (!password.isNullOrBlank()) {
                            val ap = AccessPermission()
                            val spp = StandardProtectionPolicy(password, password, ap).apply {
                                encryptionKeyLength = 128
                            }
                            outDoc.protect(spp)
                        }

                        val bos = ByteArrayOutputStream()
                        outDoc.save(bos)
                        OneCraftStorageExporter.saveBytesToDocuments(
                            context = context,
                            displayName = outputName,
                            mimeType = "application/pdf",
                            bytes = bos.toByteArray()
                        ).getOrThrow()
                    }
                }
            } finally {
                temp.delete()
            }
        }
    }

    private fun sanitizePdfText(raw: String): String =
        raw.map { ch -> if (ch.code in 32..126) ch else ' ' }.joinToString("")

    /**
     * Runs 100% offline bundled ML Kit Text Recognition (Latin + Devanagari) across bitmap inputs.
     */
    suspend fun recognizeBitmapText(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val latinText = suspendCancellableCoroutine<String> { cont ->
            latinRecognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result.text.trim()) }
                .addOnFailureListener { cont.resume("") }
        }
        val devText = suspendCancellableCoroutine<String> { cont ->
            devanagariRecognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result.text.trim()) }
                .addOnFailureListener { cont.resume("") }
        }
        val hasDevanagari = devText.any { ch -> ch in '\u0900'..'\u097F' }
        when {
            hasDevanagari && latinText.isNotBlank() && devText != latinText -> {
                val mergedLines = (latinText.lines() + devText.lines())
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                mergedLines.joinToString("\n")
            }
            devText.length > latinText.length && hasDevanagari -> devText
            latinText.isNotBlank() -> latinText
            else -> devText
        }
    }

    suspend fun runOcrOnPdfPages(context: Context, uri: Uri, maxPages: Int = 12): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val info = inspectPdf(context, uri).getOrThrow()
            val count = minOf(info.pageCount, maxPages)
            val sb = StringBuilder()
            for (idx in 0 until count) {
                val bmp = renderPdfPageBitmap(context, uri, idx, maxWidthPx = 1400) ?: continue
                try {
                    val txt = recognizeBitmapText(bmp)
                    if (txt.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append("\n\n")
                        sb.append("--- Page ${idx + 1} ---\n").append(txt)
                    }
                } finally {
                    bmp.recycle()
                }
            }
            sb.toString().ifBlank { "No recognizable text detected in scanned pages." }
        }
    }

    suspend fun convertPdfToOffice(
        context: Context,
        uri: Uri,
        baseName: String,
        targetExt: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val info = inspectPdf(context, uri).getOrThrow()
            val pageTexts = mutableListOf<String>()
            for (i in 0 until info.pageCount) {
                val txt = extractPageText(context, uri, i)
                if (txt.isNotBlank()) pageTexts += txt
            }
            val joined = if (pageTexts.isEmpty()) {
                runOcrOnPdfPages(context, uri).getOrDefault("")
            } else {
                pageTexts.joinToString("\n\n")
            }
            val safeBase = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Converted" }
            val ext = targetExt.lowercase(Locale.US)
            val bytes = when (ext) {
                "docx" -> OfficeDocumentEngine.writeRichDocxBytes(
                    OfficeDocumentEngine.parsePlainOrLegacyToRichDoc(safeBase, joined)
                )
                "xlsx" -> {
                    val rows = joined.lines()
                        .filter { it.isNotBlank() }
                        .map { line -> line.split(Regex("\\s{2,}|\\t|\\|")).map { it.trim() } }
                        .ifEmpty { listOf(listOf("Page", "Extracted Content")) }
                    OfficeDocumentEngine.writeXlsxBytes(rows)
                }
                "pptx" -> {
                    val slides = pageTexts.ifEmpty { listOf(joined) }.mapIndexed { idx, txt ->
                        val lines = txt.lines().map { it.trim() }.filter { it.isNotBlank() }
                        SlideModel(
                            title = lines.firstOrNull()?.take(48) ?: "Slide ${idx + 1}",
                            bullets = lines.drop(1).take(6)
                        )
                    }
                    OfficeDocumentEngine.writePptxBytes(slides)
                }
                else -> joined.toByteArray(Charsets.UTF_8)
            }
            OneCraftStorageExporter.saveBytesToDocuments(
                context = context,
                displayName = "$safeBase.$ext",
                mimeType = DocumentRepository.mimeForExtension(ext),
                bytes = bytes
            ).getOrThrow()
        }
    }

    fun printPdfUri(context: Context, uri: Uri, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { out ->
                            input.copyTo(out)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    suspend fun exportPdfAsImages(
        context: Context,
        uri: Uri,
        baseName: String,
        longImage: Boolean
    ): Result<List<Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            val info = inspectPdf(context, uri).getOrThrow()
            val safeBase = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "PDF" }
            val savedUris = mutableListOf<Uri>()
            if (longImage) {
                val pages = (0 until minOf(info.pageCount, 8)).mapNotNull {
                    renderPdfPageBitmap(context, uri, it, maxWidthPx = 960)
                }
                if (pages.isEmpty()) error("No pages to export")
                val totalW = pages.maxOf { it.width }
                val totalH = pages.sumOf { it.height }
                val combined = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(combined)
                canvas.drawColor(Color.WHITE)
                var y = 0f
                pages.forEach { bmp ->
                    canvas.drawBitmap(bmp, 0f, y, null)
                    y += bmp.height
                    bmp.recycle()
                }
                val bos = ByteArrayOutputStream()
                combined.compress(Bitmap.CompressFormat.JPEG, 92, bos)
                combined.recycle()
                val outUri = OneCraftStorageExporter.saveBytesToPictures(
                    context = context,
                    displayName = "${safeBase}_Long.jpg",
                    mimeType = "image/jpeg",
                    bytes = bos.toByteArray()
                ).getOrThrow()
                savedUris += outUri
            } else {
                for (i in 0 until info.pageCount) {
                    val bmp = renderPdfPageBitmap(context, uri, i, maxWidthPx = 1280) ?: continue
                    val bos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, bos)
                    bmp.recycle()
                    val outUri = OneCraftStorageExporter.saveBytesToPictures(
                        context = context,
                        displayName = "${safeBase}_Page_${i + 1}.png",
                        mimeType = "image/png",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                    savedUris += outUri
                }
            }
            savedUris
        }
    }

    suspend fun extractEmbeddedImages(
        context: Context,
        uri: Uri,
        baseName: String
    ): Result<List<Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTempPdf(context, uri)
            val safeBase = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "PDF" }
            val outUris = mutableListOf<Uri>()
            try {
                PDDocument.load(temp).use { doc ->
                    var count = 0
                    for (pIdx in 0 until doc.numberOfPages) {
                        val res = doc.getPage(pIdx).resources ?: continue
                        for (name in res.xObjectNames) {
                            val xObj = res.getXObject(name)
                            if (xObj is PDImageXObject) {
                                val bmp = xObj.image ?: continue
                                val bos = ByteArrayOutputStream()
                                bmp.compress(Bitmap.CompressFormat.PNG, 95, bos)
                                bmp.recycle()
                                count++
                                val outUri = OneCraftStorageExporter.saveBytesToPictures(
                                    context = context,
                                    displayName = "${safeBase}_Img_${count}.png",
                                    mimeType = "image/png",
                                    bytes = bos.toByteArray()
                                ).getOrThrow()
                                outUris += outUri
                            }
                        }
                    }
                }
            } finally {
                temp.delete()
            }
            if (outUris.isEmpty()) error("No embedded raster images found in PDF")
            outUris
        }
    }

    suspend fun reducePdfSize(
        context: Context,
        uri: Uri,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val info = inspectPdf(context, uri).getOrThrow()
            PDDocument().use { outDoc ->
                for (i in 0 until info.pageCount) {
                    val bmp = renderPdfPageBitmap(context, uri, i, maxWidthPx = 960) ?: continue
                    val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                    outDoc.addPage(page)
                    val jpg = JPEGFactory.createFromImage(outDoc, bmp, 0.72f)
                    bmp.recycle()
                    PDPageContentStream(outDoc, page).use { cs ->
                        cs.drawImage(jpg, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                    }
                }
                val bos = ByteArrayOutputStream()
                outDoc.save(bos)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName,
                    mimeType = "application/pdf",
                    bytes = bos.toByteArray()
                ).getOrThrow()
            }
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputName: String,
        idCardTwoUp: Boolean = false
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (imageUris.isEmpty()) error("No images selected")
            PDDocument().use { doc ->
                if (idCardTwoUp && imageUris.size >= 2) {
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    val frontBmp = decodeSampledBitmap(context, imageUris[0], 1400)
                    val backBmp = decodeSampledBitmap(context, imageUris[1], 1400)
                    PDPageContentStream(doc, page).use { cs ->
                        val pw = PDRectangle.A4.width
                        val ph = PDRectangle.A4.height
                        val cardW = pw * 0.72f
                        val cardH = cardW * 0.63f
                        val x = (pw - cardW) / 2f
                        frontBmp?.let {
                            val img = LosslessFactory.createFromImage(doc, it)
                            cs.drawImage(img, x, ph * 0.56f, cardW, cardH)
                            it.recycle()
                        }
                        backBmp?.let {
                            val img = LosslessFactory.createFromImage(doc, it)
                            cs.drawImage(img, x, ph * 0.16f, cardW, cardH)
                            it.recycle()
                        }
                    }
                } else {
                    imageUris.forEach { uri ->
                        val bmp = decodeSampledBitmap(context, uri, 1600) ?: return@forEach
                        val page = PDPage(PDRectangle.A4)
                        doc.addPage(page)
                        val pw = PDRectangle.A4.width
                        val ph = PDRectangle.A4.height
                        val scale = minOf((pw - 36f) / bmp.width, (ph - 36f) / bmp.height)
                        val drawW = bmp.width * scale
                        val drawH = bmp.height * scale
                        val x = (pw - drawW) / 2f
                        val y = (ph - drawH) / 2f
                        val img = JPEGFactory.createFromImage(doc, bmp, 0.88f)
                        bmp.recycle()
                        PDPageContentStream(doc, page).use { cs ->
                            cs.drawImage(img, x, y, drawW, drawH)
                        }
                    }
                }
                val bos = ByteArrayOutputStream()
                doc.save(bos)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName,
                    mimeType = "application/pdf",
                    bytes = bos.toByteArray()
                ).getOrThrow()
            }
        }
    }

    fun applyScanFilter(source: Bitmap, mode: ScanFilterMode): Bitmap {
        if (mode == ScanFilterMode.ORIGINAL) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cm = when (mode) {
            ScanFilterMode.ORIGINAL -> ColorMatrix()
            ScanFilterMode.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
            ScanFilterMode.DOCUMENT_CRISP -> ColorMatrix(
                floatArrayOf(
                    1.35f, 0f, 0f, 0f, -30f,
                    0f, 1.35f, 0f, 0f, -30f,
                    0f, 0f, 1.35f, 0f, -30f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ScanFilterMode.BOOK_SHADOW_REMOVE -> ColorMatrix().apply {
                setSaturation(0.15f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.5f, 0f, 0f, 0f, -15f,
                            0f, 1.5f, 0f, 0f, -15f,
                            0f, 0f, 1.5f, 0f, -15f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ScanFilterMode.HIGH_CONTRAST_BW -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            2.2f, 0f, 0f, 0f, -140f,
                            0f, 2.2f, 0f, 0f, -140f,
                            0f, 0f, 2.2f, 0f, -140f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, Matrix(), paint)
        return out
    }

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        val maxSide = maxOf(opts.outWidth, opts.outHeight)
        var sample = 1
        while (maxSide / sample > maxDim * 2) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }.getOrNull()
}
