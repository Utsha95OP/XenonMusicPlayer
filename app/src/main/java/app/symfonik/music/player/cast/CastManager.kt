package app.symfonik.music.player.cast

import android.content.Context
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.common.images.WebImage
import android.net.Uri
import app.symfonik.music.player.data.local.entity.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class CastState { IDLE, CONNECTING, CONNECTED, DISCONNECTED }
enum class CastDeviceType { CHROMECAST, UPNP_DLNA, KODI, NONE }

data class CastDevice(
    val id: String,
    val name: String,
    val type: CastDeviceType,
    val isConnected: Boolean = false
)

@Singleton
class CastManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val upnpRenderer: UpnpRendererDiscover,
    private val kodiCast: KodiCast
) {
    private val _castState = MutableStateFlow(CastState.IDLE)
    val castState: StateFlow<CastState> = _castState

    private val _availableDevices = MutableStateFlow<List<CastDevice>>(emptyList())
    val availableDevices: StateFlow<List<CastDevice>> = _availableDevices

    private val _currentDevice = MutableStateFlow<CastDevice?>(null)
    val currentDevice: StateFlow<CastDevice?> = _currentDevice

    private var castContext: CastContext? = null
    private var castSession: CastSession? = null

    private val sessionManagerListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) { _castState.value = CastState.CONNECTING }
        override fun onSessionStarted(session: CastSession, sessionId: String) {
            castSession = session
            _castState.value = CastState.CONNECTED
            _currentDevice.value = CastDevice(session.castDevice?.deviceId ?: "chromecast", session.castDevice?.friendlyName ?: "Chromecast", CastDeviceType.CHROMECAST, true)
        }
        override fun onSessionStartFailed(session: CastSession, error: Int) { _castState.value = CastState.IDLE }
        override fun onSessionEnding(session: CastSession) { }
        override fun onSessionEnded(session: CastSession, error: Int) {
            castSession = null
            _castState.value = CastState.DISCONNECTED
            _currentDevice.value = null
        }
        override fun onSessionResuming(session: CastSession, id: String) { _castState.value = CastState.CONNECTING }
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            castSession = session
            _castState.value = CastState.CONNECTED
        }
        override fun onSessionResumeFailed(session: CastSession, error: Int) { _castState.value = CastState.IDLE }
        override fun onSessionSuspended(session: CastSession, reason: Int) { _castState.value = CastState.DISCONNECTED }
    }

    init {
        try {
            castContext = CastContext.getSharedInstance(context)
            castContext?.sessionManager?.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Merge UPnP devices
        upnpRenderer.devicesFlow.let { flow ->
            // Observer would be in ViewModel via combining; simplified polling observer
        }
    }

    fun refreshDevices() {
        val chromecasts = try {
            castContext?.sessionManager?.currentCastSession?.let {
                listOf(CastDevice(it.castDevice?.deviceId ?: "cast", it.castDevice?.friendlyName ?: "Chromecast", CastDeviceType.CHROMECAST, it.isConnected))
            } ?: emptyList()
        } catch (_: Exception) { emptyList() }

        val upnp = upnpRenderer.getCachedDevices().map { dev ->
            CastDevice(dev.id, dev.friendlyName, CastDeviceType.UPNP_DLNA, false)
        }

        val kodiDevs = kodiCast.getCachedDevices().map {
            CastDevice(it.id, it.name, CastDeviceType.KODI, false)
        }

        _availableDevices.value = chromecasts + upnp + kodiDevs
    }

    fun castSong(song: Song, streamUrl: String, artworkUrl: String?, positionMs: Long = 0) {
        val device = _currentDevice.value
        when (device?.type) {
            CastDeviceType.CHROMECAST -> castToChromecast(song, streamUrl, artworkUrl, positionMs)
            CastDeviceType.UPNP_DLNA -> upnpRenderer.play(device.id, streamUrl, song.title)
            CastDeviceType.KODI -> kodiCast.play(device.id, streamUrl)
            else -> {
                // If no device selected, try chromecast if connected else fallback
                if (_castState.value == CastState.CONNECTED) {
                    castToChromecast(song, streamUrl, artworkUrl, positionMs)
                }
            }
        }
    }

    private fun castToChromecast(song: Song, streamUrl: String, artworkUrl: String?, position: Long) {
        val session = castSession ?: castContext?.sessionManager?.currentCastSession ?: return
        val remoteClient = session.remoteMediaClient ?: return

        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MUSIC_TRACK).apply {
            putString(MediaMetadata.KEY_TITLE, song.title)
            putString(MediaMetadata.KEY_ARTIST, song.artist)
            putString(MediaMetadata.KEY_ALBUM_TITLE, song.album)
            artworkUrl?.let { addImage(WebImage(Uri.parse(it))) }
        }

        val mediaInfo = MediaInfo.Builder(streamUrl)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(song.mimeType ?: "audio/mpeg")
            .setMetadata(metadata)
            .build()

        val loadRequest = MediaLoadRequestData.Builder()
            .setMediaInfo(mediaInfo)
            .setCurrentTime(position)
            .setAutoplay(true)
            .build()

        remoteClient.load(loadRequest)
    }

    fun stopCasting() {
        try {
            castSession?.remoteMediaClient?.stop()
            castContext?.sessionManager?.endCurrentSession(true)
            upnpRenderer.stop()
        } catch (_: Exception) {}
        _castState.value = CastState.IDLE
        _currentDevice.value = null
    }

    fun connectToDevice(device: CastDevice) {
        _currentDevice.value = device
        when (device.type) {
            CastDeviceType.CHROMECAST -> {
                // Chromecast connection handled by MediaRouteButton dialog
                _castState.value = CastState.CONNECTING
            }
            CastDeviceType.UPNP_DLNA -> {
                _castState.value = CastState.CONNECTED
            }
            CastDeviceType.KODI -> {
                _castState.value = CastState.CONNECTED
            }
            else -> {}
        }
    }

    fun getMediaRouteButtonContext(): CastContext? = castContext
}
