package app.symfonik.music.player.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.data.repository.MusicRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isBuffering: Boolean = false
)

@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: MusicRepository,
    private val audioEffectsManager: AudioEffectsManager
) {
    private var _exoPlayer: ExoPlayer? = null
    val exoPlayer: ExoPlayer?
        get() = _exoPlayer

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState

    private var currentQueue: List<Song> = emptyList()
    private var originalQueue: List<Song> = emptyList()

    init {
        initPlayer()
    }

    private fun initPlayer() {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableAudioOffload(true)
        }
        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters().setMaxVideoSizeSd())
        }

        val okHttpClient = OkHttpClient.Builder().build()
        val dataSourceFactory = DefaultDataSource.Factory(context, OkHttpDataSource.Factory(okHttpClient))

        _exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setTrackSelector(trackSelector)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build().also { player ->
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _playbackState.value = _playbackState.value.copy(isBuffering = playbackState == Player.STATE_BUFFERING)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
                        if (isPlaying) {
                            _playbackState.value.currentSong?.let {
                                CoroutineScope(Dispatchers.IO).launch {
                                    repository.incrementPlayCount(it.id)
                                }
                            }
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val index = player.currentMediaItemIndex
                        val song = currentQueue.getOrNull(index)
                        _playbackState.value = _playbackState.value.copy(currentSong = song, currentIndex = index, durationMs = player.duration.coerceAtLeast(0))
                    }

                    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                        // handle
                    }
                })
                // Attach equalizer
                audioEffectsManager.attachToPlayer(player.audioSessionId)
            }
    }

    fun updateAudioSessionId() {
        _exoPlayer?.let { audioEffectsManager.attachToPlayer(it.audioSessionId) }
    }

    suspend fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        currentQueue = songs
        originalQueue = songs
        val player = _exoPlayer ?: return

        val mediaItems = songs.map { song ->
            val uri = repository.getStreamUrlForSong(song)
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(uri)
                .setTag(song)
                .build()
        }

        withContextForPlayer {
            player.setMediaItems(mediaItems, startIndex, 0)
            player.prepare()
            player.play()
            repository.setQueue(songs, startIndex)
            _playbackState.value = _playbackState.value.copy(queue = songs, currentSong = songs.getOrNull(startIndex), currentIndex = startIndex)
        }
    }

    fun play() { _exoPlayer?.play() }
    fun pause() { _exoPlayer?.pause() }
    fun next() { _exoPlayer?.seekToNext() }
    fun previous() { _exoPlayer?.seekToPrevious() }
    fun seekTo(positionMs: Long) { _exoPlayer?.seekTo(positionMs) }

    fun toggleShuffle() {
        val enabled = !_playbackState.value.shuffleEnabled
        _exoPlayer?.shuffleModeEnabled = enabled
        if (enabled) {
            currentQueue = currentQueue.shuffled()
        } else {
            currentQueue = originalQueue
        }
        _playbackState.value = _playbackState.value.copy(shuffleEnabled = enabled, queue = currentQueue)
    }

    fun cycleRepeatMode() {
        val player = _exoPlayer ?: return
        val newMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = newMode
        _playbackState.value = _playbackState.value.copy(repeatMode = newMode)
    }

    fun playPause() {
        if (_exoPlayer?.isPlaying == true) pause() else play()
    }

    fun setPlaybackSpeed(speed: Float) {
        _exoPlayer?.setPlaybackSpeed(speed)
    }

    fun release() {
        _exoPlayer?.release()
        _exoPlayer = null
        audioEffectsManager.release()
    }

    private suspend fun withContextForPlayer(block: suspend () -> Unit) {
        kotlinx.coroutines.withContext(Dispatchers.Main) { block() }
    }

    // For external service to get player
    fun getPlayer(): ExoPlayer? = _exoPlayer
}
