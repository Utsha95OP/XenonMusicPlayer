package app.symfonik.music.player.data.repository

import android.content.Context
import app.symfonik.music.player.data.local.dao.*
import app.symfonik.music.player.data.local.db.MediaStoreScanner
import app.symfonik.music.player.data.local.entity.*
import app.symfonik.music.player.data.provider.MediaProvider
import app.symfonik.music.player.data.provider.ProviderConfig
import app.symfonik.music.player.data.provider.ProviderType
import app.symfonik.music.player.data.provider.emby.EmbyProvider
import app.symfonik.music.player.data.provider.jellyfin.JellyfinProvider
import app.symfonik.music.player.data.provider.plex.PlexProvider
import app.symfonik.music.player.data.provider.subsonic.SubsonicProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val songDao: SongDao,
    private val albumDao: AlbumDao,
    private val artistDao: ArtistDao,
    private val genreDao: GenreDao,
    private val playlistDao: PlaylistDao,
    private val providerDao: ProviderDao,
    private val lyricsDao: LyricsDao,
    private val queueDao: QueueDao,
    private val playHistoryDao: PlayHistoryDao,
    private val scanner: MediaStoreScanner
) {

    // Flows
    val allSongsFlow: Flow<List<Song>> = songDao.getAllSongsFlow()
    val albumsFlow: Flow<List<Album>> = albumDao.getAllFlow()
    val artistsFlow: Flow<List<Artist>> = artistDao.getAllFlow()
    val genresFlow: Flow<List<Genre>> = genreDao.getAllFlow()
    val playlistsFlow: Flow<List<Playlist>> = playlistDao.getAllFlow()
    val providersFlow: Flow<List<ProviderEntity>> = providerDao.getAllFlow()
    val queueFlow: Flow<List<QueueItemEntity>> = queueDao.getQueue()

    // --- Local scanning ---
    suspend fun scanLocalLibrary(): MediaStoreScanner.ScanResult = withContext(Dispatchers.IO) {
        val result = scanner.scanAll()
        songDao.deleteByProvider("local")
        albumDao.deleteByProvider("local")
        artistDao.deleteByProvider("local")
        genreDao.clearAll()
        songDao.insertAll(result.songs)
        albumDao.insertAll(result.albums)
        artistDao.insertAll(result.artists)
        genreDao.insertAll(result.genres)
        result
    }

    // --- Provider management ---
    suspend fun addProvider(entity: ProviderEntity) {
        providerDao.insert(entity)
    }

    suspend fun removeProvider(id: String) {
        songDao.deleteByProvider(id)
        albumDao.deleteByProvider(id)
        artistDao.deleteByProvider(id)
        playlistDao.deleteByProvider(id)
        providerDao.deleteById(id)
    }

    suspend fun getProviderConfig(entity: ProviderEntity): ProviderConfig {
        return ProviderConfig(
            id = entity.id,
            name = entity.name,
            type = ProviderType.valueOf(entity.type),
            baseUrl = entity.baseUrl,
            username = entity.username,
            token = entity.apiKey,
            password = entity.password,
            allowTranscoding = true
        )
    }

    private fun buildProvider(config: ProviderConfig): MediaProvider {
        return when (config.type) {
            ProviderType.SUBSONIC, ProviderType.NAVIDROME -> SubsonicProvider(config)
            ProviderType.JELLYFIN -> JellyfinProvider(config)
            ProviderType.PLEX -> PlexProvider(config)
            ProviderType.EMBY -> EmbyProvider(config)
            ProviderType.LOCAL -> throw IllegalArgumentException("Local provider not via MediaProvider")
        }
    }

    suspend fun syncProvider(providerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val entity = providerDao.getById(providerId) ?: return@withContext Result.failure(Exception("Provider not found"))
            val config = getProviderConfig(entity)
            val provider = buildProvider(config)

            val auth = provider.authenticate()
            if (!auth.success) return@withContext Result.failure(Exception("Auth failed: ${auth.message}"))

            val songs = provider.getSongs()
            val albums = provider.getAlbums()
            val artists = provider.getArtists()
            val playlists = provider.getPlaylists()

            // Replace provider data
            songDao.deleteByProvider(providerId)
            albumDao.deleteByProvider(providerId)
            artistDao.deleteByProvider(providerId)

            if (songs.isNotEmpty()) songDao.insertAll(songs)
            if (albums.isNotEmpty()) albumDao.insertAll(albums)
            if (artists.isNotEmpty()) artistDao.insertAll(artists)
            // Playlists keep local but we could insert remote
            playlists.forEach { playlistDao.insert(it) }

            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun syncAllProviders() {
        val providers = providerDao.getAllFlow().first()
        for (p in providers.filter { it.isEnabled && it.id != "local" }) {
            syncProvider(p.id)
        }
    }

    // --- Songs ---
    suspend fun getSongById(id: String): Song? = songDao.getById(id)
    fun searchSongs(query: String): Flow<List<Song>> = songDao.search(query)
    fun getAlbumSongs(albumId: String): Flow<List<Song>> = songDao.getByAlbum(albumId)
    fun getArtistSongs(artistId: String): Flow<List<Song>> = songDao.getByArtist(artistId)
    fun getPlaylistSongs(playlistId: String): Flow<List<Song>> = playlistDao.getSongsForPlaylist(playlistId)

    fun getRecentlyAdded(): Flow<List<Song>> = songDao.getRecentlyAddedFlow()
    fun getRecentlyPlayed(limit: Int = 50): Flow<List<Song>> = songDao.getRecentlyPlayedFlow(limit)
    fun getMostPlayed(limit: Int = 50): Flow<List<Song>> = songDao.getMostPlayedFlow(limit)
    fun getFavorites(): Flow<List<Song>> = songDao.getFavoritesFlow()

    suspend fun toggleFavorite(songId: String) {
        val song = songDao.getById(songId) ?: return
        songDao.setFavorite(songId, !song.isFavorite)
    }

    suspend fun incrementPlayCount(songId: String) {
        songDao.incrementPlayCount(songId)
        playHistoryDao.insert(PlayHistory(songId = songId))
    }

    suspend fun setRating(songId: String, rating: Int) {
        songDao.setRating(songId, rating)
    }

    // --- Playlists ---
    suspend fun createPlaylist(name: String, description: String? = null): String {
        val id = "local_playlist_${System.currentTimeMillis()}"
        val playlist = Playlist(id = id, name = name, description = description)
        playlistDao.insert(playlist)
        return id
    }

    suspend fun addToPlaylist(playlistId: String, songId: String) {
        val maxPos = playlistDao.getMaxPosition(playlistId) ?: -1
        playlistDao.insertPlaylistSongs(listOf(PlaylistSong(playlistId, songId, maxPos + 1)))
    }

    suspend fun removeFromPlaylist(playlistId: String, songId: String) {
        // Simplified: clear and re-add without song
        // For proper, we need DAO method - using workaround
        val currentSongs = playlistDao.getSongsForPlaylist(playlistId).first()
        val filtered = currentSongs.filter { it.id != songId }
        playlistDao.clearPlaylist(playlistId)
        val crossRefs = filtered.mapIndexed { idx, song -> PlaylistSong(playlistId, song.id, idx) }
        playlistDao.insertPlaylistSongs(crossRefs)
    }

    // --- Queue ---
    suspend fun setQueue(songs: List<Song>, startIndex: Int = 0) {
        queueDao.clear()
        val items = songs.mapIndexed { idx, song ->
            QueueItemEntity(songId = song.id, position = idx, isCurrent = idx == startIndex)
        }
        queueDao.insertAll(items)
    }

    // --- Search global ---
    fun globalSearch(query: String): Flow<SearchData> {
        return combine(
            songDao.search(query),
            albumDao.search(query),
            artistDao.search(query)
        ) { songs, albums, artists ->
            SearchData(songs, albums, artists)
        }
    }

    data class SearchData(
        val songs: List<Song>,
        val albums: List<Album>,
        val artists: List<Artist>
    )

    // Helpers for stream URL resolution
    suspend fun getStreamUrlForSong(song: Song): String {
        if (song.providerId == "local") {
            return song.path
        }
        val providerEntity = providerDao.getById(song.providerId) ?: return song.path
        val config = getProviderConfig(providerEntity)
        val provider = buildProvider(config)
        return provider.getStreamUrl(song)
    }

    suspend fun getArtworkUrlForSong(song: Song, size: Int = 512): String? {
        if (song.providerId == "local") return song.artworkUrl
        val providerEntity = providerDao.getById(song.providerId) ?: return song.artworkUrl
        val config = getProviderConfig(providerEntity)
        val provider = buildProvider(config)
        return provider.getArtworkUrl(song, size)
    }
}
