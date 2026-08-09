package app.symfonik.music.player.ui.screens.equalizer

import androidx.lifecycle.ViewModel
import app.symfonik.music.player.playback.AudioEffectsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val audioEffectsManager: AudioEffectsManager
) : ViewModel() {
    val eqState: StateFlow<app.symfonik.music.player.playback.EqualizerState> = audioEffectsManager.eqState

    fun setEnabled(e: Boolean) = audioEffectsManager.setEnabled(e)
    fun setBandLevel(b: Int, l: Int) = audioEffectsManager.setBandLevel(b, l)
    fun setBassBoost(s: Int) = audioEffectsManager.setBassBoost(s)
    fun setVirtualizer(s: Int) = audioEffectsManager.setVirtualizer(s)
    fun usePreset(i: Int) = audioEffectsManager.usePreset(i)
}
