package com.tanmaydatta.onecraft.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackRecordEntity::class,
        ArtistArtworkEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ConversionJobEntity::class,
        SmartMetadataCacheEntity::class,
        DocumentRecordEntity::class,
        NoteNotebookEntity::class,
        NoteSectionEntity::class,
        NotePageEntity::class,
        NoteStickyEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class OneCraftDatabase : RoomDatabase() {
    abstract fun oneCraftDao(): OneCraftDao

    companion object {
        @Volatile
        private var INSTANCE: OneCraftDatabase? = null

        fun getInstance(context: Context): OneCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OneCraftDatabase::class.java,
                    "onecraft.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
