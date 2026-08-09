package app.symfonik.music.player.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerManager: PlayerManager
) : ViewModel() {

    val recentlyAdded: StateFlow<List<Song>> = repository.getRecentlyAdded().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentlyPlayed: StateFlow<List<Song>> = repository.getRecentlyPlayed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mostPlayed: StateFlow<List<Song>> = repository.getMostPlayed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites: StateFlow<List<Song>> = repository.getFavorites().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState = playerManager.playbackState

    private val _randomMix = MutableStateFlow<List<Song>>(emptyList())
    val randomMix: StateFlow<List<Song>> = _randomMix

    private val _currentPos = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPos

    init {
        refreshRandom()
        viewModelScope.launch {
            while (true) {
                delay(500)
                val player = playerManager.exoPlayer
                _currentPos.value = player?.currentPosition ?: 0L
            }
        }
    }

    fun refreshRandom() {
        viewModelScope.launch {
            val songs = repository.allSongsFlow.first().shuffled().take(20)
            _randomMix.value = songs
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        viewModelScope.launch { playerManager.playSongs(songs, startIndex) }
    }

    fun togglePlayPause() = playerManager.playPause()
    fun next() = playerManager.next()

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { repository.toggleFavorite(song.id) }
    }
}
