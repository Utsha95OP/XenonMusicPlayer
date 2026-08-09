package app.symfonik.music.player.ui.screens.library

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
import app.symfonik.music.player.ui.components.AlbumGridCard
import app.symfonik.music.player.ui.components.SongRow
import app.symfonik.music.player.ui.navigation.Screen
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(navController: NavController, viewModel: LibraryViewModel = hiltViewModel()) {
    val songs by viewModel.songs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Songs • ${songs.size}") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { viewModel.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, null) }
                    IconButton(onClick = { viewModel.scanLocal() }) { Icon(Icons.Filled.Refresh, null) }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.playAllShuffled() }) { Icon(Icons.Filled.Shuffle, "Shuffle") }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Filter songs...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sortMode == "TITLE", onClick = { viewModel.setSortMode("TITLE") }, label = { Text("Title") })
                FilterChip(selected = sortMode == "ARTIST", onClick = { viewModel.setSortMode("ARTIST") }, label = { Text("Artist") })
                FilterChip(selected = sortMode == "RECENT", onClick = { viewModel.setSortMode("RECENT") }, label = { Text("Recent") })
                FilterChip(selected = sortMode == "PLAY_COUNT", onClick = { viewModel.setSortMode("PLAY_COUNT") }, label = { Text("Plays") })
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(songs) { idx, song ->
                    SongRow(song = song, onClick = { viewModel.playSongs(songs, idx) }, onFavoriteClick = { viewModel.toggleFavorite(song) })
                    HorizontalDivider()
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(navController: NavController, viewModel: LibraryViewModel = hiltViewModel()) {
    val albums by viewModel.albums.collectAsState()
    Scaffold(topBar = { TopAppBar(title = { Text("Albums • ${albums.size}") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }) }) { pad ->
        LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(pad).fillMaxSize()) {
            items(albums.size) { idx ->
                val album = albums[idx]
                AlbumGridCard(name = album.name, artist = album.artist, artwork = album.artworkPath, songCount = album.songCount, onClick = { navController.navigate(Screen.AlbumDetail.createRoute(album.id)) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistsScreen(navController: NavController, viewModel: LibraryViewModel = hiltViewModel()) {
    val artists by viewModel.artists.collectAsState()
    Scaffold(topBar = { TopAppBar(title = { Text("Artists • ${artists.size}") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(artists.size) { i ->
                val a = artists[i]
                Card(onClick = { navController.navigate(Screen.ArtistDetail.createRoute(a.id)) }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(headlineContent = { Text(a.name) }, supportingContent = { Text("${a.albumCount} albums • ${a.songCount} songs") }, leadingContent = { AsyncImage(model = a.artworkPath, contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenresScreen(navController: NavController, viewModel: LibraryViewModel = hiltViewModel()) {
    val genres by viewModel.genres.collectAsState()
    Scaffold(topBar = { TopAppBar(title = { Text("Genres") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            items(genres.size) { idx ->
                val g = genres[idx]
                ListItem(headlineContent = { Text(g.name) }, supportingContent = { Text("${g.songCount} songs") }, modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(navController: NavController, viewModel: LibraryViewModel = hiltViewModel()) {
    val playlists by viewModel.playlists.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("Playlists • ${playlists.size}") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }, actions = { IconButton(onClick = { showCreate = true }) { Icon(Icons.Filled.Add, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(playlists.size) { idx ->
                val pl = playlists[idx]
                Card(onClick = { navController.navigate(Screen.PlaylistDetail.createRoute(pl.id)) }) {
                    ListItem(headlineContent = { Text(pl.name) }, supportingContent = { Text("${pl.songCount} songs") }, leadingContent = { Icon(Icons.Filled.QueueMusic, null) })
                }
            }
        }
        if (showCreate) {
            AlertDialog(onDismissRequest = { showCreate = false }, title = { Text("New Playlist") }, text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }) }, confirmButton = { TextButton(onClick = { viewModel.createPlaylist(newName); showCreate = false; newName = "" }) { Text("Create") } }, dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(navController: NavController, albumId: String, viewModel: LibraryViewModel = hiltViewModel()) {
    val albumSongs by viewModel.getAlbumSongs(albumId).collectAsState(initial = emptyList())
    val album by viewModel.getAlbum(albumId).collectAsState(initial = null)
    Scaffold(topBar = { TopAppBar(title = { Text(album?.name ?: "Album") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }, actions = { IconButton(onClick = { viewModel.playSongs(albumSongs, 0) }) { Icon(Icons.Filled.PlayArrow, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                album?.let {
                    Card(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Row(Modifier.padding(16.dp)) {
                            AsyncImage(model = it.artworkPath, contentDescription = null, modifier = Modifier.size(120.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            Spacer(Modifier.width(16.dp))
                            Column { Text(it.name, style = MaterialTheme.typography.titleLarge); Text(it.artist); Text("${it.songCount} songs • ${it.year ?: ""}") }
                        }
                    }
                }
            }
            items(albumSongs.size) { idx ->
                val s = albumSongs[idx]
                SongRow(song = s, onClick = { viewModel.playSongs(albumSongs, idx) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(navController: NavController, artistId: String, viewModel: LibraryViewModel = hiltViewModel()) {
    val artistSongs by viewModel.getArtistSongs(artistId).collectAsState(initial = emptyList())
    val artist by viewModel.getArtist(artistId).collectAsState(initial = null)
    Scaffold(topBar = { TopAppBar(title = { Text(artist?.name ?: "Artist") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            item { artist?.let { ListItem(headlineContent = { Text(it.name, style = MaterialTheme.typography.headlineSmall) }, supportingContent = { Text("${it.albumCount} albums • ${it.songCount} songs") }) } }
            items(artistSongs.size) { idx -> SongRow(song = artistSongs[idx], onClick = { viewModel.playSongs(artistSongs, idx) }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(navController: NavController, playlistId: String, viewModel: LibraryViewModel = hiltViewModel()) {
    val playlistSongs by viewModel.getPlaylistSongs(playlistId).collectAsState(initial = emptyList())
    Scaffold(topBar = { TopAppBar(title = { Text("Playlist") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, null) } }, actions = { IconButton(onClick = { viewModel.playSongs(playlistSongs, 0) }) { Icon(Icons.Filled.PlayArrow, null) } }) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            items(playlistSongs.size) { idx -> SongRow(song = playlistSongs[idx], onClick = { viewModel.playSongs(playlistSongs, idx) }) }
        }
    }
}
