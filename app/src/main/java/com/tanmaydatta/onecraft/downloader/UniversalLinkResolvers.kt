/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Account-free Spotify link/name resolver, Instagram Carousel extractor, and Seal-grade yt-dlp format inspector.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.downloader

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@Immutable
data class StreamFormatOption(
    val formatId: String,
    val ext: String,
    val codecLabel: String,
    val resolutionLabel: String,
    val fps: Int,
    val bitrateKbps: Int,
    val fileSizeBytes: Long,
    val isAudioOnly: Boolean,
    val isVideoOnly: Boolean,
    val language: String? = null,
    val note: String? = null
)

@Immutable
data class InspectedMediaFormats(
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val subtitleLanguages: Map<String, String>,
    val suggestedVideoId: String?,
    val suggestedAudioId: String?,
    val suggestedSummary: String,
    val audioFormats: List<StreamFormatOption>,
    val videoOnlyFormats: List<StreamFormatOption>,
    val combinedFormats: List<StreamFormatOption>
)

@Immutable
data class SpotifyResolvedTrack(
    val sourceUrl: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val previewAudioUrl: String?,
    val searchFallbackUrl: String
)

@Immutable
data class InstagramCarouselEntry(
    val id: String,
    val index: Int,
    val title: String,
    val url: String,
    val thumbnailUrl: String?,
    val isVideo: Boolean
)

object UniversalLinkResolvers {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun isSpotifyUrl(input: String): Boolean {
        val lower = input.trim().lowercase()
        return lower.contains("open.spotify.com/") || lower.startsWith("spotify:")
    }

    fun isInstagramUrl(input: String): Boolean {
        val lower = input.trim().lowercase()
        return lower.contains("instagram.com/reel/") ||
            lower.contains("instagram.com/p/") ||
            lower.contains("instagram.com/tv/")
    }

    fun isPlainSongSearchQuery(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.isNotBlank() &&
            !trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("spotify:", ignoreCase = true) &&
            !trimmed.startsWith("ytsearch", ignoreCase = true)
    }

    /**
     * 100% Account-Free Spotify metadata & 30-second public preview resolver.
     * Uses public Spotify oEmbed + embed HTML page (zero login, zero OAuth, zero API keys).
     */
    suspend fun resolveSpotifyPublic(rawUrl: String): Result<SpotifyResolvedTrack> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = rawUrl.trim().substringBefore("?")
            val oembedUrl = "https://open.spotify.com/oembed?url=${java.net.URLEncoder.encode(cleanUrl, "UTF-8")}"
            var title = "Spotify Track"
            var artist = "Spotify"
            var artworkUrl: String? = null
            var previewUrl: String? = null

            runCatching {
                val req = Request.Builder()
                    .url(oembedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        title = json.optString("title", title).ifBlank { title }
                        artworkUrl = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    }
                }
            }

            // Try public Spotify embed HTML to extract artist & 30-second MP3 preview URL
            val embedUrl = cleanUrl.replace("open.spotify.com/", "open.spotify.com/embed/")
            runCatching {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty()
                        val previewMatch = Regex("""https://p\.scdn\.co/mp3-preview/[A-Za-z0-9_-]+(?:\?[^"'\\<]+)?""")
                            .find(html)
                        if (previewMatch != null) {
                            previewUrl = previewMatch.value.replace("\\u0026", "&")
                        }
                        val artistMatch = Regex(""""subtitle"\s*:\s*"([^"]{1,80})"""").find(html)
                        if (artistMatch != null) {
                            artist = artistMatch.groupValues[1].trim()
                        }
                        if (artworkUrl.isNullOrBlank()) {
                            val imgMatch = Regex("""https://i\.scdn\.co/image/[A-Za-z0-9]+""").find(html)
                            if (imgMatch != null) artworkUrl = imgMatch.value
                        }
                    }
                }
            }

            val query = "$title $artist audio".trim()
            SpotifyResolvedTrack(
                sourceUrl = cleanUrl,
                title = title,
                artist = artist,
                artworkUrl = artworkUrl,
                previewAudioUrl = previewUrl,
                searchFallbackUrl = "ytsearch1:$query"
            )
        }
    }

    /**
     * Downloads HD thumbnail / cover art into Pictures/OneCraft/ with optional 1:1 center square crop.
     */
    suspend fun saveThumbnailToPictures(
        context: Context,
        imageUrl: String,
        title: String,
        cropSquare: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(imageUrl).build()
            val bytes = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                resp.body?.bytes() ?: error("Empty image response")
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: error("Unable to decode artwork")
            val finalBitmap = if (cropSquare && decoded.width != decoded.height) {
                val side = minOf(decoded.width, decoded.height)
                val x = (decoded.width - side) / 2
                val y = (decoded.height - side) / 2
                Bitmap.createBitmap(decoded, x, y, side, side).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { "cover" }
            val fileName = "OneCraft_${safeName}_${System.currentTimeMillis() % 100000}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/OneCraft")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create image entry in Pictures/OneCraft")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            finalBitmap.recycle()
            "Saved $fileName to Pictures/OneCraft"
        }
    }

    /**
     * Extracts Instagram public single or multi-item Carousel entries via yt-dlp --dump-single-json.
     */
    suspend fun inspectInstagramCarousel(
        context: Context,
        url: String
    ): Result<List<InstagramCarouselEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            YoutubeDL.getInstance().init(context.applicationContext)
            val request = YoutubeDLRequest(url.trim()).apply {
                addOption("--dump-single-json")
                addOption("--skip-download")
                addOption("--socket-timeout", "12")
            }
            val response = YoutubeDL.getInstance().execute(request, "ig_inspect_${System.currentTimeMillis()}")
            val raw = response.out.trim()
            val root = JSONObject(raw)
            val entries = root.optJSONArray("entries")
            val results = mutableListOf<InstagramCarouselEntry>()
            if (entries != null && entries.length() > 0) {
                for (i in 0 until entries.length()) {
                    val item = entries.optJSONObject(i) ?: continue
                    val itemUrl = item.optString("webpage_url").ifBlank { item.optString("url") }.ifBlank { url }
                    val ext = item.optString("ext").lowercase()
                    val isVideo = ext in setOf("mp4", "webm", "mov") || item.optDouble("duration", 0.0) > 0.0
                    results += InstagramCarouselEntry(
                        id = item.optString("id", "ig_$i"),
                        index = i + 1,
                        title = item.optString("title", "Carousel Item #${i + 1}").ifBlank { "Carousel Item #${i + 1}" },
                        url = itemUrl,
                        thumbnailUrl = item.optString("thumbnail").takeIf { it.isNotBlank() },
                        isVideo = isVideo
                    )
                }
            } else {
                val ext = root.optString("ext").lowercase()
                val isVideo = ext in setOf("mp4", "webm", "mov") || root.optDouble("duration", 0.0) > 0.0
                results += InstagramCarouselEntry(
                    id = root.optString("id", "ig_0"),
                    index = 1,
                    title = root.optString("title", "Instagram Media").ifBlank { "Instagram Media" },
                    url = url.trim(),
                    thumbnailUrl = root.optString("thumbnail").takeIf { it.isNotBlank() },
                    isVideo = isVideo
                )
            }
            results
        }
    }

    /**
     * Seal-style `yt-dlp --dump-single-json` granular format inspector returning all Audio,
     * Video (no audio), Combined streams, and available Subtitle languages.
     */
    suspend fun inspectFormats(
        context: Context,
        rawUrl: String
    ): Result<InspectedMediaFormats> = withContext(Dispatchers.IO) {
        runCatching {
            YoutubeDL.getInstance().init(context.applicationContext)
            val effectiveUrl = if (isPlainSongSearchQuery(rawUrl)) "ytsearch1:${rawUrl.trim()}" else rawUrl.trim()
            val request = YoutubeDLRequest(effectiveUrl).apply {
                addOption("--dump-single-json")
                addOption("--no-playlist")
                addOption("--skip-download")
                addOption("--socket-timeout", "15")
            }
            val response = YoutubeDL.getInstance().execute(request, "fmt_inspect_${System.currentTimeMillis()}")
            val rawOut = response.out.trim()
            val jsonText = rawOut.lineSequence().firstOrNull { it.trim().startsWith("{") } ?: rawOut
            var root = JSONObject(jsonText)
            val entries = root.optJSONArray("entries")
            if (entries != null && entries.length() > 0) {
                root = entries.optJSONObject(0) ?: root
            }

            val title = root.optString("title", "Untitled Media").ifBlank { "Untitled Media" }
            val uploader = root.optString("uploader")
                .ifBlank { root.optString("channel") }
                .ifBlank { "Media Source" }
            val durationSec = root.optLong("duration", 0L).coerceAtLeast(0L)
            val thumbnailUrl = root.optString("thumbnail").takeIf { it.isNotBlank() }

            // Parse subtitles + automatic_captions maps
            val subtitleMap = linkedMapOf<String, String>()
            fun collectSubMap(obj: JSONObject?, suffix: String) {
                if (obj == null) return
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val langCode = keys.next()
                    if (langCode.equals("live_chat", ignoreCase = true)) continue
                    val arr = obj.optJSONArray(langCode)
                    val friendly = arr?.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() }
                        ?: langCode.uppercase()
                    if (langCode !in subtitleMap) {
                        subtitleMap[langCode] = "$friendly$suffix"
                    }
                }
            }
            collectSubMap(root.optJSONObject("subtitles"), "")
            collectSubMap(root.optJSONObject("automatic_captions"), " (auto)")

            val formatsArr = root.optJSONArray("formats") ?: JSONArray()
            val audioList = mutableListOf<StreamFormatOption>()
            val videoOnlyList = mutableListOf<StreamFormatOption>()
            val combinedList = mutableListOf<StreamFormatOption>()

            for (i in 0 until formatsArr.length()) {
                val f = formatsArr.optJSONObject(i) ?: continue
                val id = f.optString("format_id").ifBlank { continue }
                val ext = f.optString("ext", "mp4").lowercase()
                if (ext == "mhtml" || id.startsWith("sb")) continue

                val vcodec = f.optString("vcodec", "none").lowercase()
                val acodec = f.optString("acodec", "none").lowercase()
                val hasVideo = vcodec.isNotBlank() && vcodec != "none"
                val hasAudio = acodec.isNotBlank() && acodec != "none"
                if (!hasVideo && !hasAudio) continue

                val height = f.optInt("height", 0)
                val width = f.optInt("width", 0)
                val fps = f.optDouble("fps", 0.0).toInt()
                val abr = f.optDouble("abr", 0.0).toInt()
                val vbr = f.optDouble("vbr", 0.0).toInt()
                val tbr = f.optDouble("tbr", 0.0).toInt()
                val size = f.optLong("filesize", 0L).takeIf { it > 0L }
                    ?: f.optLong("filesize_approx", 0L).coerceAtLeast(0L)
                val lang = f.optString("language").takeIf { it.isNotBlank() && it != "null" }
                val note = f.optString("format_note").takeIf { it.isNotBlank() && it != "null" }

                val option = StreamFormatOption(
                    formatId = id,
                    ext = ext,
                    codecLabel = normalizeCodecDisplay(if (hasVideo) vcodec else acodec, ext),
                    resolutionLabel = when {
                        hasVideo && height > 0 -> "${height}p${if (fps >= 48) fps.toString() else ""}"
                        hasVideo && width > 0 -> "${width}w"
                        else -> "${(abr.takeIf { it > 0 } ?: tbr).coerceAtLeast(64)} kbps"
                    },
                    fps = fps,
                    bitrateKbps = if (hasVideo) (vbr.takeIf { it > 0 } ?: tbr) else (abr.takeIf { it > 0 } ?: tbr),
                    fileSizeBytes = size,
                    isAudioOnly = !hasVideo && hasAudio,
                    isVideoOnly = hasVideo && !hasAudio,
                    language = lang,
                    note = note
                )

                when {
                    option.isAudioOnly -> audioList += option
                    option.isVideoOnly -> videoOnlyList += option
                    else -> combinedList += option
                }
            }

            val sortedAudio = audioList
                .sortedWith(
                    compareByDescending<StreamFormatOption> { it.ext == "m4a" || it.codecLabel == "AAC" }
                        .thenByDescending { it.bitrateKbps }
                )
                .distinctBy { "${it.ext}_${it.bitrateKbps}_${it.language}" }
                .take(12)
            val sortedVideo = videoOnlyList
                .sortedWith(
                    compareByDescending<StreamFormatOption> {
                        it.resolutionLabel.substringBefore("p").toIntOrNull() ?: 0
                    }.thenByDescending { it.ext == "mp4" }
                        .thenByDescending { it.fps }
                        .thenByDescending { it.bitrateKbps }
                )
                .distinctBy { "${it.resolutionLabel}_${it.codecLabel}_${it.ext}" }
                .take(16)

            // Prefer highest-resolution MP4 video + highest-bitrate M4A/AAC audio for Best Quality Merge
            val bestVideo = sortedVideo.firstOrNull { it.ext == "mp4" } ?: sortedVideo.firstOrNull()
            val bestAudio = sortedAudio.firstOrNull { it.ext == "m4a" || it.codecLabel == "AAC" }
                ?: sortedAudio.firstOrNull()
            val suggestedSummary = buildString {
                if (bestVideo != null && bestAudio != null) {
                    append("${bestVideo.resolutionLabel} ${bestVideo.ext.uppercase()} (${bestVideo.codecLabel}) + ${bestAudio.ext.uppercase()} ${bestAudio.codecLabel} (${bestAudio.resolutionLabel})")
                } else if (combinedList.isNotEmpty()) {
                    val c = combinedList.last()
                    append("${c.resolutionLabel} ${c.codecLabel} (${c.ext.uppercase()})")
                } else {
                    append("Best available stream (Auto)")
                }
            }
            val safeTitle = OneCraftCoreBridge.sanitizeFilename(title).ifBlank { title }

            InspectedMediaFormats(
                sourceUrl = effectiveUrl,
                title = safeTitle,
                uploader = uploader,
                durationSec = durationSec,
                thumbnailUrl = thumbnailUrl,
                subtitleLanguages = subtitleMap,
                suggestedVideoId = bestVideo?.formatId,
                suggestedAudioId = bestAudio?.formatId,
                suggestedSummary = suggestedSummary,
                audioFormats = sortedAudio,
                videoOnlyFormats = sortedVideo,
                combinedFormats = combinedList.take(8)
            )
        }
    }

    private fun normalizeCodecDisplay(raw: String, ext: String): String {
        val c = raw.lowercase()
        return when {
            c.startsWith("av01") || c.contains("av1") -> "AV1"
            c.startsWith("vp09") || c.startsWith("vp9") -> "VP9"
            c.startsWith("hev1") || c.startsWith("hvc1") || c.contains("hevc") -> "HEVC"
            c.startsWith("avc1") || c.contains("h264") -> "H.264"
            c.contains("opus") -> "OPUS"
            c.startsWith("mp4a") || c.contains("aac") -> "AAC"
            c.contains("flac") -> "FLAC"
            c.contains("mp3") -> "MP3"
            else -> ext.uppercase()
        }
    }
}
