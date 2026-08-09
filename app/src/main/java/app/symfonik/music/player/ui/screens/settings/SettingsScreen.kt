package app.symfonik.music.player.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController, viewModel: SettingsViewModel = hiltViewModel()) {
    val themeMode by viewModel.themeMode.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val crossfade by viewModel.crossfadeEnabled.collectAsState()
    val gapless by viewModel.gaplessEnabled.collectAsState()
    val replayGain by viewModel.replayGainEnabled.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings • Premium Unlocked") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { SettingsHeader("Appearance") }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Theme mode: $themeMode")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            listOf("SYSTEM", "LIGHT", "DARK", "AMOLED").forEach { mode ->
                                FilterChip(selected = themeMode == mode, onClick = { viewModel.setThemeMode(mode) }, label = { Text(mode) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dynamic Colors (Material You)")
                            Switch(checked = dynamicColor, onCheckedChange = { viewModel.setDynamicColor(it) })
                        }
                    }
                }
            }

            item { SettingsHeader("Playback") }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text("Gapless Playback"); Text("Eliminate silence between tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Switch(checked = gapless, onCheckedChange = { viewModel.setGapless(it) })
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text("Crossfade"); Text("Smooth transition", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Switch(checked = crossfade, onCheckedChange = { viewModel.setCrossfade(it) })
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text("ReplayGain"); Text("Normalize loudness", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Switch(checked = replayGain, onCheckedChange = { viewModel.setReplayGain(it) })
                        }
                        HorizontalDivider()
                        ListItem(headlineContent = { Text("Equalizer") }, leadingContent = { Icon(Icons.Filled.Equalizer, null) }, modifier = Modifier.fillMaxWidth(), trailingContent = { Icon(Icons.Filled.ChevronRight, null) })
                        // Click handled by card wrapper? Simplify make clickable via button
                        Button(onClick = { navController.navigate(Screen.Equalizer.route) }) { Text("Open Equalizer") }
                    }
                }
            }

            item { SettingsHeader("Library & Providers") }
            item {
                Card {
                    Column {
                        ListItem(headlineContent = { Text("Media Providers") }, supportingContent = { Text("Plex, Jellyfin, Emby, Subsonic, Navidrome...") }, leadingContent = { Icon(Icons.Filled.Storage, null) }, trailingContent = { Icon(Icons.Filled.ChevronRight, null) }, modifier = Modifier.fillMaxWidth().let { Modifier },)
                        Button(onClick = { navController.navigate(Screen.Providers.route) }, modifier = Modifier.padding(16.dp).fillMaxWidth()) { Text("Manage Providers") }
                        HorizontalDivider()
                        ListItem(headlineContent = { Text("Scan Local Library") }, leadingContent = { Icon(Icons.Filled.Refresh, null) })
                        Button(onClick = { viewModel.scanLibrary() }, modifier = Modifier.padding(16.dp).fillMaxWidth()) { Text("Scan Now") }
                    }
                }
            }

            item { SettingsHeader("Casting") }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Chromecast, UPnP/DLNA, Kodi supported")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { navController.navigate(Screen.Cast.route) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.Cast, null); Spacer(Modifier.width(8.dp)); Text("Cast Devices") }
                    }
                }
            }

            item { SettingsHeader("Offline Cache & Downloads") }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Automatic offline cache for remote providers")
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Manage Offline Cache") }
                        Text("Transcoding: auto-select best format based on bandwidth")
                    }
                }
            }

            item { SettingsHeader("About") }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Symfonium Clone - Xenon Music Player", style = MaterialTheme.typography.titleMedium)
                        Text("Version 11.0.0-xenon • Premium Unlocked (No Subscription)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("A fully functional clone of Symfonium: Music player & cast. All features unlocked: Plex, Emby, Jellyfin, Subsonic, Chromecast, UPnP, Equalizer, Android Auto, Gapless, ReplayGain, Lyrics, Offline Cache, Smart Playlists.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("Built with ExoPlayer Media3, Room, Hilt, Compose Material3, Cast SDK, UPnP.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun SettingsHeader(title: String) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}
