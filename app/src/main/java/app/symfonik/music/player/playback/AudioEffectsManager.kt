package app.symfonik.music.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.media.audiofx.PresetReverb
import app.symfonik.music.player.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class EqualizerState(
    val enabled: Boolean = false,
    val bandLevels: List<Int> = List(5) { 0 }, // in millibels
    val bassBoostStrength: Int = 0, // 0-1000
    val virtualizerStrength: Int = 0,
    val loudnessGain: Int = 0, // mb
    val preset: Int = -1,
    val availablePresets: List<String> = emptyList(),
    val centerFreqs: List<Int> = emptyList(), // mHz
    val bandLevelRange: Pair<Int, Int> = Pair(-1500, 1500)
)

@Singleton
class AudioEffectsManager @Inject constructor(
    private val settings: SettingsDataStore
) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null

    private val _eqState = MutableStateFlow(EqualizerState())
    val eqState: StateFlow<EqualizerState> = _eqState

    private var audioSessionId: Int = 0

    fun attachToPlayer(sessionId: Int) {
        if (sessionId == 0 || sessionId == audioSessionId) return
        release()
        audioSessionId = sessionId
        try {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = false
                val bands = numberOfBands.toInt()
                val range = bandLevelRange
                val freqs = (0 until bands).map { getCenterFreq(it.toShort()).toInt() }
                val presets = (0 until numberOfPresets).map { getPresetName(it.toShort()) }
                _eqState.value = EqualizerState(
                    enabled = false,
                    bandLevels = List(bands) { getBandLevel(it.toShort()).toInt() },
                    availablePresets = presets,
                    centerFreqs = freqs,
                    bandLevelRange = Pair(range[0].toInt(), range[1].toInt())
                )
                // Load saved
                CoroutineScope(Dispatchers.IO).launch {
                    val savedEnabled = settings.isEqualizerEnabled()
                    val savedLevels = settings.getEqualizerLevels()
                    val savedBass = settings.getBassBoost()
                    val savedVirt = settings.getVirtualizer()
                    with(_eqState.value) {
                        if (savedLevels.size == bandLevels.size) {
                            savedLevels.forEachIndexed { i, lvl -> setBandLevel(i, lvl) }
                        }
                        bassBoostStrength = savedBass
                        virtualizerStrength = savedVirt
                    }
                    enabled = savedEnabled
                    _eqState.value = _eqState.value.copy(enabled = savedEnabled, bassBoostStrength = savedBass, virtualizerStrength = savedVirt)
                }
            }

            bassBoost = BassBoost(0, sessionId).apply {
                enabled = false
                setStrength(0)
            }

            virtualizer = Virtualizer(0, sessionId).apply {
                enabled = false
                setStrength(0)
            }

            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                enabled = false
            }

            presetReverb = PresetReverb(0, sessionId).apply {
                enabled = false
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setEnabled(enabled: Boolean) {
        equalizer?.enabled = enabled
        bassBoost?.enabled = enabled && (_eqState.value.bassBoostStrength > 0)
        virtualizer?.enabled = enabled && (_eqState.value.virtualizerStrength > 0)
        _eqState.value = _eqState.value.copy(enabled = enabled)
        CoroutineScope(Dispatchers.IO).launch {
            settings.setEqualizerEnabled(enabled)
        }
    }

    fun setBandLevel(band: Int, level: Int) {
        try {
            equalizer?.setBandLevel(band.toShort(), level.toShort())
            val newLevels = _eqState.value.bandLevels.toMutableList()
            if (band < newLevels.size) newLevels[band] = level
            _eqState.value = _eqState.value.copy(bandLevels = newLevels)
            CoroutineScope(Dispatchers.IO).launch { settings.setEqualizerLevels(newLevels) }
        } catch (_: Exception) {}
    }

    fun setBassBoost(strength: Int) {
        try {
            bassBoost?.setStrength(strength.toShort())
            _eqState.value = _eqState.value.copy(bassBoostStrength = strength)
            bassBoost?.enabled = _eqState.value.enabled && strength > 0
            CoroutineScope(Dispatchers.IO).launch { settings.setBassBoost(strength) }
        } catch (_: Exception) {}
    }

    fun setVirtualizer(strength: Int) {
        try {
            virtualizer?.setStrength(strength.toShort())
            _eqState.value = _eqState.value.copy(virtualizerStrength = strength)
            virtualizer?.enabled = _eqState.value.enabled && strength > 0
            CoroutineScope(Dispatchers.IO).launch { settings.setVirtualizer(strength) }
        } catch (_: Exception) {}
    }

    fun usePreset(presetIndex: Int) {
        try {
            equalizer?.usePreset(presetIndex.toShort())
            val bands = equalizer?.numberOfBands?.toInt() ?: 0
            val levels = (0 until bands).map { equalizer?.getBandLevel(it.toShort())?.toInt() ?: 0 }
            _eqState.value = _eqState.value.copy(bandLevels = levels, preset = presetIndex)
        } catch (_: Exception) {}
    }

    fun setLoudnessGain(gainMb: Int) {
        try {
            loudnessEnhancer?.setTargetGain(gainMb)
            _eqState.value = _eqState.value.copy(loudnessGain = gainMb)
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
            loudnessEnhancer?.release()
            presetReverb?.release()
        } catch (_: Exception) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        presetReverb = null
    }
}
