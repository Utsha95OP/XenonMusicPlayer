package app.symfonik.music.player.data.provider

import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Playlist
import app.symfonik.music.player.data.local.entity.Song
import kotlinx.coroutines.flow.Flow

interface MediaProvider {
    val config: ProviderConfig
    val type: ProviderType

    suspend fun authenticate(): MediaProviderAuthResult
    suspend fun ping(): Boolean

    // Library browsing
    suspend fun getSongs(): List<Song>
    suspend fun getAlbums(): List<Album>
    suspend fun getArtists(): List<Artist>
    suspend fun getGenres(): List<String>
    suspend fun getPlaylists(): List<Playlist>
    suspend fun getPlaylistSongs(playlistRemoteId: String): List<Song>

    // Detail
    suspend fun getAlbumDetail(remoteId: String): Album?
    suspend fun getArtistDetail(remoteId: String): Artist?

    // Stream URL with optional transcoding
    fun getStreamUrl(song: Song, maxBitrate: Int? = null, format: String? = null): String

    // Artwork
    fun getArtworkUrl(song: Song, size: Int = 512): String?
    fun getAlbumArtworkUrl(album: Album, size: Int = 512): String?

    // Search
    suspend fun search(query: String): SearchResult

    // Lyrics /Extras
    suspend fun getLyrics(song: Song): String?

    // Sync to local DB handled by repository
}

data class SearchResult(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList()
)

interface CacheableProvider {
    suspend fun downloadSong(song: Song, targetPath: String): Boolean
}
