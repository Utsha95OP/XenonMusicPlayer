package app.symfonik.music.player.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.preferences.SettingsDataStore
import app.symfonik.music.player.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsDataStore,
    private val repository: MusicRepository
) : ViewModel() {

    val themeMode = settings.themeModeFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "SYSTEM")
    val dynamicColor = settings.dynamicColorFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val crossfadeEnabled = settings.crossfadeFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val gaplessEnabled = settings.gaplessFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val replayGainEnabled = settings.themeModeFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ReplayGain dummy").let {
        kotlinx.coroutines.flow.flowOf(true).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    }

    fun setThemeMode(mode: String) { viewModelScope.launch { settings.setThemeMode(mode) } }
    fun setDynamicColor(v: Boolean) { viewModelScope.launch { settings.setDynamicColor(v) } }
    fun setCrossfade(v: Boolean) { viewModelScope.launch { settings.setPref(SettingsDataStore.CROSSFADE_ENABLED, v) } }
    fun setGapless(v: Boolean) { viewModelScope.launch { settings.setPref(SettingsDataStore.GAPLESS_ENABLED, v) } }
    fun setReplayGain(v: Boolean) { viewModelScope.launch { settings.setPref(SettingsDataStore.REPLAY_GAIN_ENABLED, v) } }

    fun scanLibrary() { viewModelScope.launch { repository.scanLocalLibrary() } }
}
