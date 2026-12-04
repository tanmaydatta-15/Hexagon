package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.NoteNotebookEntity
import com.tanmaydatta.onecraft.data.local.NotePageEntity
import com.tanmaydatta.onecraft.data.local.NoteSectionEntity
import com.tanmaydatta.onecraft.data.local.NoteStickyEntity
import com.tanmaydatta.onecraft.data.local.OneCraftDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

enum class DocCategory(val key: String, val label: String, val shortBadge: String) {
    ALL("ALL", "All Files", "ALL"),
    PDF("PDF", "PDF", "PDF"),
    WORD("WORD", "Word", "W"),
    EXCEL("EXCEL", "Excel", "X"),
    PPT("PPT", "PPT", "P"),
    TXT("TXT", "TXT", "T"),
    DIRECTORIES("DIRECTORIES", "Directories", "DIR"),
    FAVORITES("FAVORITES", "Favorites", "★"),
    RECYCLE_BIN("RECYCLE_BIN", "Recycle Bin", "BIN")
}

data class DocumentFolderSummary(
    val folderName: String,
    val fileCount: Int,
    val totalSizeBytes: Long
)

class DocumentRepository(
    private val context: Context,
    private val dao: OneCraftDao
) {
    companion object {
        const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

        fun classifyExtension(extension: String): String = when (extension.lowercase().trimStart('.')) {
            "pdf" -> DocCategory.PDF.key
            "docx", "doc", "rtf", "md", "markdown" -> DocCategory.WORD.key
            "xlsx", "xls", "csv", "tsv" -> DocCategory.EXCEL.key
            "pptx", "ppt" -> DocCategory.PPT.key
            "txt", "log", "json", "xml", "lrc" -> DocCategory.TXT.key
            else -> "OTHER"
        }

        fun mimeForExtension(extension: String): String = when (extension.lowercase().trimStart('.')) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "xls" -> "application/vnd.ms-excel"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "ppt" -> "application/vnd.ms-powerpoint"
            "csv" -> "text/csv"
            "md", "markdown" -> "text/markdown"
            "rtf" -> "application/rtf"
            "txt" -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    val activeDocuments: Flow<List<DocumentRecordEntity>> = dao.observeActiveDocuments()
    val trashedDocuments: Flow<List<DocumentRecordEntity>> = dao.observeTrashedDocuments()

    val notebooks: Flow<List<NoteNotebookEntity>> = dao.observeNotebooks()
    val sections: Flow<List<NoteSectionEntity>> = dao.observeAllSections()
    val notePages: Flow<List<NotePageEntity>> = dao.observeAllNotePages()
    val stickyNotes: Flow<List<NoteStickyEntity>> = dao.observeStickyNotes()

    suspend fun scanLocalDocuments(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.purgeExpiredTrash(now - THIRTY_DAYS_MS)

        val existingMap = dao.getAllDocumentsSnapshot().associateBy { it.uriString }
        val discovered = LinkedHashMap<String, DocumentRecordEntity>()
        val supportedExts = setOf("pdf", "docx", "doc", "rtf", "md", "xlsx", "xls", "csv", "pptx", "ppt", "txt")

        // 1. Scan app-owned & OneCraft Documents directories
        val dirsToScan = listOfNotNull(
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "OneCraft"),
            File(context.filesDir, "documents"),
            runCatching {
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "OneCraft")
            }.getOrNull(),
            runCatching {
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "OneCraft")
            }.getOrNull()
        )
        dirsToScan.forEach { dir ->
            if (dir.exists() && dir.isDirectory) {
                dir.walkTopDown().maxDepth(3).filter { it.isFile }.forEach { file ->
                    val ext = file.extension.lowercase()
                    if (ext in supportedExts) {
                        val uriStr = Uri.fromFile(file).toString()
                        val prev = existingMap[uriStr]
                        discovered[uriStr] = DocumentRecordEntity(
                            uriString = uriStr,
                            displayName = file.name,
                            extension = ext,
                            category = classifyExtension(ext),
                            mimeType = mimeForExtension(ext),
                            sizeBytes = file.length(),
                            modifiedAtMs = file.lastModified().takeIf { it > 0L } ?: now,
                            parentFolder = file.parentFile?.name ?: "OneCraft",
                            isFavorite = prev?.isFavorite ?: false,
                            isTrashed = prev?.isTrashed ?: false,
                            trashedAtMs = prev?.trashedAtMs ?: 0L,
                            lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                        )
                    }
                }
            }
        }

        // 2. Scan MediaStore.Files for Documents / Downloads (scoped storage compliant)
        runCatching {
            val uri = MediaStore.Files.getContentUri("external")
            val projection = buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                add(MediaStore.Files.FileColumns.SIZE)
                add(MediaStore.Files.FileColumns.DATE_MODIFIED)
                add(MediaStore.Files.FileColumns.MIME_TYPE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                }
            }.toTypedArray()

            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val relIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                } else -1

                var scanned = 0
                while (cursor.moveToNext() && scanned < 400) {
                    val name = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: continue
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext !in supportedExts) continue
                    val id = cursor.getLong(idIdx)
                    val contentUri = Uri.withAppendedPath(uri, id.toString()).toString()
                    val size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    val modSec = cursor.getLong(modIdx)
                    val modMs = if (modSec > 10_000_000_000L) modSec else modSec * 1000L
                    val mime = cursor.getString(mimeIdx)?.takeIf { it.isNotBlank() } ?: mimeForExtension(ext)
                    val relPath = if (relIdx >= 0) cursor.getString(relIdx).orEmpty().trimEnd('/') else "Documents"
                    val folder = relPath.substringAfterLast('/').ifBlank { "Documents" }
                    val prev = existingMap[contentUri]
                    discovered[contentUri] = DocumentRecordEntity(
                        uriString = contentUri,
                        displayName = name,
                        extension = ext,
                        category = classifyExtension(ext),
                        mimeType = mime,
                        sizeBytes = size,
                        modifiedAtMs = modMs.takeIf { it > 0L } ?: now,
                        parentFolder = folder,
                        isFavorite = prev?.isFavorite ?: false,
                        isTrashed = prev?.isTrashed ?: false,
                        trashedAtMs = prev?.trashedAtMs ?: 0L,
                        lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                    )
                    scanned++
                }
            }
        }

        discovered.values.forEach { dao.upsertDocument(it) }
        discovered.size
    }

    suspend fun registerSavedDocument(
        uri: Uri,
        displayName: String,
        sizeBytes: Long = 0L,
        parentFolder: String = "OneCraft"
    ) = withContext(Dispatchers.IO) {
        val ext = displayName.substringAfterLast('.', "pdf").lowercase()
        val resolvedSize = if (sizeBytes > 0L) sizeBytes else queryUriSize(uri)
        val existing = dao.getDocumentByUri(uri.toString())
        dao.upsertDocument(
            DocumentRecordEntity(
                uriString = uri.toString(),
                displayName = displayName,
                extension = ext,
                category = classifyExtension(ext),
                mimeType = mimeForExtension(ext),
                sizeBytes = resolvedSize,
                modifiedAtMs = System.currentTimeMillis(),
                parentFolder = parentFolder,
                isFavorite = existing?.isFavorite ?: false,
                isTrashed = false,
                trashedAtMs = 0L,
                lastOpenedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(uriString: String, currentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.setDocumentFavorite(uriString, !currentlyFavorite)
    }

    suspend fun markOpened(uriString: String) = withContext(Dispatchers.IO) {
        dao.markDocumentOpened(uriString, System.currentTimeMillis())
    }

    suspend fun moveToRecycleBin(uriStrings: List<String>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        uriStrings.forEach { dao.moveDocumentToTrash(it, now) }
    }

    suspend fun restoreFromRecycleBin(uriStrings: List<String>) = withContext(Dispatchers.IO) {
        uriStrings.forEach { dao.restoreDocumentFromTrash(it) }
    }

    suspend fun deletePermanently(uriStrings: List<String>) = withContext(Dispatchers.IO) {
        uriStrings.forEach { uriStr ->
            runCatching {
                val uri = Uri.parse(uriStr)
                if (uri.scheme == "file") {
                    File(uri.path.orEmpty()).delete()
                } else {
                    context.contentResolver.delete(uri, null, null)
                }
            }
            dao.deleteDocumentRecord(uriStr)
        }
    }

    suspend fun ensureDefaultNoteWorkspace() = withContext(Dispatchers.IO) {
        if (dao.countNotebooks() == 0) {
            val nbId = dao.insertNotebook(
                NoteNotebookEntity(title = "Personal Notebook", colorHex = 0xFF7C3AED)
            )
            val secQuick = dao.insertSection(
                NoteSectionEntity(notebookId = nbId, title = "Quick Notes", colorHex = 0xFF2563EB, sortOrder = 0)
            )
            dao.insertSection(
                NoteSectionEntity(notebookId = nbId, title = "Study & Math", colorHex = 0xFF10B981, sortOrder = 1)
            )
            dao.upsertNotePage(
                NotePageEntity(
                    sectionId = secQuick,
                    title = "Welcome to NoteCraft",
                    contentMarkdown = "# Welcome to NoteCraft\n\nEverything stays 100% offline in Room.\n\n- [ ] Tap **Draw** to sketch with Pen or Highlighter\n- [ ] Tap **Voice** to attach an inline audio memo\n- [ ] Tap **Math** to solve equations like `2x + 6 = 14` step-by-step",
                    tagsCsv = "TODO,IMPORTANT"
                )
            )
            dao.upsertStickyNote(
                NoteStickyEntity(
                    title = "Quick Sticky",
                    body = "Jot fast reminders, checklists, or equations offline.",
                    colorHex = 0xFFFFF3C4
                )
            )
        }
    }

    suspend fun createNotebook(title: String, colorHex: Long): Long = withContext(Dispatchers.IO) {
        val id = dao.insertNotebook(NoteNotebookEntity(title = title.trim().ifBlank { "Untitled Notebook" }, colorHex = colorHex))
        dao.insertSection(NoteSectionEntity(notebookId = id, title = "General", colorHex = colorHex))
        id
    }

    suspend fun createSection(notebookId: Long, title: String, colorHex: Long): Long = withContext(Dispatchers.IO) {
        dao.insertSection(
            NoteSectionEntity(
                notebookId = notebookId,
                title = title.trim().ifBlank { "New Section" },
                colorHex = colorHex
            )
        )
    }

    suspend fun setSectionLock(sectionId: Long, locked: Boolean, pinHash: String) = withContext(Dispatchers.IO) {
        dao.updateSectionLock(sectionId, locked, pinHash)
    }

    suspend fun saveNotePage(page: NotePageEntity): Long = withContext(Dispatchers.IO) {
        dao.upsertNotePage(page.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteNotePage(pageId: Long) = withContext(Dispatchers.IO) {
        dao.deleteNotePage(pageId)
    }

    suspend fun saveStickyNote(sticky: NoteStickyEntity): Long = withContext(Dispatchers.IO) {
        dao.upsertStickyNote(sticky.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteStickyNote(stickyId: Long) = withContext(Dispatchers.IO) {
        dao.deleteStickyNote(stickyId)
    }

    private fun queryUriSize(uri: Uri): Long {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).length()
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }
}
