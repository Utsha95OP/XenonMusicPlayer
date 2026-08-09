package app.symfonik.music.player.ui.screens.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.AudioEffectsManager
import app.symfonik.music.player.playback.PlayerManager
import app.symfonik.music.player.playback.SleepTimerManager
import app.symfonik.music.player.utils.LyricLine
import app.symfonik.music.player.utils.LyricsParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    private val playerManager: PlayerManager,
    private val repository: MusicRepository,
    private val sleepTimerManager: SleepTimerManager,
    private val audioEffectsManager: AudioEffectsManager,
    private val lyricsParser: LyricsParserParserWrapper // wrapper for DI
) : ViewModel() {

    val playbackState = playerManager.playbackState
    val eqState = audioEffectsManager.eqState
    val sleepRemaining = sleepTimerManager.remainingMs

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed

    private val _showSleepDialog = MutableStateFlow(false)
    val showSleepDialog: StateFlow<Boolean> = _showSleepDialog

    private val _currentLyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val currentLyrics: StateFlow<List<LyricLine>> = _currentLyrics

    init {
        viewModelScope.launch {
            while (true) {
                delay(500)
                _position.value = playerManager.exoPlayer?.currentPosition ?: 0L
                // lyrics sync update triggers UI recomposition via position flow
            }
        }
        viewModelScope.launch {
            playbackState.collect { state ->
                val song = state.currentSong ?: run {
                    _currentLyrics.value = emptyList()
                    return@collect
                }
                val embedded = song.lyricsEmbedded
                if (!embedded.isNullOrBlank()) {
                    _currentLyrics.value = LyricsParser.parsePossiblySynced(embedded)
                } else {
                    // Try DAO
                    val daoLyrics = repository // would need lyricsDao; simplified
                    _currentLyrics.value = emptyList()
                }
            }
        }
    }

    fun playPause() = playerManager.playPause()
    fun next() = playerManager.next()
    fun previous() = playerManager.previous()
    fun seekTo(ms: Long) = playerManager.seekTo(ms)
    fun toggleShuffle() = playerManager.toggleShuffle()
    fun cycleRepeatMode() = playerManager.cycleRepeatMode()
    fun cycleRepeat() = playerManager.cycleRepeatMode()
    fun toggleFavorite() {
        viewModelScope.launch {
            playbackState.value.currentSong?.let { repository.toggleFavorite(it.id) }
        }
    }

    fun setSpeed(speed: Float) {
        _playbackSpeed.value = speed
        playerManager.setPlaybackSpeed(speed)
    }

    // Sleep timer
    fun showSleepTimerDialog() { _showSleepDialog.value = true }
    fun hideSleepDialog() { _showSleepDialog.value = false }
    fun setSleepTimer(durationMs: Long) {
        sleepTimerManager.startTimer(durationMs) { playerManager.pause() }
        hideSleepDialog()
    }
    fun setSleepTimerEndOfTrack() {
        val pos = _position.value
        val dur = playbackState.value.durationMs
        sleepTimerManager.startEndOfTrackTimer(pos, dur) { playerManager.pause() }
        hideSleepDialog()
    }
    fun cancelSleepTimer() { sleepTimerManager.cancel(); hideSleepDialog() }
}

// Dummy wrapper to allow Hilt injection (since object)
class LyricsParserParserWrapper @Inject constructor()
