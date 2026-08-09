package app.symfonik.music.player.cast

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class KodiDevice(val id: String, val name: String, val ip: String, val port: Int = 8080, val username: String? = null, val password: String? = null)

@Singleton
class KodiCast @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val client = OkHttpClient()
    private val cached = mutableListOf<KodiDevice>()

    fun getCachedDevices(): List<KodiDevice> = cached.toList()

    fun addDevice(device: KodiDevice) {
        cached.removeIf { it.id == device.id }
        cached.add(device)
    }

    suspend fun discover(): List<KodiDevice> = withContext(Dispatchers.IO) {
        // Simple discovery - could use mDNS for _xbmc-jsonrpc._tcp
        cached.toList()
    }

    fun play(deviceId: String, mediaUrl: String) {
        val device = cached.find { it.id == deviceId } ?: return
        val json = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("method", "Player.Open")
            put("id", 1)
            put("params", JSONObject().apply {
                put("item", JSONObject().apply { put("file", mediaUrl) })
            })
        }

        val url = "http://${device.ip}:${device.port}/jsonrpc"
        val body = json.toString().toRequestBody("application/json".toMediaType())
        val reqBuilder = Request.Builder().url(url).post(body)
        if (device.username != null && device.password != null) {
            val cred = okhttp3.Credentials.basic(device.username, device.password)
            reqBuilder.header("Authorization", cred)
        }
        try {
            client.newCall(reqBuilder.build()).execute().close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop(deviceId: String) {
        val device = cached.find { it.id == deviceId } ?: return
        val json = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("method", "Player.Stop")
            put("id", 1)
            put("params", JSONObject().apply { put("playerid", 0) })
        }
        val url = "http://${device.ip}:${device.port}/jsonrpc"
        val body = json.toString().toRequestBody("application/json".toMediaType())
        try {
            client.newCall(Request.Builder().url(url).post(body).build()).execute().close()
        } catch (_: Exception) {}
    }
}
