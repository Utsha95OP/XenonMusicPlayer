package app.symfonik.music.player.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xenon_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode") // SYSTEM, LIGHT, DARK, AMOLED
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val EQUALIZER_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQUALIZER_LEVELS = stringPreferencesKey("eq_levels") // comma separated
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        val CROSSFADE_DURATION = intPreferencesKey("crossfade_duration") // ms
        val GAPLESS_ENABLED = booleanPreferencesKey("gapless_enabled")
        val REPLAY_GAIN_ENABLED = booleanPreferencesKey("replaygain_enabled")
        val REPLAY_GAIN_MODE = stringPreferencesKey("replaygain_mode") // TRACK, ALBUM, OFF
        val REPLAY_GAIN_PREAMP = intPreferencesKey("replaygain_preamp")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val OFFLINE_CACHE_ENABLED = booleanPreferencesKey("offline_cache_enabled")
        val OFFLINE_CACHE_WIFI_ONLY = booleanPreferencesKey("offline_wifi_only")
        val TRANSCODE_ENABLED = booleanPreferencesKey("transcode_enabled")
        val TRANSCODE_BITRATE = intPreferencesKey("transcode_bitrate")
        val TRANSCODE_FORMAT = stringPreferencesKey("transcode_format")
        val SLEEP_TIMER = longPreferencesKey("sleep_timer")
        val HOME_WIDGETS_ORDER = stringPreferencesKey("home_widgets_order")
        val SORT_SONGS_BY = stringPreferencesKey("sort_songs_by")
        val SORT_ALBUMS_BY = stringPreferencesKey("sort_albums_by")
        val SHOW_HIRES_BADGE = booleanPreferencesKey("show_hires_badge")
        val PREMIUM_UNLOCKED = booleanPreferencesKey("premium_unlocked")
    }

    suspend fun isEqualizerEnabled(): Boolean = dataStore.data.map { it[EQUALIZER_ENABLED] ?: false }.first()
    suspend fun setEqualizerEnabled(enabled: Boolean) { dataStore.edit { it[EQUALIZER_ENABLED] = enabled } }

    suspend fun getEqualizerLevels(): List<Int> {
        val str = dataStore.data.map { it[EQUALIZER_LEVELS] ?: "" }.first()
        return if (str.isBlank()) emptyList() else str.split(",").mapNotNull { it.toIntOrNull() }
    }
    suspend fun setEqualizerLevels(levels: List<Int>) { dataStore.edit { it[EQUALIZER_LEVELS] = levels.joinToString(",") } }

    suspend fun getBassBoost(): Int = dataStore.data.map { it[BASS_BOOST] ?: 0 }.first()
    suspend fun setBassBoost(v: Int) { dataStore.edit { it[BASS_BOOST] = v } }

    suspend fun getVirtualizer(): Int = dataStore.data.map { it[VIRTUALIZER] ?: 0 }.first()
    suspend fun setVirtualizer(v: Int) { dataStore.edit { it[VIRTUALIZER] = v } }

    suspend fun getThemeMode(): String = dataStore.data.map { it[THEME_MODE] ?: "SYSTEM" }.first()
    suspend fun setThemeMode(mode: String) { dataStore.edit { it[THEME_MODE] = mode } }

    suspend fun isDynamicColor(): Boolean = dataStore.data.map { it[DYNAMIC_COLOR] ?: true }.first()
    suspend fun setDynamicColor(v: Boolean) { dataStore.edit { it[DYNAMIC_COLOR] = v } }

    suspend fun isCrossfadeEnabled(): Boolean = dataStore.data.map { it[CROSSFADE_ENABLED] ?: false }.first()
    suspend fun getCrossfadeDuration(): Int = dataStore.data.map { it[CROSSFADE_DURATION] ?: 5000 }.first()
    suspend fun isGaplessEnabled(): Boolean = dataStore.data.map { it[GAPLESS_ENABLED] ?: true }.first()
    suspend fun isReplayGainEnabled(): Boolean = dataStore.data.map { it[REPLAY_GAIN_ENABLED] ?: true }.first()

    suspend fun getTranscodeBitrate(): Int = dataStore.data.map { it[TRANSCODE_BITRATE] ?: 320 }.first()
    suspend fun getSortSongsBy(): String = dataStore.data.map { it[SORT_SONGS_BY] ?: "TITLE" }.first()

    // Premium always unlocked
    suspend fun isPremiumUnlocked(): Boolean = true

    // Generic edit
    suspend fun <T> setPref(key: Preferences.Key<T>, value: T) { dataStore.edit { it[key] = value } }

    fun themeModeFlow() = dataStore.data.map { it[THEME_MODE] ?: "SYSTEM" }
    fun dynamicColorFlow() = dataStore.data.map { it[DYNAMIC_COLOR] ?: true }
    fun crossfadeFlow() = dataStore.data.map { it[CROSSFADE_ENABLED] ?: false }
    fun gaplessFlow() = dataStore.data.map { it[GAPLESS_ENABLED] ?: true }
}
