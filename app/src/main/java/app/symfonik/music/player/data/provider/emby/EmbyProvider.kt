package app.symfonik.music.player.data.provider.emby

import app.symfonik.music.player.data.provider.ProviderConfig
import app.symfonik.music.player.data.provider.ProviderType
import app.symfonik.music.player.data.provider.jellyfin.JellyfinProvider
import okhttp3.OkHttpClient

// Emby is API-compatible with Jellyfin for basic usage - reuse JellyfinProvider logic
class EmbyProvider(
    config: ProviderConfig,
    client: OkHttpClient = OkHttpClient()
) : JellyfinProvider(config, client) {
    override val type = ProviderType.EMBY
}
