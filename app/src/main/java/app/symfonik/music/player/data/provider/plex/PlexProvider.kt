package app.symfonik.music.player.data.provider.plex

import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Playlist
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.provider.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface PlexApi {
    @GET("library/sections")
    suspend fun getSections(@Header("X-Plex-Token") token: String): PlexSectionsResponse

    @GET("library/sections/{id}/all")
    suspend fun getAllInSection(
        @retrofit2.http.Path("id") sectionId: String,
        @Query("type") type: Int,
        @Header("X-Plex-Token") token: String,
        @Query("X-Plex-Container-Start") start: Int = 0,
        @Query("X-Plex-Container-Size") size: Int = 500
    ): PlexMediaContainerResponse
}

data class PlexSectionsResponse(val MediaContainer: PlexSectionsContainer)
data class PlexSectionsContainer(val Directory: List<PlexDirectory>)
data class PlexDirectory(val key: String, val type: String, val title: String)
data class PlexMediaContainerResponse(val MediaContainer: PlexMediaContainer)
data class PlexMediaContainer(val Metadata: List<PlexMetadata>?, val size: Int, val totalSize: Int)
data class PlexMetadata(
    val ratingKey: String,
    val title: String,
    val parentTitle: String?,
    val grandparentTitle: String?,
    val parentRatingKey: String?,
    val grandparentRatingKey: String?,
    val index: Int?,
    val parentIndex: Int?,
    val year: Int?,
    val duration: Long?,
    val thumb: String?
)

class PlexProvider(
    override val config: ProviderConfig,
    client: OkHttpClient = OkHttpClient()
) : MediaProvider {
    override val type = ProviderType.PLEX

    private val api: PlexApi by lazy {
        Retrofit.Builder().baseUrl(ensureSlash(config.baseUrl ?: ""))
            .client(client).addConverterFactory(GsonConverterFactory.create())
            .build().create(PlexApi::class.java)
    }

    private fun ensureSlash(u: String) = if (u.endsWith("/")) u else "$u/"
    override suspend fun authenticate(): MediaProviderAuthResult = withContext(Dispatchers.IO) {
        try {
            api.getSections(config.token ?: "")
            MediaProviderAuthResult(true)
        } catch (e: Exception) { MediaProviderAuthResult(false, e.message) }
    }
    override suspend fun ping(): Boolean = authenticate().success

    override suspend fun getSongs(): List<Song> = withContext(Dispatchers.IO) { fetchPlexItems(10).map { it.toSong() } }
    override suspend fun getAlbums(): List<Album> = withContext(Dispatchers.IO) { fetchPlexItems(9).map { it.toAlbum() } }
    override suspend fun getArtists(): List<Artist> = withContext(Dispatchers.IO) { fetchPlexItems(8).map { it.toArtist() } }

    private suspend fun fetchPlexItems(type: Int): List<PlexMetadata> {
        val token = config.token ?: return emptyList()
        val sections = api.getSections(token).MediaContainer.Directory.filter { it.type == "artist" }
        val all = mutableListOf<PlexMetadata>()
        for (sec in sections) {
            var start = 0
            while (true) {
                val resp = api.getAllInSection(sec.key, type, token, start, 500)
                val batch = resp.MediaContainer.Metadata ?: break
                if (batch.isEmpty()) break
                all.addAll(batch)
                start += batch.size
                if (start >= resp.MediaContainer.totalSize) break
            }
        }
        return all
    }

    override suspend fun getGenres(): List<String> = emptyList()
    override suspend fun getPlaylists(): List<Playlist> = emptyList()
    override suspend fun getPlaylistSongs(playlistRemoteId: String): List<Song> = emptyList()
    override suspend fun getAlbumDetail(remoteId: String): Album? = null
    override suspend fun getArtistDetail(remoteId: String): Artist? = null

    override fun getStreamUrl(song: Song, maxBitrate: Int?, format: String?): String {
        val base = ensureSlash(config.baseUrl ?: "")
        val id = song.remoteId ?: song.id
        val token = config.token ?: ""
        return "${base}library/parts/${id}/file?X-Plex-Token=$token"
    }

    override fun getArtworkUrl(song: Song, size: Int): String? {
        val base = ensureSlash(config.baseUrl ?: "")
        val thumb = song.artworkUrl ?: return null
        return "$base$thumb?X-Plex-Token=${config.token}"
    }
    override fun getAlbumArtworkUrl(album: Album, size: Int): String? {
        val base = ensureSlash(config.baseUrl ?: "")
        val thumb = album.artworkPath ?: return null
        return "$base$thumb?X-Plex-Token=${config.token}"
    }
    override suspend fun search(query: String): SearchResult = SearchResult()
    override suspend fun getLyrics(song: Song): String? = null

    private fun PlexMetadata.toSong(): Song = Song(
        id = "${config.id}_$ratingKey", title = title, artist = grandparentTitle ?: "Unknown",
        album = parentTitle ?: "Unknown", albumId = "${config.id}_${parentRatingKey ?: "unknown"}",
        artistId = "${config.id}_${grandparentRatingKey ?: "unknown"}", genre = null,
        track = index, disc = parentIndex, year = year, durationMs = duration ?: 0,
        path = ratingKey, mimeType = "audio/*", size = null,
        dateAdded = System.currentTimeMillis(), dateModified = System.currentTimeMillis(),
        bitrate = null, sampleRate = null, channels = null,
        providerId = config.id, providerType = type.name, remoteId = ratingKey, artworkUrl = thumb
    )
    private fun PlexMetadata.toAlbum(): Album = Album(
        id = "${config.id}_$ratingKey", name = title, artist = parentTitle ?: "Various",
        artistId = "${config.id}_${parentRatingKey ?: "var"}", year = year, genre = null,
        songCount = 0, durationMs = 0, artworkPath = thumb, providerId = config.id,
        providerType = type.name, remoteId = ratingKey
    )
    private fun PlexMetadata.toArtist(): Artist = Artist(
        id = "${config.id}_$ratingKey", name = title, albumCount = 0, songCount = 0,
        artworkPath = thumb, providerId = config.id, providerType = type.name, remoteId = ratingKey
    )
}
