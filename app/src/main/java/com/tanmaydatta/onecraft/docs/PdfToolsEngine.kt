package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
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
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.min

data class PdfDocumentInfo(
    val title: String,
    val author: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val isEncrypted: Boolean,
    val isLikelyScanned: Boolean
)

data class PdfOverlayItem(
    val pageIndex: Int,
    val kind: String, // TEXT, STAMP, SYMBOL, SHAPE, STICKY, WHITEOUT, HIGHLIGHT_AREA
    val text: String = "",
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val normW: Float = 0.25f,
    val normH: Float = 0.08f,
    val colorArgb: Int = 0xFFE11D48.toInt()
)

data class PdfInkStroke(
    val pageIndex: Int,
    val pointsNorm: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val strokeWidthPx: Float,
    val isHighlighter: Boolean = false
)

enum class ScanFilterMode(val label: String) {
    ORIGINAL("Original"),
    MAGIC_COLOR("Magic Color"),
    BW_DOC("B&W Crisp"),
    SHADOW_REMOVE("Shadow Clean")
}

object PdfToolsEngine {

    suspend fun inspectPdf(context: Context, uri: Uri): Result<PdfDocumentInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Cannot open PDF")
            PDDocument.load(bytes).use { doc ->
                val info = doc.documentInformation
                val stripper = PDFTextStripper().apply {
                    startPage = 1
                    endPage = min(3, doc.numberOfPages.coerceAtLeast(1))
                }
                val sampleText = runCatching { stripper.getText(doc).trim() }.getOrDefault("")
                PdfDocumentInfo(
                    title = info?.title?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment ?: "Document.pdf"),
                    author = info?.author?.takeIf { it.isNotBlank() } ?: "Local Offline PDF",
                    pageCount = doc.numberOfPages,
                    fileSizeBytes = bytes.size.toLong(),
                    isEncrypted = doc.isEncrypted,
                    isLikelyScanned = doc.numberOfPages > 0 && sampleText.length < 24
                )
            }
        }
    }

    suspend fun renderPdfPageBitmap(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        maxWidthPx: Int = 1200
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.4f, 2.5f)
                        val w = (page.width * scale).toInt().coerceIn(200, 1800)
                        val h = (page.height * scale).toInt().coerceIn(200, 2600)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    suspend fun extractAllText(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    PDFTextStripper().getText(doc).trim()
                }
            } ?: ""
        }
    }

    suspend fun extractPageText(context: Context, uri: Uri, pageIndex: Int): String = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    val p = (pageIndex + 1).coerceIn(1, doc.numberOfPages.coerceAtLeast(1))
                    PDFTextStripper().apply {
                        startPage = p
                        endPage = p
                    }.getText(doc).trim()
                }
            }.orEmpty()
        }.getOrDefault("")
    }

    suspend fun searchTextPages(context: Context, uri: Uri, query: String): List<Int> = withContext(Dispatchers.IO) {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return@withContext emptyList()
        runCatching {
            val matches = mutableListOf<Int>()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    val stripper = PDFTextStripper()
                    for (p in 1..doc.numberOfPages) {
                        stripper.startPage = p
                        stripper.endPage = p
                        val txt = runCatching { stripper.getText(doc) }.getOrDefault("")
                        if (txt.lowercase().contains(needle)) {
                            matches += (p - 1)
                        }
                    }
                }
            }
            matches
        }.getOrDefault(emptyList())
    }

    /**
     * Runs on-device unbundled Play Services ML Kit Text Recognition OCR on a Bitmap.
     */
    suspend fun recognizeBitmapOcr(bitmap: Bitmap): Result<String> = withContext(Dispatchers.Default) {
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val input = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(input)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(Result.success(result.text.trim()))
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
        }
    }

    suspend fun runOcrOnPdfPages(
        context: Context,
        uri: Uri,
        maxPages: Int = 8
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder()
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: error("Cannot open PDF")
            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    val total = min(renderer.pageCount, maxPages)
                    for (i in 0 until total) {
                        renderer.openPage(i).use { page ->
                            val w = (page.width * 1.6f).toInt().coerceIn(480, 1400)
                            val h = (page.height * 1.6f).toInt().coerceIn(600, 2000)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val pageText = recognizeBitmapOcr(bmp).getOrDefault("")
                            bmp.recycle()
                            if (pageText.isNotBlank()) {
                                sb.append("--- Page ${i + 1} ---\n").append(pageText).append("\n\n")
                            }
                        }
                    }
                }
            }
            sb.toString().trim().ifBlank { "No recognizable text detected in scanned pages." }
        }
    }

    suspend fun mergePdfs(context: Context, uris: List<Uri>, outputName: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val merger = PDFMergerUtility()
            val tempOut = File(context.cacheDir, "merged_${System.currentTimeMillis()}.pdf")
            merger.destinationFileName = tempOut.absolutePath
            val tempSources = mutableListOf<File>()
            try {
                uris.forEachIndexed { i, uri ->
                    val src = File(context.cacheDir, "m_src_${i}_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(src).use { output -> input.copyTo(output) }
                    }
                    tempSources += src
                    merger.addSource(src)
                }
                merger.mergeDocuments(null)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName.ensureExt("pdf"),
                    mimeType = "application/pdf",
                    bytes = tempOut.readBytes()
                ).getOrThrow()
            } finally {
                tempSources.forEach { runCatching { it.delete() } }
                runCatching { tempOut.delete() }
            }
        }
    }

    suspend fun saveEditedPdf(
        context: Context,
        sourceUri: Uri,
        outputName: String,
        strokes: List<PdfInkStroke> = emptyList(),
        overlays: List<PdfOverlayItem> = emptyList(),
        watermarkText: String? = null,
        addPageNumbers: Boolean = false,
        password: String? = null,
        pageOrder: List<Int>? = null,
        pageRotations: Map<Int, Int> = emptyMap(),
        insertBlankAtEnd: Boolean = false,
        insertRuledAtEnd: Boolean = false
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Unable to read source PDF")
            PDDocument.load(bytes).use { srcDoc ->
                val outDoc = PDDocument()
                try {
                    val indices = pageOrder?.filter { it in 0 until srcDoc.numberOfPages }
                        ?.takeIf { it.isNotEmpty() }
                        ?: (0 until srcDoc.numberOfPages).toList()

                    indices.forEach { origIdx ->
                        val imported = outDoc.importPage(srcDoc.getPage(origIdx))
                        val extraRot = pageRotations[origIdx] ?: 0
                        if (extraRot != 0) {
                            imported.rotation = (imported.rotation + extraRot) % 360
                        }
                    }

                    if (insertBlankAtEnd || insertRuledAtEnd) {
                        val newPage = PDPage(PDRectangle.A4)
                        outDoc.addPage(newPage)
                        if (insertRuledAtEnd) {
                            PDPageContentStream(outDoc, newPage).use { cs ->
                                cs.setStrokingColor(200, 215, 235)
                                cs.setLineWidth(0.7f)
                                var y = 760f
                                while (y > 60f) {
                                    cs.moveTo(48f, y)
                                    cs.lineTo(PDRectangle.A4.width - 48f, y)
                                    cs.stroke()
                                    y -= 26f
                                }
                            }
                        }
                    }

                    val totalPages = outDoc.numberOfPages
                    for (pIdx in 0 until totalPages) {
                        val page = outDoc.getPage(pIdx)
                        val mediaBox = page.mediaBox
                        val pageStrokes = strokes.filter { it.pageIndex == pIdx }
                        val pageOverlays = overlays.filter { it.pageIndex == pIdx }
                        val needsDraw = pageStrokes.isNotEmpty() || pageOverlays.isNotEmpty() ||
                            !watermarkText.isNullOrBlank() || addPageNumbers

                        if (needsDraw) {
                            PDPageContentStream(outDoc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                                // Watermark
                                if (!watermarkText.isNullOrBlank()) {
                                    cs.beginText()
                                    cs.setFont(PDType1Font.HELVETICA_BOLD, 34f)
                                    cs.setNonStrokingColor(210, 210, 218)
                                    cs.newLineAtOffset(mediaBox.width * 0.18f, mediaBox.height * 0.48f)
                                    cs.showText(sanitizePdfAscii(watermarkText))
                                    cs.endText()
                                }
                                // Page Numbers
                                if (addPageNumbers) {
                                    cs.beginText()
                                    cs.setFont(PDType1Font.HELVETICA, 10f)
                                    cs.setNonStrokingColor(90, 90, 100)
                                    cs.newLineAtOffset(mediaBox.width / 2f - 18f, 22f)
                                    cs.showText("${pIdx + 1} / $totalPages")
                                    cs.endText()
                                }
                                // Ink strokes
                                pageStrokes.forEach { st ->
                                    if (st.pointsNorm.size >= 2) {
                                        val r = Color.red(st.colorArgb)
                                        val g = Color.green(st.colorArgb)
                                        val b = Color.blue(st.colorArgb)
                                        cs.setStrokingColor(r, g, b)
                                        cs.setLineWidth(if (st.isHighlighter) 10f else (st.strokeWidthPx / 2.5f).coerceIn(1.2f, 8f))
                                        val first = st.pointsNorm.first()
                                        cs.moveTo(first.first * mediaBox.width, (1f - first.second) * mediaBox.height)
                                        st.pointsNorm.drop(1).forEach { pt ->
                                            cs.lineTo(pt.first * mediaBox.width, (1f - pt.second) * mediaBox.height)
                                        }
                                        cs.stroke()
                                    }
                                }
                                // Text, Stamps, Shapes, Whiteout, Sticky notes
                                pageOverlays.forEach { item ->
                                    val x = item.normX * mediaBox.width
                                    val y = (1f - item.normY) * mediaBox.height
                                    val w = item.normW * mediaBox.width
                                    val h = item.normH * mediaBox.height
                                    val r = Color.red(item.colorArgb)
                                    val g = Color.green(item.colorArgb)
                                    val b = Color.blue(item.colorArgb)
                                    when (item.kind) {
                                        "WHITEOUT" -> {
                                            cs.setNonStrokingColor(255, 255, 255)
                                            cs.addRect(x - w / 2f, y - h / 2f, w, h)
                                            cs.fill()
                                        }
                                        "HIGHLIGHT_AREA" -> {
                                            cs.setNonStrokingColor(255, 245, 157)
                                            cs.addRect(x - w / 2f, y - h / 2f, w, h)
                                            cs.fill()
                                        }
                                        "SHAPE" -> {
                                            cs.setStrokingColor(r, g, b)
                                            cs.setLineWidth(2.2f)
                                            cs.addRect(x - w / 2f, y - h / 2f, w, h)
                                            cs.stroke()
                                        }
                                        "STAMP" -> {
                                            cs.setStrokingColor(r, g, b)
                                            cs.setLineWidth(2f)
                                            cs.addRect(x - 62f, y - 16f, 124f, 30f)
                                            cs.stroke()
                                            cs.beginText()
                                            cs.setFont(PDType1Font.HELVETICA_BOLD, 13f)
                                            cs.setNonStrokingColor(r, g, b)
                                            cs.newLineAtOffset(x - 52f, y - 5f)
                                            cs.showText(sanitizePdfAscii(item.text))
                                            cs.endText()
                                        }
                                        else -> {
                                            cs.beginText()
                                            cs.setFont(PDType1Font.HELVETICA_BOLD, 13f)
                                            cs.setNonStrokingColor(r, g, b)
                                            cs.newLineAtOffset(x, y)
                                            cs.showText(sanitizePdfAscii(item.text))
                                            cs.endText()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!password.isNullOrBlank()) {
                        val ap = AccessPermission()
                        val spp = StandardProtectionPolicy(password, password, ap).apply {
                            encryptionKeyLength = 128
                            permissions = ap
                        }
                        outDoc.protect(spp)
                    }

                    val baos = ByteArrayOutputStream()
                    outDoc.save(baos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName.ensureExt("pdf"),
                        mimeType = "application/pdf",
                        bytes = baos.toByteArray()
                    ).getOrThrow()
                } finally {
                    outDoc.close()
                }
            }
        }
    }

    suspend fun reducePdfSize(context: Context, sourceUri: Uri, outputName: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val outDoc = PDDocument()
            try {
                context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    page.width.coerceIn(480, 960),
                                    page.height.coerceIn(640, 1350),
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                                outDoc.addPage(pdPage)
                                val img = JPEGFactory.createFromImage(outDoc, bmp, 0.58f)
                                PDPageContentStream(outDoc, pdPage).use { cs ->
                                    cs.drawImage(img, 0f, 0f, pdPage.mediaBox.width, pdPage.mediaBox.height)
                                }
                                bmp.recycle()
                            }
                        }
                    }
                }
                val baos = ByteArrayOutputStream()
                outDoc.save(baos)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName.ensureExt("pdf"),
                    mimeType = "application/pdf",
                    bytes = baos.toByteArray()
                ).getOrThrow()
            } finally {
                outDoc.close()
            }
        }
    }

    suspend fun exportPdfAsImages(
        context: Context,
        sourceUri: Uri,
        baseName: String,
        asSingleLongImage: Boolean
    ): Result<List<Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmaps = mutableListOf<Bitmap>()
            context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val limit = min(renderer.pageCount, if (asSingleLongImage) 6 else 25)
                    for (i in 0 until limit) {
                        renderer.openPage(i).use { page ->
                            val w = 900
                            val h = (page.height * (w.toFloat() / page.width.coerceAtLeast(1))).toInt().coerceIn(400, 1400)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps += bmp
                        }
                    }
                }
            }
            if (bitmaps.isEmpty()) error("No pages to export")
            val savedUris = mutableListOf<Uri>()
            if (asSingleLongImage) {
                val width = bitmaps.maxOf { it.width }
                val totalHeight = bitmaps.sumOf { it.height }
                val stitched = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(stitched)
                canvas.drawColor(Color.WHITE)
                var y = 0f
                bitmaps.forEach { b ->
                    canvas.drawBitmap(b, 0f, y, null)
                    y += b.height
                    b.recycle()
                }
                val baos = ByteArrayOutputStream()
                stitched.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                stitched.recycle()
                savedUris += OneCraftStorageExporter.saveBytesToPictures(
                    context,
                    "${baseName}_long_${System.currentTimeMillis()}.jpg",
                    "image/jpeg",
                    baos.toByteArray()
                ).getOrThrow()
            } else {
                bitmaps.forEachIndexed { i, b ->
                    val baos = ByteArrayOutputStream()
                    b.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                    b.recycle()
                    savedUris += OneCraftStorageExporter.saveBytesToPictures(
                        context,
                        "${baseName}_p${i + 1}.jpg",
                        "image/jpeg",
                        baos.toByteArray()
                    ).getOrThrow()
                }
            }
            savedUris
        }
    }

    suspend fun extractEmbeddedImages(context: Context, sourceUri: Uri, baseName: String): Result<List<Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            val saved = mutableListOf<Uri>()
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    var count = 0
                    for (page in doc.pages) {
                        val resources = page.resources ?: continue
                        for (name in resources.xObjectNames) {
                            val xobj = runCatching { resources.getXObject(name) }.getOrNull()
                            if (xobj is PDImageXObject) {
                                val bmp = runCatching { xobj.image }.getOrNull() ?: continue
                                val baos = ByteArrayOutputStream()
                                bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                                bmp.recycle()
                                count++
                                saved += OneCraftStorageExporter.saveBytesToPictures(
                                    context,
                                    "${baseName}_img_$count.jpg",
                                    "image/jpeg",
                                    baos.toByteArray()
                                ).getOrThrow()
                            }
                        }
                    }
                }
            }
            saved
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputName: String,
        filterMode: ScanFilterMode = ScanFilterMode.ORIGINAL,
        idCardDualOnSingleA4: Boolean = false
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (imageUris.isEmpty()) error("Select at least one image")
            val doc = PDDocument()
            try {
                if (idCardDualOnSingleA4 && imageUris.size >= 2) {
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    val margin = 56f
                    val slotW = PDRectangle.A4.width - margin * 2
                    val slotH = (PDRectangle.A4.height - margin * 3) / 2f
                    PDPageContentStream(doc, page).use { cs ->
                        imageUris.take(2).forEachIndexed { idx, uri ->
                            val raw = decodeBitmapFromUri(context, uri) ?: return@forEachIndexed
                            val filtered = applyScanFilter(raw, filterMode)
                            if (filtered !== raw) raw.recycle()
                            val img = JPEGFactory.createFromImage(doc, filtered, 0.88f)
                            val y = if (idx == 0) PDRectangle.A4.height - margin - slotH else margin
                            cs.drawImage(img, margin, y, slotW, slotH)
                            filtered.recycle()
                        }
                    }
                } else {
                    imageUris.forEach { uri ->
                        val raw = decodeBitmapFromUri(context, uri) ?: return@forEach
                        val filtered = applyScanFilter(raw, filterMode)
                        if (filtered !== raw) raw.recycle()
                        val page = PDPage(PDRectangle.A4)
                        doc.addPage(page)
                        val img = JPEGFactory.createFromImage(doc, filtered, 0.86f)
                        val scale = min(
                            (PDRectangle.A4.width - 40f) / filtered.width,
                            (PDRectangle.A4.height - 40f) / filtered.height
                        )
                        val drawW = filtered.width * scale
                        val drawH = filtered.height * scale
                        val x = (PDRectangle.A4.width - drawW) / 2f
                        val y = (PDRectangle.A4.height - drawH) / 2f
                        PDPageContentStream(doc, page).use { cs ->
                            cs.drawImage(img, x, y, drawW, drawH)
                        }
                        filtered.recycle()
                    }
                }
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName.ensureExt("pdf"),
                    mimeType = "application/pdf",
                    bytes = baos.toByteArray()
                ).getOrThrow()
            } finally {
                doc.close()
            }
        }
    }

    suspend fun convertPdfToOffice(
        context: Context,
        sourceUri: Uri,
        baseName: String,
        targetExt: String // "docx", "pptx", "xlsx", "csv"
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            var text = extractAllText(context, sourceUri).getOrDefault("")
            if (text.length < 16) {
                text = runOcrOnPdfPages(context, sourceUri).getOrDefault(text)
            }
            val safeBase = baseName.substringBeforeLast('.').ifBlank { "Converted" }
            when (targetExt.lowercase()) {
                "docx" -> {
                    val bytes = OfficeDocumentEngine.writeDocxBytes(safeBase, text)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context, "$safeBase.docx", DocumentRepository.mimeForExtension("docx"), bytes
                    ).getOrThrow()
                }
                "pptx" -> {
                    val paragraphs = text.split("\n\n").filter { it.isNotBlank() }.ifEmpty { listOf(text) }
                    val slides = paragraphs.chunked(3).mapIndexed { i, chunk ->
                        SlideModel("s_$i", "$safeBase — Slide ${i + 1}", chunk.joinToString("\n"))
                    }
                    val bytes = OfficeDocumentEngine.writePptxBytes(slides)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context, "$safeBase.pptx", DocumentRepository.mimeForExtension("pptx"), bytes
                    ).getOrThrow()
                }
                "xlsx" -> {
                    val rows = text.split('\n').filter { it.isNotBlank() }.map { line ->
                        line.split(Regex("""\s{2,}|\t|,""")).map { it.trim() }
                    }
                    val bytes = OfficeDocumentEngine.writeXlsxBytes(rows)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context, "$safeBase.xlsx", DocumentRepository.mimeForExtension("xlsx"), bytes
                    ).getOrThrow()
                }
                else -> {
                    val csv = text.split('\n').filter { it.isNotBlank() }.joinToString("\n") { line ->
                        line.split(Regex("""\s{2,}|\t""")).joinToString(",") { cell ->
                            "\"${cell.trim().replace("\"", "\"\"")}\""
                        }
                    }
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context, "$safeBase.csv", "text/csv", csv.toByteArray(Charsets.UTF_8)
                    ).getOrThrow()
                }
            }
        }
    }

    fun applyScanFilter(src: Bitmap, mode: ScanFilterMode): Bitmap {
        if (mode == ScanFilterMode.ORIGINAL) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val matrix = ColorMatrix()
        when (mode) {
            ScanFilterMode.BW_DOC -> {
                matrix.setSaturation(0f)
                val contrast = 1.65f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 22f
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            contrast, 0f, 0f, 0f, translate,
                            0f, contrast, 0f, 0f, translate,
                            0f, 0f, contrast, 0f, translate,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ScanFilterMode.MAGIC_COLOR -> {
                matrix.setSaturation(1.28f)
                val contrast = 1.24f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 16f
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            contrast, 0f, 0f, 0f, translate,
                            0f, contrast, 0f, 0f, translate,
                            0f, 0f, contrast, 0f, translate,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ScanFilterMode.SHADOW_REMOVE -> {
                val gain = 1.18f
                val lift = 28f
                matrix.set(
                    floatArrayOf(
                        gain, 0f, 0f, 0f, lift,
                        0f, gain, 0f, 0f, lift,
                        0f, 0f, gain, 0f, lift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ScanFilterMode.ORIGINAL -> Unit
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun printPdfUri(context: Context, uri: Uri, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName.ensureExt("pdf"))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("No destination file")
                    return
                }
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                }.onSuccess {
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback?.onWriteFailed(err.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1600 || opts.outHeight / sample > 2200) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun sanitizePdfAscii(text: String): String = text.map { ch ->
        if (ch.code in 32..126) ch else ' '
    }.joinToString("").take(120)

    private fun String.ensureExt(ext: String): String =
        if (lowercase().endsWith(".$ext")) this else "$this.$ext"
}
