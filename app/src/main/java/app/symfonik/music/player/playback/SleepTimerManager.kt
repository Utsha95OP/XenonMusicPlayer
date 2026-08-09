package app.symfonik.music.player.playback

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SleepTimerManager @Inject constructor() {
    private val _remainingMs = MutableStateFlow<Long?>(null)
    val remainingMs: StateFlow<Long?> = _remainingMs

    private var job: Job? = null

    fun startTimer(durationMs: Long, onFinish: () -> Unit) {
        job?.cancel()
        _remainingMs.value = durationMs
        job = CoroutineScope(Dispatchers.Main).launch {
            var remaining = durationMs
            while (remaining > 0) {
                delay(1000)
                remaining -= 1000
                _remainingMs.value = remaining
            }
            _remainingMs.value = null
            onFinish()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _remainingMs.value = null
    }

    fun startEndOfTrackTimer(currentPosition: Long, duration: Long, onFinish: () -> Unit) {
        val remaining = duration - currentPosition
        startTimer(remaining, onFinish)
    }
}
