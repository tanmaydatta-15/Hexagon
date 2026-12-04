package com.tanmaydatta.onecraft.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_records")
data class TrackRecordEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uriString: String,
    val artworkResId: Int? = null,
    val artworkUriString: String? = null,
    val mediaType: String = "AUDIO",
    val source: String = "CURATED",
    val moodTag: String = "Feel good",
    val playCount: Int = 0,
    val isLiked: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
    val mimeType: String = "audio/wav",
    val sizeBytes: Long = 0L,
    val albumArtist: String = "",
    val composer: String = "",
    val genre: String = "",
    val lyricist: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val year: String = "",
    val comment: String = "",
    val embeddedLyrics: String = "",
    val dateModified: Long = 0L,
    val folderPath: String = ""
)

@Entity(tableName = "artist_artwork")
data class ArtistArtworkEntity(
    @PrimaryKey val artistKey: String,
    val artistName: String,
    val localFilePath: String? = null,
    val source: String = "DEEZER",
    val lastAttemptMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val coverResId: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversion_jobs")
data class ConversionJobEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val detailLabel: String,
    val progress: Float,
    val status: String,
    val inputUriString: String? = null,
    val outputUriString: String? = null,
    val sizeBeforeBytes: Long = 0L,
    val sizeAfterBytes: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "smart_metadata_cache")
data class SmartMetadataCacheEntity(
    @PrimaryKey val cacheKey: String,
    val cleanedQuery: String,
    val matchedTitle: String,
    val description: String = "",
    val extract: String = "",
    val posterUrl: String? = null,
    val originalImageUrl: String? = null,
    val channelAvatarUrl: String? = null,
    val pageUrl: String? = null,
    val localPosterPath: String? = null,
    val source: String = "WIKIPEDIA",
    val fetchedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "document_records")
data class DocumentRecordEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val extension: String,
    val category: String, // PDF, WORD, EXCEL, PPT, TXT, OTHER
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val modifiedAtMs: Long = System.currentTimeMillis(),
    val parentFolder: String = "OneCraft",
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMs: Long = 0L,
    val lastOpenedAtMs: Long = 0L
)

@Entity(tableName = "note_notebooks")
data class NoteNotebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val colorHex: Long = 0xFF7C3AED,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "note_sections")
data class NoteSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notebookId: Long,
    val title: String,
    val colorHex: Long = 0xFF2563EB,
    val isLocked: Boolean = false,
    val pinHash: String = "",
    val sortOrder: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "note_pages")
data class NotePageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sectionId: Long,
    val title: String,
    val contentMarkdown: String = "",
    val tagsCsv: String = "", // e.g., "TODO,IMPORTANT,QUESTION,DEFINITION"
    val inkStrokesJson: String = "",
    val voiceMemoPathsJson: String = "",
    val imageUrisJson: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "note_stickies")
data class NoteStickyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val colorHex: Long = 0xFFFFF3C4,
    val updatedAtMs: Long = System.currentTimeMillis()
)


