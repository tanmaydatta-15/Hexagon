package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.FilenameTemplatePref
import com.tanmaydatta.onecraft.docs.DocTextAlign
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PptThemePreset
import com.tanmaydatta.onecraft.docs.RichBlockType
import com.tanmaydatta.onecraft.docs.RichDocBlock
import com.tanmaydatta.onecraft.docs.RichDocDocument
import com.tanmaydatta.onecraft.docs.RichDocSpan
import com.tanmaydatta.onecraft.docs.RichSpanStyle
import com.tanmaydatta.onecraft.docs.SlideModel
import com.tanmaydatta.onecraft.downloader.MediaDownloadWorker
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocsOfficeAndDownloaderTest {

    @Test
    fun officeDocumentEngine_docxRoundTripPreservesFormattingAndTables() {
        val doc = RichDocDocument(
            title = "Quarterly Report",
            blocks = listOf(
                RichDocBlock(
                    type = RichBlockType.H1,
                    alignment = DocTextAlign.CENTER,
                    spans = listOf(
                        RichDocSpan(
                            "Executive Summary",
                            RichSpanStyle(bold = true, italic = true, underline = true, textColorHex = 0xFF2563EB, highlightColorHex = 0xFFFFF59D)
                        )
                    )
                ),
                RichDocBlock(
                    type = RichBlockType.CHECKLIST,
                    checked = true,
                    spans = listOf(RichDocSpan("Offline build verified", RichSpanStyle(strikethrough = true)))
                ),
                RichDocBlock(
                    type = RichBlockType.TABLE,
                    tableRows = listOf(
                        listOf("Metric", "Target"),
                        listOf("APK Size", "75 MB")
                    )
                )
            )
        )

        val bytes = OfficeDocumentEngine.writeRichDocxBytes(doc)
        assertTrue(bytes.isNotEmpty())

        val parsed = OfficeDocumentEngine.readDocxAsRichDoc(bytes, "Quarterly Report")
        assertEquals(3, parsed.blocks.size)
        assertEquals(RichBlockType.H1, parsed.blocks[0].type)
        assertEquals(DocTextAlign.CENTER, parsed.blocks[0].alignment)
        val style0 = parsed.blocks[0].spans.first().style
        assertTrue(style0.bold)
        assertTrue(style0.italic)
        assertTrue(style0.underline)
        assertEquals(0xFF2563EB, style0.textColorHex)
        assertEquals(0xFFFFF59D, style0.highlightColorHex)

        assertEquals(RichBlockType.CHECKLIST, parsed.blocks[1].type)
        assertTrue(parsed.blocks[1].checked)

        assertEquals(RichBlockType.TABLE, parsed.blocks[2].type)
        assertEquals("75 MB", parsed.blocks[2].tableRows[1][1])
    }

    @Test
    fun officeDocumentEngine_xlsxAndPptxRoundTrip() {
        val rows = listOf(
            listOf("Name", "Score"),
            listOf("Alpha", "95.5"),
            listOf("Beta", "88")
        )
        val xlsxBytes = OfficeDocumentEngine.writeXlsxBytes(rows)
        val parsedSheet = OfficeDocumentEngine.readSpreadsheetBytes(xlsxBytes, isXlsx = true)
        assertEquals(3, parsedSheet.size)
        assertEquals("Alpha", parsedSheet[1][0])
        assertEquals("95.5", parsedSheet[1][1])

        val slides = listOf(
            SlideModel("OneCraft Deck", listOf("First point", "Second point"), "Speaker cue"),
            SlideModel("Architecture", listOf("Offline first"))
        )
        val pptxBytes = OfficeDocumentEngine.writePptxBytes(slides, PptThemePreset.MIDNIGHT)
        val parsedSlides = OfficeDocumentEngine.readPptxBytes(pptxBytes)
        assertEquals(2, parsedSlides.size)
        assertEquals("OneCraft Deck", parsedSlides[0].title)
        assertEquals(listOf("First point", "Second point"), parsedSlides[0].bullets)
    }

    @Test
    fun documentRepository_deduplicateMergesCanonicalAndSizeNameDuplicates() {
        val docs = listOf(
            DocumentRecordEntity(
                uriString = "file:///storage/emulated/0/Download/Invoice.pdf",
                displayName = "Invoice.pdf",
                extension = "pdf",
                category = "PDF",
                mimeType = "application/pdf",
                sizeBytes = 4096L,
                parentFolder = "Download",
                modifiedAtMs = 1000L
            ),
            DocumentRecordEntity(
                uriString = "content://media/external/file/42",
                displayName = "invoice.pdf",
                extension = "pdf",
                category = "PDF",
                mimeType = "application/pdf",
                sizeBytes = 4096L,
                parentFolder = "Download",
                modifiedAtMs = 2000L,
                isFavorite = true
            ),
            DocumentRecordEntity(
                uriString = "file:///sdcard/Documents/Notes.docx",
                displayName = "Notes.docx",
                extension = "docx",
                category = "WORD",
                mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                sizeBytes = 2048L,
                parentFolder = "Documents",
                modifiedAtMs = 1500L
            )
        )

        val deduped = DocumentRepository.deduplicateWithCanonicalPaths(docs) { uri ->
            if (uri.contains("42")) "/storage/emulated/0/Download/Invoice.pdf" else null
        }

        assertEquals(2, deduped.size)
        val invoice = deduped.first { it.displayName.equals("Invoice.pdf", ignoreCase = true) }
        assertTrue("Expected favorite flag preserved during deduplication", invoice.isFavorite)
    }

    @Test
    fun mathSolver_titleCleaner_andDownloadFilenameFormattingWorkAccurately() {
        val solved = MathExpressionSolver.solveAllLines("Cost = 45 * 12 =\nTotal: 100 + 25 =")
        assertTrue(solved.contains("45 * 12 = 540"))
        assertTrue(solved.contains("100 + 25 = 125"))

        val cleanedTitle = SmartTitleCleaner.clean("(Movies4u.Foo).Avengers.Endgame.2019.1080p.10Bit.HEVC.WEB-DL.mkv")
        assertEquals("Avengers Endgame", cleanedTitle)

        val fileBase = MediaDownloadWorker.formatExportFilenameBase(
            base = "My Tutorial Video",
            channelName = "Marques Brownlee",
            restrictFilenames = false,
            template = FilenameTemplatePref.ARTIST_TITLE
        )
        assertEquals("Marques Brownlee - My Tutorial Video", fileBase)
    }

    @Test
    fun officeDocumentEngine_pptxEmitsNonOverlapping16x9SlideBounds() {
        val slides = listOf(
            SlideModel("Quarterly Review", listOf("Line one", "Line two"))
        )
        val pptxBytes = OfficeDocumentEngine.writePptxBytes(slides, PptThemePreset.IVORY)
        var presXml = ""
        var slide1Xml = ""
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(pptxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "ppt/presentation.xml") presXml = zis.bufferedReader().readText()
                if (entry.name == "ppt/slides/slide1.xml") slide1Xml = zis.bufferedReader().readText()
                entry = zis.nextEntry
            }
        }
        assertTrue(presXml.contains("""cx="12192000" cy="6858000""""))
        assertTrue(slide1Xml.contains("<p:grpSpPr><a:xfrm>"))
        assertTrue(slide1Xml.contains("""<a:off x="457200" y="457200"/><a:ext cx="11277600" cy="1143000"/>"""))
        assertTrue(slide1Xml.contains("""<a:off x="457200" y="1828800"/><a:ext cx="11277600" cy="4343400"/>"""))
        assertTrue(slide1Xml.contains("""<a:buChar char="•"/>"""))
    }

    @Test
    fun pdfToolsEngine_mergeAdjacentTextBoxesGroupsNearbyLines() {
        val raw = listOf(
            com.tanmaydatta.onecraft.docs.PdfTextBlockBox("0", 0, "Header line 1", 0.10f, 0.10f, 0.50f, 0.13f),
            com.tanmaydatta.onecraft.docs.PdfTextBlockBox("1", 0, "Header line 2", 0.10f, 0.14f, 0.52f, 0.17f),
            com.tanmaydatta.onecraft.docs.PdfTextBlockBox("2", 0, "Footer block", 0.10f, 0.78f, 0.45f, 0.81f)
        )
        val merged = com.tanmaydatta.onecraft.docs.PdfToolsEngine.mergeAdjacentTextBoxes(raw, 0)
        assertEquals(2, merged.size)
        assertEquals("Header line 1\nHeader line 2", merged[0].text)
        assertEquals("Footer block", merged[1].text)
    }
}
