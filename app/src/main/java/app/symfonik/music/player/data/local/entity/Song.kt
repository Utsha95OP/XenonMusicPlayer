package app.symfonik.music.player.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey val id: String, // stable id
    val title: String,
    val artist: String,
    val album: String,
    val albumId: String,
    val artistId: String,
    val genre: String?,
    val track: Int?,
    val disc: Int?,
    val year: Int?,
    val durationMs: Long,
    val path: String, // local path or remote url
    val mimeType: String?,
    val size: Long?,
    val dateAdded: Long,
    val dateModified: Long,
    val bitrate: Int?,
    val sampleRate: Int?,
    val channels: Int?,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long? = null,
    val rating: Int = 0, // 0-5
    val providerId: String = "local", // local, subsonic:id, jellyfin:id
    val providerType: String = "LOCAL",
    val remoteId: String? = null,
    val artworkUrl: String? = null,
    val lyricsEmbedded: String? = null,
    val replayGainTrack: Float? = null,
    val replayGainAlbum: Float? = null,
    val isOfflineCached: Boolean = false,
    val offlinePath: String? = null,
    val transcodingNeeded: Boolean = false
)

@Entity(tableName = "albums")
data class Album(
    @PrimaryKey val id: String,
    val name: String,
    val artist: String,
    val artistId: String,
    val year: Int?,
    val genre: String?,
    val songCount: Int,
    val durationMs: Long,
    val artworkPath: String?,
    val providerId: String = "local",
    val providerType: String = "LOCAL",
    val remoteId: String? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val playCount: Int = 0
)

@Entity(tableName = "artists")
data class Artist(
    @PrimaryKey val id: String,
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val artworkPath: String?,
    val biography: String? = null,
    val providerId: String = "local",
    val providerType: String = "LOCAL",
    val remoteId: String? = null,
    val isFavorite: Boolean = false
)

@Entity(tableName = "genres")
data class Genre(
    @PrimaryKey val id: String,
    val name: String,
    val songCount: Int = 0
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey val id: String,
    val name: String,
    val description: String? = null,
    val artworkPath: String? = null,
    val songCount: Int = 0,
    val durationMs: Long = 0,
    val dateCreated: Long = System.currentTimeMillis(),
    val dateModified: Long = System.currentTimeMillis(),
    val providerId: String = "local",
    val providerType: String = "LOCAL",
    val remoteId: String? = null,
    val isSmart: Boolean = false,
    val smartRuleJson: String? = null
)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "songId", "position"])
data class PlaylistSong(
    val playlistId: String,
    val songId: String,
    val position: Int
)

@Entity(tableName = "queue_items")
data class QueueItemEntity(
    @PrimaryKey(autoGenerate = true) val qId: Long = 0,
    val songId: String,
    val position: Int,
    val isCurrent: Boolean = false,
    val queueId: String = "default"
)

@Entity(tableName = "play_history")
data class PlayHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: String,
    val playedAt: Long = System.currentTimeMillis(),
    val durationPlayed: Long = 0
)

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val songId: String,
    val syncedLyrics: String?, // LRC format
    val plainLyrics: String?,
    val isSynced: Boolean = false,
    val source: String? = null
)

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // LOCAL, SUBSONIC, JELLYFIN, PLEX, EMBY
    val baseUrl: String?,
    val username: String?,
    val apiKey: String?,
    val password: String?, // encrypted or token
    val isEnabled: Boolean = true,
    val lastSync: Long? = null,
    val configJson: String? = null
)
