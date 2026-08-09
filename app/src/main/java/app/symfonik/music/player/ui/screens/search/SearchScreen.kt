package app.symfonik.music.player.ui.screens.search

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
import app.symfonik.music.player.ui.components.SongRow
import app.symfonik.music.player.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(navController: NavController, viewModel: SearchViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsState()
    val result by viewModel.result.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setQuery(it) },
                placeholder = { Text("Songs, albums, artists...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.setQuery("") }) { Icon(Icons.Filled.Clear, null) } },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )

            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (result.songs.isNotEmpty()) {
                    item { Text("Songs", style = MaterialTheme.typography.titleMedium) }
                    items(result.songs) { song -> SongRow(song = song, onClick = { viewModel.playSongs(result.songs, result.songs.indexOf(song)) }) }
                }
                if (result.albums.isNotEmpty()) {
                    item { Text("Albums", style = MaterialTheme.typography.titleMedium) }
                    items(result.albums) { album ->
                        Card(onClick = { navController.navigate(Screen.AlbumDetail.createRoute(album.id)) }) {
                            ListItem(headlineContent = { Text(album.name) }, supportingContent = { Text(album.artist) })
                        }
                    }
                }
                if (result.artists.isNotEmpty()) {
                    item { Text("Artists", style = MaterialTheme.typography.titleMedium) }
                    items(result.artists) { artist ->
                        Card(onClick = { navController.navigate(Screen.ArtistDetail.createRoute(artist.id)) }) {
                            ListItem(headlineContent = { Text(artist.name) })
                        }
                    }
                }
                if (query.isNotBlank() && result.songs.isEmpty() && result.albums.isEmpty() && result.artists.isEmpty()) {
                    item { Text("No results for \"$query\"", modifier = Modifier.padding(top = 32.dp)) }
                }
            }
        }
    }
}
