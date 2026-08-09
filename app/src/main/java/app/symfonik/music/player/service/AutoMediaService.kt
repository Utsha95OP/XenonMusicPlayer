package app.symfonik.music.player.service

import androidx.media3.common.MediaItem
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import app.symfonik.music.player.data.repository.MusicRepository
import app.symfonik.music.player.playback.PlayerManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AutoMediaService : MediaLibraryService() {

    @Inject lateinit var playerManager: PlayerManager
    @Inject lateinit var repository: MusicRepository
    private var session: MediaLibrarySession? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        val player = playerManager.getPlayer() ?: return
        session = MediaLibrarySession.Builder(this, player, object : MediaLibrarySession.Callback {
            override fun onGetLibraryRoot(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> {
                val root = MediaItem.Builder().setMediaId("root").setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle("Symfonium Auto").setIsBrowsable(true).setIsPlayable(false).build()).build()
                return Futures.immediateFuture(LibraryResult.ofItem(root, params ?: LibraryParams.Builder().build()))
            }
            override fun onGetChildren(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val future = scope
                val job = kotlinx.coroutines.Deferred::class
                return Futures.immediateFuture(LibraryResult.ofItemList(emptyList(), params))
            }
        }).setId("AutoSession").build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onDestroy() {
        session?.release()
        super.onDestroy()
    }
}
