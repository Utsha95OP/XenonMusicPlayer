package app.symfonik.music.player.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import app.symfonik.music.player.data.repository.MusicRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class XenonPlaybackService : MediaLibraryService() {

    @Inject lateinit var playerManager: PlayerManager
    @Inject lateinit var repository: MusicRepository

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        val player = playerManager.getPlayer() ?: playerManager.exoPlayer ?: return

        val callback = object : MediaLibrarySession.Callback {
            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootItem = MediaItem.Builder()
                    .setMediaId("root")
                    .setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle("Symfonium Library")
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setMediaType(androidx.media3.common.MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .build()
                    )
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(rootItem, LibraryParams.Builder().build()))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                serviceScope.launch {
                    // Future: provide library browsing via repository. Simplified for now.
                }
                // For Android Auto, return recently added songs if root
                val future = if (parentId == "root") {
                    serviceScope.async {
                        val songs = repository.allSongsFlow.first().take(50)
                        val items = songs.map { song ->
                            MediaItem.Builder()
                                .setMediaId(song.id)
                                .setUri(repository.getStreamUrlForSong(song))
                                .setMediaMetadata(
                                    androidx.media3.common.MediaMetadata.Builder()
                                        .setTitle(song.title)
                                        .setArtist(song.artist)
                                        .setAlbumTitle(song.album)
                                        .setIsBrowsable(false)
                                        .setIsPlayable(true)
                                        .build()
                                )
                                .build()
                        }
                        LibraryResult.ofItemList(items, params)
                    }
                } else {
                    serviceScope.async {
                        LibraryResult.ofItemList(emptyList(), params)
                    }
                }

                return Futures.transformAsync(future.asListenableFuture(), { it }, { it.run() })
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val deferred = serviceScope.async {
                    val song = repository.getSongById(mediaId)
                    if (song != null) {
                        val item = MediaItem.Builder()
                            .setMediaId(song.id)
                            .setUri(repository.getStreamUrlForSong(song))
                            .setMediaMetadata(
                                androidx.media3.common.MediaMetadata.Builder()
                                    .setTitle(song.title)
                                    .setArtist(song.artist)
                                    .setAlbumTitle(song.album)
                                    .setIsPlayable(true)
                                    .build()
                            )
                            .build()
                        LibraryResult.ofItem(item, LibraryParams.Builder().build())
                    } else {
                        LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                    }
                }
                return deferred.asListenableFuture()
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val updated = mediaItems.map { item ->
                    val songId = item.mediaId
                    serviceScope.async {
                        val song = repository.getSongById(songId)
                        if (song != null) {
                            item.buildUpon().setUri(repository.getStreamUrlForSong(song)).build()
                        } else item
                    }
                }
                return serviceScope.async {
                    updated.map { it.await() }.toMutableList()
                }.asListenableFuture()
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, callback)
            .setId("XenonMusicSession")
            .build()
    }

    private fun <T> Deferred<T>.asListenableFuture(): ListenableFuture<T> {
        val future = com.google.common.util.concurrent.SettableFuture.create<T>()
        this.invokeOnCompletion { throwable ->
            if (throwable != null) future.setException(throwable)
            else {
                try {
                    future.set(this.getCompleted())
                } catch (e: Exception) {
                    future.setException(e)
                }
            }
        }
        return future
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaLibrarySession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player?.playWhenReady == false || player?.mediaItemCount == 0 || player?.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        playerManager.release()
        serviceScope.cancel()
        super.onDestroy()
    }
}

// Helper for Media3 background
fun Player.getCurrentSongId(): String? = currentMediaItem?.mediaId
