package app.symfonik.music.player.ui.screens.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import app.symfonik.music.player.playback.QueueManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QueueViewModel @Inject constructor(
    private val queueManager: QueueManager,
    private val playerManager: PlayerManager,
    private val repository: MusicRepository
) : ViewModel() {

    val queue = queueManager.queue.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val currentIndex = queueManager.currentIndex.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1)

    fun playAt(index: Int) {
        viewModelScope.launch {
            val songs = queue.value
            playerManager.playSongs(songs, index)
        }
    }

    fun removeAt(index: Int) { queueManager.removeAt(index) }
    fun clearQueue() { queueManager.clear() }
    fun shuffleQueue() { queueManager.shuffle() }
}
