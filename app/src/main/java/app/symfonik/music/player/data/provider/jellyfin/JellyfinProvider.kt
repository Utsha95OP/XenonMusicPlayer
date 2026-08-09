package app.symfonik.music.player.data.provider.jellyfin

import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Playlist
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.provider.*
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class JellyfinAuthRequest(val Username: String, val Pw: String)
data class JellyfinAuthResponse(val User: JellyfinUser, @SerializedName("AccessToken") val AccessToken: String)
data class JellyfinUser(val Id: String, val Name: String)
data class JellyfinItemsResponse(val Items: List<JellyfinItem>, val TotalRecordCount: Int)
data class JellyfinItem(
    val Id: String,
    val Name: String,
    val Type: String,
    val Album: String?,
    val AlbumId: String?,
    val AlbumArtist: String?,
    val AlbumArtists: List<JellyfinNameId>?,
    val Artists: List<String>?,
    val ArtistItems: List<JellyfinNameId>?,
    val IndexNumber: Int?,
    val ParentIndexNumber: Int?,
    val ProductionYear: Int?,
    val RunTimeTicks: Long?,
    val Genres: List<String>?,
    val UserData: JellyfinUserData?,
    val ImageTags: Map<String, String>?,
    val Overview: String?
)
data class JellyfinNameId(val Name: String, val Id: String)
data class JellyfinUserData(val PlayCount: Int?, val IsFavorite: Boolean?, val Played: Boolean?)

interface JellyfinApi {
    @POST("Users/AuthenticateByName")
    suspend fun authenticateByName(@Body body: JellyfinAuthRequest): JellyfinAuthResponse

    @GET("Items")
    suspend fun getItems(
        @Query("UserId") userId: String,
        @Query("IncludeItemTypes") types: String,
        @Query("Recursive") recursive: Boolean = true,
        @Query("Fields") fields: String = "Path,Genres,SortName,Studios,MediaSources,DateCreated,MediaStreams,ParentId,Overview",
        @Query("StartIndex") start: Int = 0,
        @Query("Limit") limit: Int = 500,
        @Query("SortBy") sortBy: String = "SortName",
        @Header("X-Emby-Token") token: String
    ): JellyfinItemsResponse

    @GET("Search/Hints")
    suspend fun search(
        @Query("SearchTerm") term: String,
        @Query("UserId") userId: String,
        @Query("Limit") limit: Int = 50,
        @Header("X-Emby-Token") token: String
    ): JellyfinSearchResponse
}

data class JellyfinSearchResponse(val SearchHints: List<JellyfinSearchHint>)
data class JellyfinSearchHint(val Id: String, val Name: String, val Type: String)

class JellyfinProvider(
    override val config: ProviderConfig,
    private val httpClient: OkHttpClient = OkHttpClient()
) : MediaProvider {

    override val type = ProviderType.JELLYFIN

    private var userId: String? = null
    private var accessToken: String? = config.token

    private val api: JellyfinApi by lazy {
        Retrofit.Builder()
            .baseUrl(ensureSlash(config.baseUrl ?: ""))
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JellyfinApi::class.java)
    }

    private fun ensureSlash(url: String) = if (url.endsWith("/")) url else "$url/"

    override suspend fun authenticate(): MediaProviderAuthResult = withContext(Dispatchers.IO) {
        try {
            val resp = api.authenticateByName(JellyfinAuthRequest(config.username ?: "", config.password ?: ""))
            userId = resp.User.Id
            accessToken = resp.AccessToken
            MediaProviderAuthResult(true, token = accessToken)
        } catch (e: Exception) {
            MediaProviderAuthResult(false, e.message)
        }
    }

    override suspend fun ping(): Boolean = try {
        if (accessToken.isNullOrEmpty()) authenticate().success else true
    } catch (_: Exception) { false }

    private suspend fun getAllItems(itemType: String): List<JellyfinItem> {
        val uid = userId ?: return emptyList()
        val token = accessToken ?: return emptyList()
        val all = mutableListOf<JellyfinItem>()
        var start = 0
        while (true) {
            val resp = api.getItems(userId = uid, types = itemType, start = start, limit = 500, token = token)
            all.addAll(resp.Items)
            if (resp.Items.size < 500) break
            start += 500
            if (all.size >= resp.TotalRecordCount) break
        }
        return all
    }

    override suspend fun getSongs(): List<Song> = withContext(Dispatchers.IO) {
        getAllItems("Audio").map { it.toSong(config.id) }
    }

    override suspend fun getAlbums(): List<Album> = withContext(Dispatchers.IO) {
        getAllItems("MusicAlbum").map { item ->
            Album(
                id = "${config.id}_${item.Id}",
                name = item.Name,
                artist = item.AlbumArtist ?: item.AlbumArtists?.firstOrNull()?.Name ?: "Various",
                artistId = "${config.id}_${item.AlbumArtists?.firstOrNull()?.Id ?: "various"}",
                year = item.ProductionYear,
                genre = item.Genres?.firstOrNull(),
                songCount = 0,
                durationMs = 0,
                artworkPath = item.Id,
                providerId = config.id,
                providerType = type.name,
                remoteId = item.Id
            )
        }
    }

    override suspend fun getArtists(): List<Artist> = withContext(Dispatchers.IO) {
        getAllItems("MusicArtist").map { item ->
            Artist(
                id = "${config.id}_${item.Id}",
                name = item.Name,
                albumCount = 0,
                songCount = 0,
                artworkPath = item.Id,
                providerId = config.id,
                providerType = type.name,
                remoteId = item.Id,
                biography = item.Overview
            )
        }
    }

    override suspend fun getGenres(): List<String> = emptyList()
    override suspend fun getPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        getAllItems("Playlist").map { item ->
            Playlist(
                id = "${config.id}_${item.Id}",
                name = item.Name,
                providerId = config.id,
                providerType = type.name,
                remoteId = item.Id
            )
        }
    }

    override suspend fun getPlaylistSongs(playlistRemoteId: String): List<Song> = emptyList()

    override suspend fun getAlbumDetail(remoteId: String): Album? = null
    override suspend fun getArtistDetail(remoteId: String): Artist? = null

    override fun getStreamUrl(song: Song, maxBitrate: Int?, format: String?): String {
        val base = ensureSlash(config.baseUrl ?: "")
        val id = song.remoteId ?: song.id
        val bitrate = maxBitrate ?: config.maxBitrate
        val token = accessToken ?: ""
        val transcode = if (config.allowTranscoding && bitrate != null) "?audioCodec=${format ?: "mp3"}&audioBitRate=$bitrate&api_key=$token" else "?api_key=$token"
        return "${base}Audio/$id/stream$transcode"
    }

    override fun getArtworkUrl(song: Song, size: Int): String? {
        val base = ensureSlash(config.baseUrl ?: "")
        val albumId = song.albumId.removePrefix("${config.id}_")
        val token = accessToken ?: return null
        return "${base}Items/$albumId/Images/Primary?maxWidth=$size&api_key=$token"
    }

    override fun getAlbumArtworkUrl(album: Album, size: Int): String? {
        val base = ensureSlash(config.baseUrl ?: "")
        val remoteId = album.remoteId ?: return null
        val token = accessToken ?: return null
        return "${base}Items/$remoteId/Images/Primary?maxWidth=$size&api_key=$token"
    }

    override suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        try {
            val uid = userId ?: return@withContext SearchResult()
            val token = accessToken ?: return@withContext SearchResult()
            val resp = api.search(term = query, userId = uid, token = token)
            // Simplified: convert hints but we already have only ids, so not full
            SearchResult()
        } catch (_: Exception) { SearchResult() }
    }

    override suspend fun getLyrics(song: Song): String? = null

    private fun JellyfinItem.toSong(providerId: String): Song {
        val durationMs = (RunTimeTicks ?: 0L) / 10000
        val artist = Artists?.firstOrNull() ?: ArtistItems?.firstOrNull()?.Name ?: AlbumArtist ?: "Unknown"
        val artistId = "${providerId}_${ArtistItems?.firstOrNull()?.Id ?: AlbumArtists?.firstOrNull()?.Id ?: "unknown"}"
        val albumId = "${providerId}_${AlbumId ?: "unknown"}"
        return Song(
            id = "${providerId}_$Id",
            title = Name,
            artist = artist,
            album = Album ?: "Unknown Album",
            albumId = albumId,
            artistId = artistId,
            genre = Genres?.firstOrNull(),
            track = IndexNumber,
            disc = ParentIndexNumber,
            year = ProductionYear,
            durationMs = durationMs,
            path = Id,
            mimeType = "audio/*",
            size = null,
            dateAdded = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            bitrate = null,
            sampleRate = null,
            channels = null,
            isFavorite = UserData?.IsFavorite ?: false,
            playCount = UserData?.PlayCount ?: 0,
            providerId = providerId,
            providerType = ProviderType.JELLYFIN.name,
            remoteId = Id,
            artworkUrl = AlbumId
        )
    }
}
