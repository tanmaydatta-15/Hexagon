package com.tanmaydatta.hexagon.data.local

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
        ConversionJobEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class HexagonDatabase : RoomDatabase() {
    abstract fun hexagonDao(): HexagonDao

    companion object {
        @Volatile
        private var INSTANCE: HexagonDatabase? = null

        fun getInstance(context: Context): HexagonDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HexagonDatabase::class.java,
                    "hexagon.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
