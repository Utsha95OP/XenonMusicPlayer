package app.symfonik.music.player.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.entity.Album
import app.symfonik.music.player.data.local.entity.Artist
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchResultUi(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList()
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerManager: PlayerManager
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    @OptIn(FlowPreview::class)
    val result: StateFlow<SearchResultUi> = _query
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(SearchResultUi())
            else repository.globalSearch(q).map { data ->
                SearchResultUi(data.songs, data.albums, data.artists)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResultUi())

    fun setQuery(q: String) { _query.value = q }

    fun playSongs(songs: List<Song>, index: Int) {
        viewModelScope.launch { playerManager.playSongs(songs, index) }
    }
}
