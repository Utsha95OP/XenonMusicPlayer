package app.symfonik.music.player.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.symfonik.music.player.data.local.dao.*
import app.symfonik.music.player.data.local.entity.*

@Database(
    entities = [
        Song::class,
        Album::class,
        Artist::class,
        Genre::class,
        Playlist::class,
        PlaylistSong::class,
        QueueItemEntity::class,
        PlayHistory::class,
        LyricsEntity::class,
        ProviderEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun albumDao(): AlbumDao
    abstract fun artistDao(): ArtistDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun genreDao(): GenreDao
    abstract fun providerDao(): ProviderDao
    abstract fun queueDao(): QueueDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun playHistoryDao(): PlayHistoryDao
}
