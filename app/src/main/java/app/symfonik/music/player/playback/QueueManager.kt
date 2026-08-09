package app.symfonik.music.player.playback

import app.symfonik.music.player.data.local.entity.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QueueManager @Inject constructor() {

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex

    private val _history = MutableStateFlow<List<Song>>(emptyList())

    fun setQueue(songs: List<Song>, startIndex: Int = 0) {
        _queue.value = songs
        _currentIndex.value = startIndex
    }

    fun currentSong(): Song? = _queue.value.getOrNull(_currentIndex.value)

    fun next(): Song? {
        val nextIdx = _currentIndex.value + 1
        return if (nextIdx < _queue.value.size) {
            _history.value = _history.value + (_queue.value.getOrNull(_currentIndex.value) ?: return null)
            _currentIndex.value = nextIdx
            _queue.value[nextIdx]
        } else null
    }

    fun previous(): Song? {
        val prevIdx = _currentIndex.value - 1
        return if (prevIdx >= 0) {
            _currentIndex.value = prevIdx
            _queue.value[prevIdx]
        } else null
    }

    fun addToQueue(song: Song) {
        _queue.value = _queue.value + song
    }

    fun addNext(song: Song) {
        val idx = _currentIndex.value
        val current = _queue.value.toMutableList()
        if (idx >= 0 && idx < current.size - 1) {
            current.add(idx + 1, song)
        } else {
            current.add(song)
        }
        _queue.value = current
    }

    fun removeAt(index: Int) {
        val mutable = _queue.value.toMutableList()
        if (index in mutable.indices) {
            mutable.removeAt(index)
            _queue.value = mutable
            if (index < _currentIndex.value) _currentIndex.value = _currentIndex.value - 1
        }
    }

    fun move(from: Int, to: Int) {
        val mutable = _queue.value.toMutableList()
        if (from in mutable.indices && to in mutable.indices) {
            val item = mutable.removeAt(from)
            mutable.add(to, item)
            _queue.value = mutable
            // adjust current index
            val cur = _currentIndex.value
            _currentIndex.value = when {
                cur == from -> to
                cur in (minOf(from, to) + 1)..maxOf(from, to) -> if (from < to) cur - 1 else cur + 1
                else -> cur
            }
        }
    }

    fun clear() {
        _queue.value = emptyList()
        _currentIndex.value = -1
        _history.value = emptyList()
    }

    fun shuffle() {
        val current = currentSong()
        val shuffled = _queue.value.shuffled()
        _queue.value = shuffled
        _currentIndex.value = shuffled.indexOf(current)
    }
}
