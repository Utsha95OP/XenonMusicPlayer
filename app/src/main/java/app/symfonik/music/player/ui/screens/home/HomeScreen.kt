package app.symfonik.music.player.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import app.symfonik.music.player.data.local.entity.Song
import app.symfonik.music.player.ui.components.AlbumGridCard
import app.symfonik.music.player.ui.components.BottomPlayerBar
import app.symfonik.music.player.ui.components.SongRow
import app.symfonik.music.player.ui.navigation.Screen
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val recentlyAdded by viewModel.recentlyAdded.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val mostPlayed by viewModel.mostPlayed.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val randomMix by viewModel.randomMix.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val currentPos by viewModel.currentPosition.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Symfonium", style = MaterialTheme.typography.titleLarge)
                        Text("PREMIUM UNLOCKED • No Subscription", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Search.route) }) { Icon(Icons.Filled.Search, null) }
                    IconButton(onClick = { navController.navigate(Screen.Cast.route) }) { Icon(Icons.Filled.Cast, null) }
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) { Icon(Icons.Filled.Settings, null) }
                }
            )
        },
        bottomBar = {
            val song = playbackState.currentSong
            val progress = if ((playbackState.durationMs) > 0) currentPos.toFloat() / playbackState.durationMs else 0f
            BottomPlayerBar(
                song = song,
                isPlaying = playbackState.isPlaying,
                progress = progress,
                onBarClick = { navController.navigate(Screen.NowPlaying.route) },
                onPlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.next() }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Quick access chips
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Songs" to Screen.Songs.route, "Albums" to Screen.Albums.route, "Artists" to Screen.Artists.route, "Playlists" to Screen.Playlists.route, "Genres" to Screen.Genres.route).forEach { (label, route) ->
                        AssistChip(onClick = { navController.navigate(route) }, label = { Text(label) })
                    }
                }
            }

            // Home widgets like Symfonium
            item { HomeSectionHeader("Recently Added", { navController.navigate(Screen.Songs.route) }) }
            item {
                SongHorizontalList(songs = recentlyAdded, onSongClick = { s, idx -> viewModel.playSongs(recentlyAdded, idx) })
            }

            item { HomeSectionHeader("Recently Played") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyPlayed) { song -> MiniSongCard(song) { viewModel.playSongs(recentlyPlayed, recentlyPlayed.indexOf(song)) } }
                }
            }

            item { HomeSectionHeader("Most Played") }
            item {
                Column { mostPlayed.take(5).forEachIndexed { idx, song -> SongRow(song = song, onClick = { viewModel.playSongs(mostPlayed, idx) }, onFavoriteClick = { viewModel.toggleFavorite(song) }) } }
            }

            item { HomeSectionHeader("Favorites") }
            item {
                if (favorites.isEmpty()) Text("No favorites yet. Tap heart on any song.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Column { favorites.take(5).forEachIndexed { idx, song -> SongRow(song, onClick = { viewModel.playSongs(favorites, idx) }) } }
            }

            item { HomeSectionHeader("Random Mix") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.playSongs(randomMix, 0) }) { Icon(Icons.Filled.Shuffle, null); Spacer(Modifier.width(4.dp)); Text("Shuffle All") }
                    OutlinedButton(onClick = { viewModel.refreshRandom() }) { Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(4.dp)); Text("Refresh") }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(randomMix.take(10)) { song -> MiniSongCard(song) { viewModel.playSongs(randomMix, randomMix.indexOf(song)) } }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun HomeSectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text("See all") }
    }
}

@Composable
fun SongHorizontalList(songs: List<Song>, onSongClick: (Song, Int) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(songs.size) { idx ->
            val song = songs[idx]
            AlbumGridCard(name = song.title, artist = song.artist, artwork = song.artworkUrl, songCount = 1, onClick = { onSongClick(song, idx) }, modifier = Modifier.width(140.dp))
        }
    }
}

@Composable
fun MiniSongCard(song: Song, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(140.dp).clip(RoundedCornerShape(12.dp))) {
        Column {
            AsyncImage(model = song.artworkUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Crop)
            Column(Modifier.padding(8.dp)) {
                Text(song.title, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                Text(song.artist, maxLines = 1, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
