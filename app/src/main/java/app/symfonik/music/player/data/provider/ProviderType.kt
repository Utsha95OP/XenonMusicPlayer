package app.symfonik.music.player.data.provider

enum class ProviderType {
    LOCAL,
    SUBSONIC,
    JELLYFIN,
    PLEX,
    EMBY,
    NAVIDROME
}

data class ProviderConfig(
    val id: String,
    val name: String,
    val type: ProviderType,
    val baseUrl: String?,
    val username: String?,
    val token: String?,
    val password: String?,
    val allowTranscoding: Boolean = true,
    val maxBitrate: Int? = null, // kbps
    val transcodeFormat: String? = "mp3",
    val enableOfflineCache: Boolean = true,
    val syncOnStartup: Boolean = true
)

data class MediaProviderAuthResult(
    val success: Boolean,
    val message: String? = null,
    val token: String? = null
)
