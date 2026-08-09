package app.symfonik.music.player.ui.screens.providers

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderListScreen(navController: NavController, viewModel: ProviderViewModel = hiltViewModel()) {
    val providers by viewModel.providers.collectAsState()
    val syncStates by viewModel.syncStates.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Media Providers") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { viewModel.syncAll() }) { Icon(Icons.Filled.Sync, null) }
                    IconButton(onClick = { navController.navigate("add_provider") }) { Icon(Icons.Filled.Add, null) }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("add_provider") }) { Icon(Icons.Filled.Add, null) }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Local Device", style = MaterialTheme.typography.titleMedium)
                        Text("Your device music library via MediaStore", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.scanLocal() }) { Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Re-scan Local") }
                    }
                }
            }

            items(providers) { provider ->
                Card {
                    ListItem(
                        headlineContent = { Text(provider.name) },
                        supportingContent = { Text("${provider.type} • ${provider.baseUrl ?: "Local"}") },
                        leadingContent = {
                            Icon(
                                when (provider.type) {
                                    "PLEX" -> Icons.Filled.Movie
                                    "JELLYFIN" -> Icons.Filled.VideoLibrary
                                    "EMBY" -> Icons.Filled.LiveTv
                                    "SUBSONIC", "NAVIDROME" -> Icons.Filled.MusicNote
                                    else -> Icons.Filled.Storage
                                }, null
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { viewModel.syncProvider(provider.id) }) {
                                    Icon(Icons.Filled.Sync, null)
                                }
                                IconButton(onClick = { viewModel.removeProvider(provider.id) }) {
                                    Icon(Icons.Filled.Delete, null)
                                }
                            }
                        }
                    )
                    if (syncStates[provider.id] == true) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Supported Providers", style = MaterialTheme.typography.titleSmall)
                        Text("• Plex\n• Emby\n• Jellyfin\n• Subsonic / Navidrome / Airsonic / Gonic / LMS\n• Local Device\n• Kodi (via JSON-RPC)\n• UPnP/DLNA", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProviderScreen(navController: NavController, viewModel: ProviderViewModel = hiltViewModel()) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("SUBSONIC") }
    var baseUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    val types = listOf("SUBSONIC", "NAVIDROME", "JELLYFIN", "PLEX", "EMBY")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Add Provider") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } })
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, placeholder = { Text("My Jellyfin") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(value = type, onValueChange = {}, readOnly = true, label = { Text("Type") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t) }, onClick = { type = t; expanded = false })
                        }
                    }
                }
            }
            item { OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, placeholder = { Text("https://your.server:8096") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username (if needed)") }, modifier = Modifier.fillMaxWidth()) }
            item {
                if (type == "PLEX") {
                    OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Plex Token / Jellyfin API Key") }, modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                Button(
                    onClick = {
                        viewModel.addProvider(name, type, baseUrl, username, if (type == "PLEX") token else password, token)
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && baseUrl.isNotBlank()
                ) {
                    Text("Add & Sync")
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Tip", style = MaterialTheme.typography.titleSmall)
                        Text("For Subsonic-compatible servers (Navidrome, Airsonic, Gonic, LMS...), use SUBSONIC type. For Plex, paste your X-Plex-Token (find in browser dev tools). All premium features unlocked, no subscription required.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
