package app.symfonik.music.player.data.provider.subsonic

import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Playlist
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.provider.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.math.BigInteger
import java.security.MessageDigest

interface SubsonicApi {
    @GET("rest/ping.view")
    suspend fun ping(
        @Query("u") user: String,
        @Query("t") token: String,
        @Query("s") salt: String,
        @Query("v") version: String = "1.16.1",
        @Query("c") client: String = "Symfonium",
        @Query("f") format: String = "json"
    ): SubsonicResponseWrapper

    @GET("rest/getArtists.view")
    suspend fun getArtists(@Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getAlbumList2.view")
    suspend fun getAlbumList2(@Query("type") type: String = "alphabeticalByName", @Query("size") size: Int = 500, @Query("offset") offset: Int = 0, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getArtist.view")
    suspend fun getArtist(@Query("id") id: String, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getAlbum.view")
    suspend fun getAlbum(@Query("id") id: String, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getPlaylists.view")
    suspend fun getPlaylists(@Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getPlaylist.view")
    suspend fun getPlaylist(@Query("id") id: String, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/search3.view")
    suspend fun search3(@Query("query") q: String, @Query("songCount") songCount: Int = 50, @Query("albumCount") albumCount: Int = 30, @Query("artistCount") artistCount: Int = 20, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper

    @GET("rest/getMusicDirectory.view")
    suspend fun getMusicDirectory(@Query("id") id: String, @Query("u") u: String, @Query("t") t: String, @Query("s") s: String, @Query("v") v: String = "1.16.1", @Query("c") c: String = "Symfonium", @Query("f") f: String = "json"): SubsonicResponseWrapper
}

class SubsonicProvider(
    override val config: ProviderConfig,
    private val client: OkHttpClient = OkHttpClient.Builder().addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }).build()
) : MediaProvider, CacheableProvider {

    override val type = ProviderType.SUBSONIC

    private val api: SubsonicApi by lazy {
        Retrofit.Builder()
            .baseUrl(ensureSlash(config.baseUrl ?: ""))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(SubsonicApi::class.java)
    }

    private fun ensureSlash(url: String): String {
        return if (url.endsWith("/")) url else "$url/"
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return BigInteger(1, md.digest(input.toByteArray())).toString(16).padStart(32, '0')
    }

    private fun generateAuth(): Triple<String, String, String> {
        val salt = (0..6).map { ('a'..'z').random() }.joinToString("")
        val token = md5(config.password + salt)
        return Triple(config.username ?: "", token, salt)
    }

    override suspend fun authenticate(): MediaProviderAuthResult = withContext(Dispatchers.IO) {
        try {
            val (u, t, s) = generateAuth()
            val resp = api.ping(u, t, s)
            if (resp.response.status == "ok") MediaProviderAuthResult(true, token = t) else MediaProviderAuthResult(false, resp.response.error?.message)
        } catch (e: Exception) {
            MediaProviderAuthResult(false, e.message)
        }
    }

    override suspend fun ping(): Boolean = try { authenticate().success } catch (_: Exception) { false }

    override suspend fun getSongs(): List<Song> = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        val allAlbums = mutableListOf<SubsonicAlbum>()
        var offset = 0
        while (true) {
            val resp = api.getAlbumList2(size = 500, offset = offset, u = u, t = t, s = s)
            val batch = resp.response.albumList2?.album ?: break
            if (batch.isEmpty()) break
            allAlbums.addAll(batch)
            if (batch.size < 500) break
            offset += 500
        }
        val songs = mutableListOf<Song>()
        for (album in allAlbums) {
            val detail = try { api.getAlbum(album.id, u, t, s).response.album } catch (_: Exception) { null }
            detail?.song?.forEach { ss ->
                songs.add(ss.toDomain(config.id))
            }
        }
        songs
    }

    override suspend fun getAlbums(): List<Album> = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        val result = mutableListOf<Album>()
        var offset = 0
        while (true) {
            val resp = api.getAlbumList2(size = 500, offset = offset, u = u, t = t, s = s)
            val batch = resp.response.albumList2?.album ?: break
            if (batch.isEmpty()) break
            result.addAll(batch.map { it.toAlbumDomain(config.id) })
            if (batch.size < 500) break
            offset += 500
        }
        result
    }

    override suspend fun getArtists(): List<Artist> = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        val resp = api.getArtists(u, t, s)
        val indices = resp.response.artists?.index ?: emptyList()
        indices.flatMap { idx -> idx.artist ?: emptyList() }.map { it.toArtistDomain(config.id) }
    }

    override suspend fun getGenres(): List<String> = emptyList()

    override suspend fun getPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        val resp = api.getPlaylists(u, t, s)
        resp.response.playlists?.playlist?.map { it.toPlaylistDomain(config.id) } ?: emptyList()
    }

    override suspend fun getPlaylistSongs(playlistRemoteId: String): List<Song> = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        val resp = api.getPlaylist(playlistRemoteId, u, t, s)
        resp.response.playlist?.entry?.map { it.toDomain(config.id) } ?: emptyList()
    }

    override suspend fun getAlbumDetail(remoteId: String): Album? = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        try { api.getAlbum(remoteId, u, t, s).response.album?.toAlbumDomainFromDetail(config.id) } catch (_: Exception) { null }
    }

    override suspend fun getArtistDetail(remoteId: String): Artist? = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        try {
            val resp = api.getArtist(remoteId, u, t, s).response.artist
            Artist(id = "${config.id}_${resp?.id}", name = resp?.name ?: remoteId, albumCount = resp?.album?.size ?: 0, songCount = 0, artworkPath = null, providerId = config.id, providerType = type.name, remoteId = resp?.id)
        } catch (_: Exception) { null }
    }

    override fun getStreamUrl(song: Song, maxBitrate: Int?, format: String?): String {
        val (u, t, s) = generateAuth()
        val base = ensureSlash(config.baseUrl ?: "")
        val bitrateParam = maxBitrate?.let { "&maxBitRate=$it" } ?: ""
        val formatParam = format?.let { "&format=$it" } ?: ""
        return "${base}rest/stream.view?id=${song.remoteId ?: song.id}&u=$u&t=$t&s=$s&v=1.16.1&c=Symfonium$bitrateParam$formatParam"
    }

    override fun getArtworkUrl(song: Song, size: Int): String? {
        if (song.artworkUrl != null) return song.artworkUrl
        val remoteId = song.remoteId ?: return null
        val (u, t, s) = generateAuth()
        val base = ensureSlash(config.baseUrl ?: "")
        return "${base}rest/getCoverArt.view?id=${remoteId}&u=$u&t=$t&s=$s&v=1.16.1&c=Symfonium&size=$size"
    }

    override fun getAlbumArtworkUrl(album: Album, size: Int): String? {
        val remoteId = album.remoteId ?: return album.artworkPath
        val (u, t, s) = generateAuth()
        val base = ensureSlash(config.baseUrl ?: "")
        return "${base}rest/getCoverArt.view?id=${remoteId}&u=$u&t=$t&s=$s&v=1.16.1&c=Symfonium&size=$size"
    }

    override suspend fun search(query: String): SearchResult = withContext(Dispatchers.IO) {
        val (u, t, s) = generateAuth()
        try {
            val resp = api.search3(query, u = u, t = t, s = s).response.searchResult3
            SearchResult(
                songs = resp?.song?.map { it.toDomain(config.id) } ?: emptyList(),
                albums = resp?.album?.map { it.toAlbumDomain(config.id) } ?: emptyList(),
                artists = resp?.artist?.map { it.toArtistDomain(config.id) } ?: emptyList()
            )
        } catch (e: Exception) {
            SearchResult()
        }
    }

    override suspend fun getLyrics(song: Song): String? = null

    override suspend fun downloadSong(song: Song, targetPath: String): Boolean {
        return try {
            val url = getStreamUrl(song)
            val request = okhttp3.Request.Builder().url(url).build()
            val resp = client.newCall(request).execute()
            if (!resp.isSuccessful) return false
            val body = resp.body ?: return false
            java.io.File(targetPath).outputStream().use { out -> body.byteStream().copyTo(out) }
            true
        } catch (_: Exception) { false }
    }

    private fun SubsonicSong.toDomain(providerId: String): Song {
        val durationMs = (duration ?: 0) * 1000L
        val albumId = "${providerId}_${albumId ?: "unknown"}"
        val artistId = "${providerId}_${artistId ?: "unknown"}"
        return Song(
            id = "${providerId}_$id",
            title = title,
            artist = artist ?: "Unknown Artist",
            album = album ?: "Unknown Album",
            albumId = albumId,
            artistId = artistId,
            genre = genre,
            track = track,
            disc = discNumber,
            year = year,
            durationMs = durationMs,
            path = id,
            mimeType = contentType,
            size = size,
            dateAdded = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            bitrate = bitRate,
            sampleRate = null,
            channels = null,
            providerId = providerId,
            providerType = ProviderType.SUBSONIC.name,
            remoteId = id,
            artworkUrl = coverArt
        )
    }

    private fun SubsonicAlbum.toAlbumDomain(providerId: String): Album {
        return Album(
            id = "${providerId}_$id",
            name = name,
            artist = artist ?: "Various",
            artistId = "${providerId}_${artistId ?: "various"}",
            year = year,
            genre = genre,
            songCount = songCount ?: 0,
            durationMs = (duration ?: 0) * 1000L,
            artworkPath = coverArt,
            providerId = providerId,
            providerType = ProviderType.SUBSONIC.name,
            remoteId = id,
            dateAdded = try { java.time.Instant.parse(created).toEpochMilli() } catch (_: Exception) { System.currentTimeMillis() }
        )
    }

    private fun AlbumDetail.toAlbumDomainFromDetail(providerId: String): Album {
        return Album(
            id = "${providerId}_$id",
            name = name,
            artist = artist ?: "Various",
            artistId = "${providerId}_${artistId ?: "various"}",
            year = year,
            genre = genre,
            songCount = song?.size ?: 0,
            durationMs = (duration ?: 0) * 1000L,
            artworkPath = coverArt,
            providerId = providerId,
            providerType = ProviderType.SUBSONIC.name,
            remoteId = id
        )
    }

    private fun SubsonicArtist.toArtistDomain(providerId: String): Artist {
        return Artist(
            id = "${providerId}_$id",
            name = name,
            albumCount = albumCount ?: 0,
            songCount = 0,
            artworkPath = coverArt,
            providerId = providerId,
            providerType = ProviderType.SUBSONIC.name,
            remoteId = id
        )
    }

    private fun SubsonicPlaylist.toPlaylistDomain(providerId: String): Playlist {
        return Playlist(
            id = "${providerId}_$id",
            name = name,
            description = comment,
            songCount = songCount ?: 0,
            durationMs = (duration ?: 0) * 1000L,
            providerId = providerId,
            providerType = ProviderType.SUBSONIC.name,
            remoteId = id
        )
    }
}
