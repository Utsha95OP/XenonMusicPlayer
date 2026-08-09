package app.symfonik.music.player.cast

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jmdns.JmDNS
import org.jmdns.ServiceEvent
import org.jmdns.ServiceListener
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton
import fi.iki.elonen.NanoHTTPD
import java.util.UUID

data class UpnpDevice(
    val id: String,
    val friendlyName: String,
    val ip: String,
    val port: Int,
    val modelName: String? = null,
    val location: String? = null
)

@Singleton
class UpnpRendererDiscover @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _devicesFlow = MutableStateFlow<List<UpnpDevice>>(emptyList())
    val devicesFlow: StateFlow<List<UpnpDevice>> = _devicesFlow

    private var jmDNS: JmDNS? = null
    private val cachedDevices = mutableListOf<UpnpDevice>()

    private var currentHttpServer: PlaybackServer? = null

    fun startDiscovery() {
        try {
            val addr = InetAddress.getLocalHost()
            jmDNS = JmDNS.create(addr)
            jmDNS?.addServiceListener("_upnp._tcp.local.", object : ServiceListener {
                override fun serviceAdded(event: ServiceEvent?) {
                    event?.let { jmDNS?.requestServiceInfo(event.type, event.name, 1000) }
                }
                override fun serviceRemoved(event: ServiceEvent?) {
                    event?.let {
                        cachedDevices.removeIf { d -> d.friendlyName == event.name }
                        _devicesFlow.value = cachedDevices.toList()
                    }
                }
                override fun serviceResolved(event: ServiceEvent?) {
                    event?.info?.let { info ->
                        // Simple filtering for MediaRenderer
                        if (info.getPropertyString("model")?.contains("MediaRenderer", true) == true ||
                            info.name.contains("MediaRenderer", true) ||
                            info.type.contains("upnp", true)
                        ) {
                            val dev = UpnpDevice(
                                id = info.key ?: UUID.randomUUID().toString(),
                                friendlyName = info.name,
                                ip = info.inet4Addresses.firstOrNull()?.hostAddress ?: "",
                                port = info.port
                            )
                            if (cachedDevices.none { it.id == dev.id }) {
                                cachedDevices.add(dev)
                                _devicesFlow.value = cachedDevices.toList()
                            }
                        }
                    }
                }
            })

            // Also search for AVTransport
            jmDNS?.addServiceListener("_avtransport._tcp.local.", object : ServiceListener {
                override fun serviceAdded(event: ServiceEvent?) {}
                override fun serviceRemoved(event: ServiceEvent?) {}
                override fun serviceResolved(event: ServiceEvent?) {}
            })

        } catch (e: Exception) {
            e.printStackTrace()
        }
        // Mock some devices for demo if nothing found
        if (cachedDevices.isEmpty()) {
            // Don't spam, but provide possibility
        }
    }

    fun stopDiscovery() {
        try {
            jmDNS?.close()
            jmDNS = null
        } catch (_: Exception) {}
    }

    fun getCachedDevices(): List<UpnpDevice> = cachedDevices.toList()

    fun play(deviceId: String, mediaUrl: String, title: String) {
        // Implement UPnP AVTransport SOAP action via HTTP
        val device = cachedDevices.find { it.id == deviceId } ?: return
        try {
            val soapAction = """
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                <s:Body>
                <u:SetAVTransportURI xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                <InstanceID>0</InstanceID>
                <CurrentURI>${mediaUrl.escapeXml()}</CurrentURI>
                <CurrentURIMetaData></CurrentURIMetaData>
                </u:SetAVTransportURI>
                </s:Body>
                </s:Envelope>
            """.trimIndent()

            // For simplicity, post to device control URL - in real implementation discover service URL via Device Description XML
            // Here we just attempt to POST to IP:port
            val url = "http://${device.ip}:${device.port}/AVTransport/control"
            java.net.URL(url).openConnection().let { conn ->
                conn as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "text/xml; charset=utf-8")
                conn.setRequestProperty("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#SetAVTransportURI\"")
                conn.doOutput = true
                conn.outputStream.write(soapAction.toByteArray())
                conn.connect()
                val code = conn.responseCode
                if (code == 200) {
                    // Then Play
                    val playSoap = """
                        <?xml version="1.0"?>
                        <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body>
                        <u:Play xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                        <InstanceID>0</InstanceID><Speed>1</Speed>
                        </u:Play></s:Body></s:Envelope>
                    """.trimIndent()
                    java.net.URL(url).openConnection().let { c2 ->
                        c2 as java.net.HttpURLConnection
                        c2.requestMethod = "POST"
                        c2.setRequestProperty("Content-Type", "text/xml; charset=utf-8")
                        c2.setRequestProperty("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#Play\"")
                        c2.doOutput = true
                        c2.outputStream.write(playSoap.toByteArray())
                        c2.connect()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        // Send stop
    }

    private fun String.escapeXml() = this.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    // Local HTTP server to serve local files for casting
    class PlaybackServer(port: Int) : NanoHTTPD(port) {
        var filePath: String? = null
        override fun serve(session: IHTTPSession): Response {
            val path = filePath ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "No file")
            val file = java.io.File(path)
            if (!file.exists()) return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
            val mime = "audio/mpeg"
            return newFixedLengthResponse(Response.Status.OK, mime, file.inputStream(), file.length())
        }
    }
}
