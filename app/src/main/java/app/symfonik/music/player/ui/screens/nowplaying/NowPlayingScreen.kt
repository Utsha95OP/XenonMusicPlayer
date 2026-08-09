package app.symfonik.music.player.ui.screens.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.ui.navigation.Screen
import app.symfonik.music.player.utils.toMMSS
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    navController: NavController,
    viewModel: NowPlayingViewModel = hiltViewModel()
) {
    val playbackState by viewModel.playbackState.collectAsState()
    val position by viewModel.position.collectAsState()
    val eqState by viewModel.eqState.collectAsState()
    val sleepRemaining by viewModel.sleepRemaining.collectAsState()
    val lyrics by viewModel.currentLyrics.collectAsState()

    val song = playbackState.currentSong

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Now Playing") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.KeyboardArrowDown, null) } },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Queue.route) }) { Icon(Icons.Filled.QueueMusic, null) }
                    IconButton(onClick = { navController.navigate(Screen.Cast.route) }) { Icon(Icons.Filled.Cast, null) }
                    IconButton(onClick = { navController.navigate(Screen.Equalizer.route) }) { Icon(Icons.Filled.Equalizer, null) }
                }
            )
        }
    ) { padding ->
        if (song == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No song playing", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Artwork with palette gradient
            Card(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)), elevation = CardDefaults.cardElevation(8.dp)) {
                AsyncImage(
                    model = song.artworkUrl ?: song.path,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(song.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 2)
            Text(song.artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(song.album, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

            Spacer(Modifier.height(12.dp))

            // ReplayGain, Hi-Res badges like Symfonium
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (song.sampleRate != null && song.sampleRate > 48000) {
                    AssistChip(onClick = {}, label = { Text("Hi-Res ${song.sampleRate/1000}kHz") })
                }
                song.bitrate?.let { AssistChip(onClick = {}, label = { Text("${it}kbps") }) }
                if (song.replayGainTrack != null) AssistChip(onClick = {}, label = { Text("RG") })
                if (song.isFavorite) AssistChip(onClick = {}, label = { Text("♥ Favorite") })
            }

            Spacer(Modifier.height(16.dp))

            // Slider
            val duration = playbackState.durationMs.coerceAtLeast(1L)
            Slider(
                value = position.toFloat(),
                onValueChange = { viewModel.seekTo(it.toLong()) },
                valueRange = 0f..duration.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(position.toMMSS(), style = MaterialTheme.typography.labelSmall)
                Text(duration.toMMSS(), style = MaterialTheme.typography.labelSmall)
            }

            Spacer(Modifier.height(12.dp))

            // Controls - Symfonium style
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { viewModel.toggleShuffle() }) {
                    Icon(Icons.Filled.Shuffle, null, tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { viewModel.previous() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, null, modifier = Modifier.size(36.dp))
                }
                FilledTonalButton(onClick = { viewModel.playPause() }, modifier = Modifier.size(72.dp), shape = RoundedCornerShape(36.dp), contentPadding = PaddingValues(0.dp)) {
                    Icon(if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(48.dp))
                }
                IconButton(onClick = { viewModel.next() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, null, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { viewModel.cycleRepeat() }) {
                    val icon = when (playbackState.repeatMode) {
                        androidx.media3.common.Player.REPEAT_MODE_ONE -> Icons.Filled.RepeatOne
                        androidx.media3.common.Player.REPEAT_MODE_ALL -> Icons.Filled.Repeat
                        else -> Icons.Filled.Repeat
                    }
                    val tint = if (playbackState.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(icon, null, tint = tint)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Secondary controls row
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { viewModel.toggleFavorite() }) {
                    Icon(if (song.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (song.isFavorite) "Unfavorite" else "Favorite")
                }
                OutlinedButton(onClick = { navController.navigate(Screen.Lyrics.createRoute(song.id)) }) {
                    Icon(Icons.Filled.MusicNote, null); Spacer(Modifier.width(4.dp)); Text("Lyrics")
                }
                OutlinedButton(onClick = { viewModel.showSleepTimerDialog() }) {
                    Icon(Icons.Filled.Timer, null); Spacer(Modifier.width(4.dp)); Text(if (sleepRemaining != null) "${(sleepRemaining!! / 1000 / 60).toInt()}m" else "Sleep")
                }
            }

            // Lyrics preview mini
            if (lyrics.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(top = 16.dp), onClick = { navController.navigate(Screen.Lyrics.createRoute(song.id)) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Lyrics", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(lyrics.take(2).joinToString("\n") { it.text }, maxLines = 2, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Playback speed, etc
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Speed: ${viewModel.playbackSpeed.collectAsState().value}x", style = MaterialTheme.typography.labelSmall)
                Slider(value = viewModel.playbackSpeed.collectAsState().value, onValueChange = { viewModel.setSpeed(it) }, valueRange = 0.5f..2f, steps = 5, modifier = Modifier.width(150.dp))
            }
        }
    }

    // Sleep timer dialog
    var showSleep by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel.showSleepDialog.collectAsState().value) {
        showSleep = viewModel.showSleepDialog.value
    }
    if (showSleep) {
        AlertDialog(
            onDismissRequest = { viewModel.hideSleepDialog(); showSleep = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    listOf(5, 10, 15, 30, 60, 90).forEach { mins ->
                        TextButton(onClick = { viewModel.setSleepTimer(mins * 60 * 1000L); showSleep = false }) { Text("$mins minutes") }
                    }
                    TextButton(onClick = { viewModel.setSleepTimerEndOfTrack(); showSleep = false }) { Text("End of track") }
                    TextButton(onClick = { viewModel.cancelSleepTimer(); showSleep = false }) { Text("Cancel timer") }
                }
            },
            confirmButton = {}
        )
    }
}
