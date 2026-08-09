package app.symfonik.music.player.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Genre
import app.symfonik.music.player.data.local.entity.Playlist
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerManager: PlayerManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _sortMode = MutableStateFlow("TITLE")
    val sortMode: StateFlow<String> = _sortMode

    val playbackState = playerManager.playbackState

    // Base flows
    private val allSongs = repository.allSongsFlow
    val albums: StateFlow<List<Album>> = repository.albumsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val artists: StateFlow<List<Artist>> = repository.artistsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val genres: StateFlow<List<Genre>> = repository.genresFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists: StateFlow<List<Playlist>> = repository.playlistsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered songs
    val songs: StateFlow<List<Song>> = combine(allSongs, _searchQuery, _sortMode) { songs, query, sort ->
        var filtered = if (query.isBlank()) songs else songs.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
        filtered = when (sort) {
            "TITLE" -> filtered.sortedBy { it.title.lowercase() }
            "ARTIST" -> filtered.sortedBy { it.artist.lowercase() }
            "RECENT" -> filtered.sortedByDescending { it.dateAdded }
            "PLAY_COUNT" -> filtered.sortedByDescending { it.playCount }
            else -> filtered
        }
        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSortMode(m: String) { _sortMode.value = m }

    fun playSongs(list: List<Song>, idx: Int) {
        viewModelScope.launch { playerManager.playSongs(list, idx) }
    }

    fun playAllShuffled() {
        viewModelScope.launch {
            val list = songs.value.shuffled()
            playerManager.playSongs(list, 0)
        }
    }

    fun toggleShuffle() { playerManager.toggleShuffle() }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { repository.toggleFavorite(song.id) }
    }

    fun scanLocal() {
        viewModelScope.launch { repository.scanLocalLibrary() }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun getAlbumSongs(albumId: String): Flow<List<Song>> = repository.getAlbumSongs(albumId)
    fun getArtistSongs(artistId: String): Flow<List<Song>> = repository.getArtistSongs(artistId)
    fun getPlaylistSongs(playlistId: String): Flow<List<Song>> = repository.getPlaylistSongs(playlistId)

    fun getAlbum(id: String): Flow<Album?> = albums.map { list -> list.find { it.id == id } }
    fun getArtist(id: String): Flow<Artist?> = artists.map { list -> list.find { it.id == id } }
}
