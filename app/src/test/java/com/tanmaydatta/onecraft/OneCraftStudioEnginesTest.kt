package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.ui.screens.buildChaptersForVideo
import com.tanmaydatta.onecraft.ui.studio.GridCraftEngine
import com.tanmaydatta.onecraft.ui.studio.WordCraftFormatAction
import com.tanmaydatta.onecraft.ui.studio.WordCraftMarkdownHelper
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

        // Columns B (1), C (2), and D (3) all evaluate to numeric values and must auto-detect for charts
        val numericCols = GridCraftEngine.detectNumericColumns(rows, numericMap)
        assertEquals(listOf(1, 2, 3), numericCols)
    }

    @Test
    fun wordCraftMarkdownHelper_italicNeverEmitsHeadingPrefix() {
        val (wrappedItalic, cursor1) = WordCraftMarkdownHelper.applyAction(
            text = "Hello world",
            selectionStart = 6,
            selectionEnd = 11,
            action = WordCraftFormatAction.ITALIC
        )
        assertEquals("Hello *world*", wrappedItalic)
        assertFalse("Italic must never emit '##'", wrappedItalic.contains("##"))
        assertEquals(13, cursor1)

        val (placeholderItalic, _) = WordCraftMarkdownHelper.applyAction(
            text = "Note: ",
            selectionStart = 6,
            selectionEnd = 6,
            action = WordCraftFormatAction.ITALIC
        )
        assertEquals("Note: *italic text*", placeholderItalic)
        assertFalse(placeholderItalic.contains("##"))

        val (boldText, _) = WordCraftMarkdownHelper.applyAction(
            text = "OneCraft",
            selectionStart = 0,
            selectionEnd = 8,
            action = WordCraftFormatAction.BOLD
        )
        assertEquals("**OneCraft**", boldText)

        assertEquals("[01:05.25]", WordCraftMarkdownHelper.formatLrcTimestamp(65_250L))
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
