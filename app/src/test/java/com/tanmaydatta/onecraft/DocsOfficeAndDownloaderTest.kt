package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.OfflineTemplatesCatalog
import com.tanmaydatta.onecraft.docs.SlideModel
import com.tanmaydatta.onecraft.docs.TemplateCategory
import com.tanmaydatta.onecraft.downloader.MediaDownloadWorker
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocsOfficeAndDownloaderTest {

    @Test
    fun mathExpressionSolver_evaluatesArithmeticLinearAndQuadratic() {
        val arith = MathExpressionSolver.solve("(15 + 5) * 3 - 10")
        assertFalse(arith.isError)
        assertEquals("50", arith.answer)

        val linear = MathExpressionSolver.solve("2x + 6 = 14")
        assertFalse(linear.isError)
        assertEquals("x = 4", linear.answer)
        assertTrue(linear.steps.size >= 3)

        val quad = MathExpressionSolver.solve("x^2 - 5x + 6 = 0")
        assertFalse(quad.isError)
        assertTrue("Expected roots 3 and 2, got ${quad.answer}", quad.answer.contains("3") && quad.answer.contains("2"))
    }

    @Test
    fun officeDocumentEngine_roundTripsDocxXlsxPptxAndCsv() {
        val docxBytes = OfficeDocumentEngine.writeDocxBytes(
            "Quarterly Report",
            "# Quarterly Report\n\n## Highlights\nRevenue increased by 24% offline."
        )
        val readDocx = OfficeDocumentEngine.readDocxBytes(docxBytes)
        assertTrue(readDocx.contains("# Quarterly Report"))
        assertTrue(readDocx.contains("Revenue increased by 24% offline."))

        val rows = listOf(
            listOf("Item", "Qty", "Total"),
            listOf("Notebook", "4", "=B2*10")
        )
        val xlsxBytes = OfficeDocumentEngine.writeXlsxBytes(rows, "Budget")
        val readRows = OfficeDocumentEngine.readSpreadsheetBytes(xlsxBytes, isXlsx = true)
        assertEquals(2, readRows.size)
        assertEquals("Notebook", readRows[1][0])
        assertEquals("4", readRows[1][1])
        assertEquals("=B2*10", readRows[1][2])

        val slides = listOf(
            SlideModel("s1", "OneCraft Deck", "Bullet one\nBullet two"),
            SlideModel("s2", "Architecture", "Pure Kotlin OOXML")
        )
        val pptxBytes = OfficeDocumentEngine.writePptxBytes(slides)
        val readSlides = OfficeDocumentEngine.readPptxBytes(pptxBytes)
        assertEquals(2, readSlides.size)
        assertEquals("OneCraft Deck", readSlides[0].title)
        assertTrue(readSlides[1].body.contains("Pure Kotlin OOXML"))

        val csv = OfficeDocumentEngine.parseCsvText("\"Name, Full\",Score\n\"Ada, Lovelace\",99")
        assertEquals("Name, Full", csv[0][0])
        assertEquals("Ada, Lovelace", csv[1][0])
        assertEquals("99", csv[1][1])
    }

    @Test
    fun smartTitleCleaner_skipsLocalPersonalRecordingsAndAllowsRealTitles() {
        assertTrue(SmartTitleCleaner.shouldSkipWikipediaLookup("Record_2026-12-04_120000"))
        assertTrue(SmartTitleCleaner.shouldSkipWikipediaLookup("Scan_0042.pdf"))
        assertTrue(SmartTitleCleaner.shouldSkipWikipediaLookup("Doc_Resume.docx"))
        assertTrue(SmartTitleCleaner.shouldSkipWikipediaLookup("VID_20260412_192210.mp4"))
        assertFalse(SmartTitleCleaner.shouldSkipWikipediaLookup("(Movies4u.Foo) Avengers Endgame 1080p WEB-DL.mkv"))
        assertFalse(SmartTitleCleaner.shouldSkipWikipediaLookup("Interstellar Official Soundtrack"))
    }

    @Test
    fun mediaDownloadWorker_formatsChannelAndTitleExportFilename() {
        assertEquals(
            "Veritasium - The Fastest Maze Solving Competition",
            MediaDownloadWorker.formatExportFilenameBase(
                base = "The Fastest Maze Solving Competition",
                channelName = "Veritasium",
                restrictFilenames = false,
                template = com.tanmaydatta.onecraft.data.local.FilenameTemplatePref.ARTIST_TITLE
            )
        )
        assertEquals(
            "Veritasium - Why Gravity is Not a Force",
            MediaDownloadWorker.formatExportFilenameBase(
                base = "Veritasium - Why Gravity is Not a Force",
                channelName = "Veritasium",
                restrictFilenames = false,
                template = com.tanmaydatta.onecraft.data.local.FilenameTemplatePref.ARTIST_TITLE
            )
        )
        assertEquals(
            "Solo Title",
            MediaDownloadWorker.formatExportFilenameBase(
                base = "Solo Title",
                channelName = null,
                restrictFilenames = false,
                template = com.tanmaydatta.onecraft.data.local.FilenameTemplatePref.ARTIST_TITLE
            )
        )
    }

    @Test
    fun offlineTemplatesAndClassifier_coverAllCategories() {
        TemplateCategory.entries.forEach { cat ->
            val list = OfflineTemplatesCatalog.byCategory(cat)
            assertTrue("Category $cat should have offline templates", list.isNotEmpty())
            assertTrue(list.all { it.starterMarkdown.isNotBlank() })
        }
        assertEquals(DocCategory.PDF.key, DocumentRepository.classifyExtension("pdf"))
        assertEquals(DocCategory.WORD.key, DocumentRepository.classifyExtension("docx"))
        assertEquals(DocCategory.EXCEL.key, DocumentRepository.classifyExtension("xlsx"))
        assertEquals(DocCategory.PPT.key, DocumentRepository.classifyExtension("pptx"))
        assertEquals(DocCategory.TXT.key, DocumentRepository.classifyExtension("txt"))
    }
}
