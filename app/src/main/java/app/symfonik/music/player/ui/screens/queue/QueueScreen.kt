package app.symfonik.music.player.ui.screens.queue

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.ui.components.SongRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(navController: NavController, viewModel: QueueViewModel = hiltViewModel()) {
    val queue by viewModel.queue.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Queue • ${queue.size} songs") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { viewModel.shuffleQueue() }) { Icon(Icons.Filled.Shuffle, null) }
                    IconButton(onClick = { viewModel.clearQueue() }) { Icon(Icons.Filled.ClearAll, null) }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            itemsIndexed(queue) { idx, song ->
                val isCurrent = idx == currentIndex
                Card(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp).fillMaxWidth(),
                    colors = if (isCurrent) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors()
                ) {
                    SongRow(
                        song = song,
                        onClick = { viewModel.playAt(idx) },
                        onLongClick = { viewModel.removeAt(idx) }
                    )
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
