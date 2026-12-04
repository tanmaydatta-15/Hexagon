package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.diagnostics.CodecCapability
import com.tanmaydatta.onecraft.diagnostics.CodecSupportLevel
import com.tanmaydatta.onecraft.diagnostics.DeviceCapabilityInspector
import com.tanmaydatta.onecraft.diagnostics.FiletypeCategory
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.metadata.WikipediaJsonParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartMetadataAndDiagnosticsTest {

    @Test
    fun smartTitleCleaner_stripsReleaseTagsSitePrefixesAndExtensions() {
        assertEquals(
            "Avengers Endgame",
            SmartTitleCleaner.clean("(Movies4u.Foo).Avengers.Endgame.2019.1080p.10Bit.HEVC.Dual.Audio.ESub.mkv")
        )
        assertEquals(
            "Doraemon New Nobita",
            SmartTitleCleaner.clean("M42 - Doraemon New Nobita 720p Hindi WEB-DL.mkv")
        )
        assertEquals(
            "Interstellar",
            SmartTitleCleaner.clean("[Vegamovies.NL] Interstellar (2014) 2160p 4K BluRay HDR10 x265.mp4")
        )
        assertEquals(
            "Spider-Man No Way Home",
            SmartTitleCleaner.clean("Spider-Man_No_Way_Home_1080p_HDRip_Dual_Audio_English_Hindi.mkv")
        )
    }

    @Test
    fun wikipediaJsonParser_parsesSearchAndSummaryResponses() {
        val searchJson = """
            {
              "query": {
                "search": [
                  { "title": "Avengers: Endgame", "pageid": 57282904 }
                ]
              }
            }
        """.trimIndent()
        assertEquals("Avengers: Endgame", WikipediaJsonParser.parseTopSearchTitle(searchJson))

        val summaryJson = """
            {
              "title": "Avengers: Endgame",
              "description": "2019 superhero film produced by Marvel Studios",
              "extract": "Avengers: Endgame is a 2019 American superhero film based on the Marvel Comics superhero team the Avengers.",
              "thumbnail": { "source": "https://upload.wikimedia.org/thumb/endgame.jpg" },
              "originalimage": { "source": "https://upload.wikimedia.org/orig/endgame.jpg" },
              "content_urls": {
                "desktop": { "page": "https://en.wikipedia.org/wiki/Avengers:_Endgame" }
              }
            }
        """.trimIndent()
        val parsed = WikipediaJsonParser.parsePageSummary(summaryJson)
        assertNotNull(parsed)
        assertEquals("Avengers: Endgame", parsed!!.title)
        assertEquals("2019 superhero film produced by Marvel Studios", parsed.description)
        assertTrue(parsed.extract.contains("Marvel Comics"))
        assertEquals("https://upload.wikimedia.org/thumb/endgame.jpg", parsed.thumbnailUrl)
        assertEquals("https://upload.wikimedia.org/orig/endgame.jpg", parsed.originalImageUrl)
        assertEquals("https://en.wikipedia.org/wiki/Avengers:_Endgame", parsed.pageUrl)
    }

    @Test
    fun ffmpegMuxArgs_embedsThumbnailForMp4AndMkv() {
        val tempThumb = File.createTempFile("onecraft_thumb_", ".jpg").apply {
            writeBytes(ByteArray(512) { 1 })
            deleteOnExit()
        }
        val video = File("/tmp/video.mp4")
        val audio = File("/tmp/audio.m4a")
        val mp4Out = File("/tmp/out.mp4")
        val mkvOut = File("/tmp/out.mkv")

        val mp4Args = FfmpegKitEngine.buildMuxArgs(
            videoFile = video,
            audioFile = audio,
            outputFile = mp4Out,
            container = VideoContainerOption.MP4,
            thumbnailFile = tempThumb
        )
        assertTrue("MP4 mux should map attached_pic", mp4Args.contains("attached_pic"))
        assertTrue("MP4 mux should include thumbnail input", mp4Args.contains(tempThumb.absolutePath))

        val mkvArgs = FfmpegKitEngine.buildMuxArgs(
            videoFile = video,
            audioFile = audio,
            outputFile = mkvOut,
            container = VideoContainerOption.MKV,
            thumbnailFile = tempThumb
        )
        assertTrue("MKV mux should use -attach for cover.jpg", mkvArgs.contains("-attach"))
        assertTrue("MKV mux should tag mimetype=image/jpeg", mkvArgs.contains("mimetype=image/jpeg"))
    }

    @Test
    fun deviceCapabilityInspector_buildsLiveFiletypeCompatibilityMatrix() {
        val mockCodecs = listOf(
            CodecCapability("AV1", "AV1", "video/av01", false, CodecSupportLevel.SOFTWARE_ONLY, CodecSupportLevel.UNAVAILABLE),
            CodecCapability("HEVC", "HEVC", "video/hevc", false, CodecSupportLevel.HARDWARE, CodecSupportLevel.HARDWARE),
            CodecCapability("H.264", "H.264", "video/avc", false, CodecSupportLevel.HARDWARE, CodecSupportLevel.HARDWARE),
            CodecCapability("VP9", "VP9", "video/x-vnd.on2.vp9", false, CodecSupportLevel.HARDWARE, CodecSupportLevel.SOFTWARE_ONLY),
            CodecCapability("Opus", "OPUS", "audio/opus", true, CodecSupportLevel.SOFTWARE_ONLY, CodecSupportLevel.SOFTWARE_ONLY),
            CodecCapability("AAC", "AAC", "audio/mp4a-latm", true, CodecSupportLevel.HARDWARE, CodecSupportLevel.HARDWARE),
            CodecCapability("FLAC", "FLAC", "audio/flac", true, CodecSupportLevel.SOFTWARE_ONLY, CodecSupportLevel.SOFTWARE_ONLY),
            CodecCapability("MP3", "MP3", "audio/mpeg", true, CodecSupportLevel.SOFTWARE_ONLY, CodecSupportLevel.SOFTWARE_ONLY)
        )

        val matrix = DeviceCapabilityInspector.buildFiletypeMatrix(
            codecs = mockCodecs,
            sdkInt = 34,
            media3NextLibAvailable = true,
            ffmpegAvailable = true
        )
        assertTrue(matrix.any { it.extension == ".MP4" && it.decodeSupport == CodecSupportLevel.HARDWARE && it.encodeSupport == CodecSupportLevel.HARDWARE })
        assertTrue(matrix.any { it.extension == ".MKV" && it.decodeSupport == CodecSupportLevel.HARDWARE })
        assertTrue(matrix.any { it.extension == ".WEBM" && it.decodeSupport == CodecSupportLevel.HARDWARE })
        assertTrue(matrix.any { it.extension == ".AVIF" && it.category == FiletypeCategory.IMAGE })
        assertTrue(matrix.any { it.extension == ".FLAC" && it.category == FiletypeCategory.AUDIO })
        assertEquals("20 Mbps max", DeviceCapabilityInspector.formatBitrateRange(20_000_000))
        assertEquals("320 kbps max", DeviceCapabilityInspector.formatBitrateRange(320_000))
    }
}
