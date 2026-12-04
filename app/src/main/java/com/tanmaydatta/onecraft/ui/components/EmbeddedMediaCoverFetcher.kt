package com.tanmaydatta.onecraft.ui.components

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import okio.Buffer
import java.io.File

/**
 * Custom Coil 2 Fetcher that extracts embedded cover artwork (`APIC` / MP4 `covr` / Matroska attachment)
 * from local media containers (.mp4, .mkv, .m4a, .opus, .mp3, .flac, .webm) via MediaMetadataRetriever.
 * Returns null when no embedded cover exists so Coil seamlessly falls through to VideoFrameDecoder.
 */
class EmbeddedMediaCoverFetcher(
    private val context: Context,
    private val uri: Uri
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val embeddedBytes = extractEmbeddedPicture(context, uri) ?: return null
        if (embeddedBytes.size < 64) return null
        val buffer = Buffer().write(embeddedBytes)
        return SourceResult(
            source = ImageSource(source = buffer, context = context),
            mimeType = detectImageMime(embeddedBytes),
            dataSource = DataSource.DISK
        )
    }

    class Factory : Fetcher.Factory<Any> {
        override fun create(data: Any, options: Options, imageLoader: ImageLoader): Fetcher? {
            val uri: Uri = when (data) {
                is Uri -> data
                is File -> Uri.fromFile(data)
                is String -> {
                    val trimmed = data.trim()
                    if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                        return null
                    }
                    runCatching {
                        if (trimmed.startsWith("/")) Uri.fromFile(File(trimmed)) else Uri.parse(trimmed)
                    }.getOrNull() ?: return null
                }
                else -> return null
            }

            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme != "file" && scheme != "content") return null

            val candidateText = uri.toString().lowercase()
            val isMediaContainer = SUPPORTED_EXTENSIONS.any { ext -> candidateText.endsWith(ext) } ||
                (scheme == "content" && (
                    candidateText.contains("/video/") ||
                        candidateText.contains("/audio/") ||
                        candidateText.contains("media")
                    ))

            if (!isMediaContainer) return null

            // Only claim the fetch when embedded artwork actually exists; otherwise return null
            // so Coil proceeds directly to VideoFrameDecoder without a fetch failure.
            if (!hasEmbeddedPictureQuickCheck(options.context, uri)) return null
            return EmbeddedMediaCoverFetcher(options.context, uri)
        }
    }

    companion object {
        private val SUPPORTED_EXTENSIONS = listOf(".mp4", ".m4v", ".mkv", ".m4a", ".opus", ".mp3", ".flac", ".ogg", ".webm")

        private fun hasEmbeddedPictureQuickCheck(context: Context, uri: Uri): Boolean {
            return extractEmbeddedPicture(context, uri) != null
        }

        private fun extractEmbeddedPicture(context: Context, uri: Uri): ByteArray? {
            val retriever = MediaMetadataRetriever()
            return try {
                if (uri.scheme.equals("file", ignoreCase = true)) {
                    val path = uri.path ?: return null
                    val file = File(path)
                    if (!file.exists() || file.length() < 512L) return null
                    retriever.setDataSource(path)
                } else {
                    retriever.setDataSource(context, uri)
                }
                retriever.embeddedPicture?.takeIf { it.size >= 64 }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

        private fun detectImageMime(bytes: ByteArray): String {
            if (bytes.size >= 4 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte()
            ) {
                return "image/png"
            }
            if (bytes.size >= 12 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
            ) {
                return "image/webp"
            }
            return "image/jpeg"
        }
    }
}
