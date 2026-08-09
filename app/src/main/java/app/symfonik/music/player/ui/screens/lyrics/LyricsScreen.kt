package app.symfonik.music.player.ui.screens.lyrics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.utils.LyricsParser
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(navController: NavController, songId: String, viewModel: LyricsViewModel = hiltViewModel()) {
    val lyrics by viewModel.lyrics.collectAsState()
    val currentPos by viewModel.position.collectAsState()
    val song by viewModel.song.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(currentPos, lyrics) {
        if (lyrics.isEmpty()) return@LaunchedEffect
        val idx = LyricsParser.findCurrentLineIndex(lyrics, currentPos)
        if (idx >= 0) {
            listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(song?.title ?: "Lyrics") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        if (lyrics.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                Text("No lyrics found. Embedded lyrics from tags, LRC files, and provider lyrics are supported. Synced LRC will scroll with playback.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(lyrics) { idx, line ->
                    val currentIdx = LyricsParser.findCurrentLineIndex(lyrics, currentPos)
                    val isCurrent = idx == currentIdx
                    Card(
                        colors = if (isCurrent) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                line.text,
                                style = if (isCurrent) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (line.timeMs > 0) Text(app.symfonik.music.player.utils.toMMSS(line.timeMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}
