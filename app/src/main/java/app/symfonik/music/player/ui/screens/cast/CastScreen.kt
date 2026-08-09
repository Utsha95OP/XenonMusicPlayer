package app.symfonik.music.player.ui.screens.cast

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.cast.CastDeviceType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastScreen(navController: NavController, viewModel: CastViewModel = hiltViewModel()) {
    val devices by viewModel.devices.collectAsState()
    val castState by viewModel.castState.collectAsState()
    val currentDevice by viewModel.currentDevice.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cast • ${castState.name}") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) { Icon(Icons.Filled.Refresh, null) }
                    IconButton(onClick = { viewModel.stop() }) { Icon(Icons.Filled.CastConnected, null) }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Cast to:", style = MaterialTheme.typography.titleMedium)
                        Text("Chromecast, UPnP/DLNA TV & Speakers, Kodi", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("Current: ${currentDevice?.name ?: "None"} • ${castState.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (currentDevice != null) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { viewModel.stop() }) { Text("Disconnect") }
                        }
                    }
                }
            }

            item { Text("Available Devices", style = MaterialTheme.typography.titleMedium) }

            items(devices) { device ->
                Card(onClick = { viewModel.connect(device) }) {
                    ListItem(
                        headlineContent = { Text(device.name) },
                        supportingContent = { Text("${device.type.name} • ${if (device.isConnected) "Connected" else "Tap to connect"}") },
                        leadingContent = {
                            Icon(
                                when (device.type) {
                                    CastDeviceType.CHROMECAST -> Icons.Filled.Cast
                                    CastDeviceType.UPNP_DLNA -> Icons.Filled.Tv
                                    CastDeviceType.KODI -> Icons.Filled.VideoLibrary
                                    else -> Icons.Filled.DeviceUnknown
                                }, null
                            )
                        },
                        trailingContent = {
                            if (device.id == currentDevice?.id) Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            else Icon(Icons.Filled.ChevronRight, null)
                        }
                    )
                }
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("How casting works", style = MaterialTheme.typography.titleSmall)
                        Text("1. Chromecast: uses Google Cast SDK. Seamless casting with notification & lockscreen controls.\n2. UPnP/DLNA: discovers TVs, speakers, AV receivers on same WiFi via SSDP/JmDNS. Sends SetAVTransportURI SOAP.\n3. Kodi: uses JSON-RPC to play on Kodi devices. Add Kodi IP in providers or auto-discover via mDNS.\nAll transcoding options respected. Local files are served via internal HTTP server for UPnP/Kodi.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
