package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.docs.DocTextAlign
import com.tanmaydatta.onecraft.docs.OfflineTemplatesCatalog
import com.tanmaydatta.onecraft.docs.RichBlockType
import com.tanmaydatta.onecraft.docs.RichDocBlock
import com.tanmaydatta.onecraft.docs.RichDocSpan
import com.tanmaydatta.onecraft.ui.screens.buildChaptersForVideo
import com.tanmaydatta.onecraft.ui.studio.GridCraftEngine
import com.tanmaydatta.onecraft.ui.studio.WordCraftRichEditorHelper
import com.tanmaydatta.onecraft.ui.studio.parsePageRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneCraftStudioEnginesTest {

    @Test
    fun gridCraftEngine_evaluatesFormulasAndDetectsNumericColumns() {
        val rows = listOf(
            listOf("Month", "Revenue", "Bonus", "Status"),
            listOf("Jan", "100", "=B2*0.1", "=IF(B2>=100,1,0)"),
            listOf("Feb", "200", "=B3*0.1", "=IF(B3>=250,1,0)"),
            listOf("Mar", "300", "=B4*0.1", "=IF(B4>200,1,0)"),
            listOf("Total", "=SUM(B2:B4)", "=AVERAGE(C2:C4)", "=COUNT(B2:B4)")
        )
        val numericMap = GridCraftEngine.buildNumericMap(rows)

        assertEquals(600.0, numericMap["B5"] ?: -1.0, 0.001)
        assertEquals(20.0, numericMap["C5"] ?: -1.0, 0.001)
        assertEquals(3.0, numericMap["D5"] ?: -1.0, 0.001)
        assertEquals(1.0, numericMap["D2"] ?: -1.0, 0.001)
        assertEquals(0.0, numericMap["D3"] ?: -1.0, 0.001)
        assertEquals(100.0, GridCraftEngine.evaluateFormula("=MIN(B2:B4)", numericMap) ?: -1.0, 0.001)
        assertEquals(300.0, GridCraftEngine.evaluateFormula("=MAX(B2:B4)", numericMap) ?: -1.0, 0.001)

        val numericCols = GridCraftEngine.detectNumericColumns(rows, numericMap)
        assertEquals(listOf(1, 2, 3), numericCols)
    }

    @Test
    fun wordCraftRichEditorHelper_formatsWysiwygBlocksWithZeroRawMarkdown() {
        val base = WordCraftRichEditorHelper.defaultDocument()
        val firstId = base.blocks.first().id

        val styled = WordCraftRichEditorHelper.toggleStyleOnBlock(base, firstId) {
            it.copy(italic = true, underline = true, textColorHex = 0xFF2563EB)
        }
        val firstStyle = styled.blocks.first().spans.first().style
        assertTrue(firstStyle.italic)
        assertTrue(firstStyle.underline)
        assertEquals(0xFF2563EB, firstStyle.textColorHex)

        val aligned = WordCraftRichEditorHelper.setAlignment(styled, firstId, DocTextAlign.CENTER)
        assertEquals(DocTextAlign.CENTER, aligned.blocks.first().alignment)

        val checkBlock = aligned.blocks.first { it.type == RichBlockType.CHECKLIST }
        assertFalse(checkBlock.checked)
        val toggled = WordCraftRichEditorHelper.toggleChecklist(aligned, checkBlock.id)
        assertTrue(toggled.blocks.first { it.id == checkBlock.id }.checked)

        val tableInserted = WordCraftRichEditorHelper.insertBlockAfter(
            toggled,
            firstId,
            RichDocBlock(type = RichBlockType.TABLE, tableRows = listOf(listOf("A", "B"), listOf("1", "2")))
        )
        val tableId = tableInserted.blocks[1].id
        val cellUpdated = WordCraftRichEditorHelper.updateTableCell(tableInserted, tableId, 1, 1, "Updated")
        assertEquals("Updated", cellUpdated.blocks[1].tableRows[1][1])

        // Ensure zero raw Markdown prefixes (#, ##, **, - [ ]) appear in any starter template or default text
        val allPlainTexts = listOf(base.toPlainReadableText()) +
            OfflineTemplatesCatalog.allTemplates.map { it.starterDocument.toPlainReadableText() }
        allPlainTexts.forEach { text ->
            assertFalse("Raw Markdown '**' leaked: $text", text.contains("**"))
            assertFalse("Raw Markdown '- [ ]' leaked: $text", text.contains("- [ ]"))
            assertFalse("Raw Markdown '## ' leaked: $text", text.contains("## "))
        }
    }

    @Test
    fun pdfCraft_parsePageRangeHandlesSingleAndRangeSpans() {
        val pages = parsePageRange("1, 3-5, 2, 99", totalPages = 6)
        assertEquals(listOf(0, 1, 2, 3, 4), pages)
        assertTrue(parsePageRange("invalid", totalPages = 5).isEmpty())
    }

    @Test
    fun ffmpegAndVideoPlayerHelpers_normalizeCodecsAndBuildChapters() {
        assertEquals("AV1", FfmpegKitEngine.normalizeCodecBadge("video/av01"))
        assertEquals("HEVC", FfmpegKitEngine.normalizeCodecBadge("video/hevc"))
        assertEquals("H.264", FfmpegKitEngine.normalizeCodecBadge("video/avc"))
        assertEquals("OPUS", FfmpegKitEngine.normalizeCodecBadge("audio/opus"))
        assertEquals("AAC", FfmpegKitEngine.normalizeCodecBadge("audio/mp4a-latm"))

        val chapters = buildChaptersForVideo(durationMs = 240_000L)
        assertTrue("Expected at least 3 chapters for 4-minute video", chapters.size >= 3)
        assertEquals(0L, chapters.first().startMs)
        assertTrue(chapters.last().startMs < 240_000L)
    }
}
