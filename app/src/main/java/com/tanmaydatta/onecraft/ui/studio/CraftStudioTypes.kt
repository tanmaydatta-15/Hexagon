/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Shared ArtCraft workbench types & zero-permission MediaStore export helpers.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

enum class CraftStudioTool(
    val title: String,
    val subtitle: String,
    val routeKey: String
) {
    FILM_CAP_CRAFT("FilmCraft & CapCraft", "Multi-track Video NLE • AV1 / HEVC / H.264", "studio_film_cap"),
    LIGHT_CRAFT("LightCraft Photo", "8-Slider Non-Destructive • AVIF / JXL / WebP", "studio_light"),
    PRO_TOON_CRAFT("ProCraft & ToonCraft", "Layer Paint Canvas & Onion-Skin Animation", "studio_pro_toon"),
    PDF_CRAFT("PdfCraft Reader", "Native PDF Viewer, Pen, Signer & Merge/Split", "studio_pdf"),
    WORD_CRAFT("WordCraft Writer", "Markdown & Rich Writer • Export .md / .pdf", "studio_word"),
    GRID_CRAFT("GridCraft Sheet", "CSV / XLSX Spreadsheet & Formula Engine", "studio_grid"),
    VOICE_FORGE("Audio Forge Voice", "Live Waveform Recorder & Clip Trimmer", "studio_voice")
}

object OneCraftStorageExporter {

    fun saveBytesToPictures(
        context: Context,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_PICTURES}/OneCraft",
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "OneCraft"),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> os.write(bytes) }

    fun saveFileToMovies(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String = "video/mp4"
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_MOVIES}/OneCraft",
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "OneCraft"),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> FileInputStream(sourceFile).use { it.copyTo(os) } }

    fun saveFileToMusic(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_MUSIC}/OneCraft",
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "OneCraft"),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> FileInputStream(sourceFile).use { it.copyTo(os) } }

    fun saveBytesToDocuments(
        context: Context,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/OneCraft")
            }
            val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                return@runCatching uri
            }
        }
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "OneCraft").apply { mkdirs() }
        val out = File(dir, displayName)
        out.writeBytes(bytes)
        Uri.fromFile(out)
    }

    private fun saveToMediaStore(
        context: Context,
        collection: Uri,
        relativePath: String,
        fallbackDir: File,
        displayName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Result<Uri> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(collection, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use(writer)
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                return@runCatching uri
            }
        }
        fallbackDir.mkdirs()
        val outFile = File(fallbackDir, displayName)
        outFile.outputStream().use(writer)
        Uri.fromFile(outFile)
    }
}
