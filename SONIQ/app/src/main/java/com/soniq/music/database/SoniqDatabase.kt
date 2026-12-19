package com.soniq.music.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.soniq.music.database.dao.EqPresetDao
import com.soniq.music.database.dao.FavoriteDao
import com.soniq.music.database.dao.FolderDao
import com.soniq.music.database.dao.HistoryDao
import com.soniq.music.database.dao.LyricsDao
import com.soniq.music.database.dao.MetadataOverrideDao
import com.soniq.music.database.dao.PlaylistDao
import com.soniq.music.database.dao.SearchHistoryDao
import com.soniq.music.database.dao.TrackDao
import com.soniq.music.database.entity.CustomEqPresetEntity
import com.soniq.music.database.entity.ExcludedFolderEntity
import com.soniq.music.database.entity.FavoriteEntity
import com.soniq.music.database.entity.LyricsEntity
import com.soniq.music.database.entity.MetadataOverrideEntity
import com.soniq.music.database.entity.PlaybackHistoryEntity
import com.soniq.music.database.entity.PlaylistEntity
import com.soniq.music.database.entity.PlaylistTrackCrossRef
import com.soniq.music.database.entity.SearchHistoryEntity
import com.soniq.music.database.entity.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        FavoriteEntity::class,
        PlaybackHistoryEntity::class,
        SearchHistoryEntity::class,
        LyricsEntity::class,
        CustomEqPresetEntity::class,
        ExcludedFolderEntity::class,
        MetadataOverrideEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SoniqDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun eqPresetDao(): EqPresetDao
    abstract fun folderDao(): FolderDao
    abstract fun metadataOverrideDao(): MetadataOverrideDao

    companion object {
        const val DATABASE_NAME = "soniq_music.db"

        /**
         * Example migration anchor preserved for seamless forward upgrades.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_tracks_artist ON tracks(artist)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_tracks_album ON tracks(album)")
                }
            }
        )
    }
}
