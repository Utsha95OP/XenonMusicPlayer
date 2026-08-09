package app.symfonik.music.player.ui.screens.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.symfonik.music.player.data.local.entity.ProviderEntity
import app.symfonik.music.player.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ProviderViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    val providers = repository.providersFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val syncStates: StateFlow<Map<String, Boolean>> = _syncStates

    fun scanLocal() { viewModelScope.launch { repository.scanLocalLibrary() } }

    fun addProvider(name: String, type: String, baseUrl: String, username: String, password: String, apiKey: String) {
        viewModelScope.launch {
            val entity = ProviderEntity(
                id = "prov_${UUID.randomUUID()}",
                name = name,
                type = type,
                baseUrl = baseUrl,
                username = username.ifBlank { null },
                password = if (type != "PLEX" && type != "JELLYFIN" && password.isNotBlank()) password else null,
                apiKey = if (apiKey.isNotBlank()) apiKey else null,
                isEnabled = true
            )
            repository.addProvider(entity)
            syncProvider(entity.id)
        }
    }

    fun removeProvider(id: String) { viewModelScope.launch { repository.removeProvider(id) } }

    fun syncProvider(id: String) {
        viewModelScope.launch {
            _syncStates.value = _syncStates.value + (id to true)
            repository.syncProvider(id)
            _syncStates.value = _syncStates.value + (id to false)
        }
    }

    fun syncAll() {
        viewModelScope.launch { repository.syncAllProviders() }
    }
}
