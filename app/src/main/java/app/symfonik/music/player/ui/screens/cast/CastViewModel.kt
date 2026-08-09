package app.symfonik.music.player.ui.screens.cast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.cast.CastDevice
import app.symfonik.music.player.cast.CastManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CastViewModel @Inject constructor(
    private val castManager: CastManager
) : ViewModel() {
    val devices = castManager.availableDevices.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val castState = castManager.castState.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), app.symfonik.music.player.cast.CastState.IDLE)
    val currentDevice = castManager.currentDevice.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init { refresh() }

    fun refresh() { viewModelScope.launch { castManager.refreshDevices() } }
    fun connect(device: CastDevice) { castManager.connectToDevice(device) }
    fun stop() { castManager.stopCasting() }
}
