package app.symfonik.music.player.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.media3.session.MediaLibraryService
import app.symfonik.music.player.playback.XenonPlaybackService

class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        context.startForegroundService(Intent(context, XenonPlaybackService::class.java).apply {
            action = intent.action
            putExtras(intent)
        })
    }
}

class AudioBecomingNoisyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
            context?.startService(Intent(context, XenonPlaybackService::class.java).apply {
                action = "ACTION_PAUSE"
            })
        }
    }
}
