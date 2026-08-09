package app.symfonik.music.player.ui.screens.lyrics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.dao.LyricsDao
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import app.symfonik.music.player.utils.LyricLine
import app.symfonik.music.player.utils.LyricsParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerManager: PlayerManager,
    private val lyricsDao: LyricsDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val songId: String = savedStateHandle.get<String>("songId") ?: ""

    private val _song = MutableStateFlow<Song?>(null)
    val song: StateFlow<Song?> = _song

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position

    init {
        viewModelScope.launch {
            val s = repository.getSongById(songId)
            _song.value = s
            if (s != null) {
                // Try embedded
                s.lyricsEmbedded?.let { embedded ->
                    _lyrics.value = LyricsParser.parsePossiblySynced(embedded)
                }
                // Try DAO
                if (_lyrics.value.isEmpty()) {
                    val dbLyrics = lyricsDao.getBySongId(s.id)
                    dbLyrics?.syncedLyrics?.let { lrc ->
                        _lyrics.value = LyricsParser.parsePossiblySynced(lrc)
                    } ?: dbLyrics?.plainLyrics?.let { plain ->
                        _lyrics.value = plain.lines().map { LyricLine(0, it) }
                    }
                }
                // Try file: same dir with .lrc
                if (_lyrics.value.isEmpty()) {
                    try {
                        val path = s.path
                        val lrcFile = java.io.File(java.io.File(path).parent, "${java.io.File(path).nameWithoutExtension}.lrc")
                        if (lrcFile.exists()) {
                            _lyrics.value = LyricsParser.parsePossiblySynced(lrcFile.readText())
                        }
                    } catch (_: Exception) {}
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                delay(200)
                _position.value = playerManager.exoPlayer?.currentPosition ?: 0L
            }
        }
    }
}
