package app.symfonik.music.player.ui.screens.equalizer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(navController: NavController, viewModel: EqualizerViewModel = hiltViewModel()) {
    val eqState by viewModel.eqState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equalizer • Premium Unlocked") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Enable Equalizer", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = eqState.enabled, onCheckedChange = { viewModel.setEnabled(it) })
                }
            }

            item {
                Text("Presets: ${eqState.availablePresets.size} available", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    eqState.availablePresets.take(5).forEachIndexed { idx, name ->
                        FilterChip(selected = eqState.preset == idx, onClick = { viewModel.usePreset(idx) }, label = { Text(name) })
                    }
                }
            }

            item { Text("Bands", style = MaterialTheme.typography.titleSmall) }
            items(eqState.bandLevels.size) { idx ->
                Column {
                    Text("${eqState.centerFreqs.getOrNull(idx)?.let { it / 1000 } ?: (60 * (idx+1))} Hz", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = eqState.bandLevels[idx].toFloat(),
                        onValueChange = { viewModel.setBandLevel(idx, it.toInt()) },
                        valueRange = (eqState.bandLevelRange.first.toFloat())..(eqState.bandLevelRange.second.toFloat()),
                        enabled = eqState.enabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${eqState.bandLevels[idx]/100.0f} dB", style = MaterialTheme.typography.labelSmall)
                }
            }

            item { HorizontalDivider() }

            item {
                Text("Bass Boost", style = MaterialTheme.typography.titleSmall)
                Slider(value = eqState.bassBoostStrength.toFloat(), onValueChange = { viewModel.setBassBoost(it.toInt()) }, valueRange = 0f..1000f, enabled = eqState.enabled)
                Text("${eqState.bassBoostStrength}", style = MaterialTheme.typography.labelSmall)
            }

            item {
                Text("Virtualizer", style = MaterialTheme.typography.titleSmall)
                Slider(value = eqState.virtualizerStrength.toFloat(), onValueChange = { viewModel.setVirtualizer(it.toInt()) }, valueRange = 0f..1000f, enabled = eqState.enabled)
                Text("${eqState.virtualizerStrength}", style = MaterialTheme.typography.labelSmall)
            }

            item {
                Text("Loudness Enhancer", style = MaterialTheme.typography.titleSmall)
                Text("Boosts quiet parts, protects loud. Coming via LoudnessEnhancer API. Gain: ${eqState.loudnessGain} mB", style = MaterialTheme.typography.bodySmall)
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Professional 5-10 band equalizer with:", style = MaterialTheme.typography.titleSmall)
                        Text("• BassBoost & Virtualizer (up to 1000 strength)\n• LoudnessEnhancer for ReplayGain-like loudness\n• PresetReverb disabled for music purity\n• Per-band level control in millibels\n• Works with all providers & local files\n• Integrated with ExoPlayer audioSession", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
