package app.symfonik.music.player.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.symfonik.music.player.ui.screens.cast.CastScreen
import app.symfonik.music.player.ui.screens.equalizer.EqualizerScreen
import app.symfonik.music.player.ui.screens.home.HomeScreen
import app.symfonik.music.player.ui.screens.library.*
import app.symfonik.music.player.ui.screens.lyrics.LyricsScreen
import app.symfonik.music.player.ui.screens.nowplaying.NowPlayingScreen
import app.symfonik.music.player.ui.screens.providers.AddProviderScreen
import app.symfonik.music.player.ui.screens.providers.ProviderListScreen
import app.symfonik.music.player.ui.screens.queue.QueueScreen
import app.symfonik.music.player.ui.screens.search.SearchScreen
import app.symfonik.music.player.ui.screens.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Songs : Screen("songs")
    object Albums : Screen("albums")
    object Artists : Screen("artists")
    object Genres : Screen("genres")
    object Playlists : Screen("playlists")
    object AlbumDetail : Screen("album/{albumId}") { fun createRoute(id: String) = "album/$id" }
    object ArtistDetail : Screen("artist/{artistId}") { fun createRoute(id: String) = "artist/$id" }
    object PlaylistDetail : Screen("playlist/{playlistId}") { fun createRoute(id: String) = "playlist/$id" }
    object NowPlaying : Screen("nowplaying")
    object Queue : Screen("queue")
    object Search : Screen("search")
    object Settings : Screen("settings")
    object Providers : Screen("providers")
    object AddProvider : Screen("add_provider")
    object Cast : Screen("cast")
    object Equalizer : Screen("equalizer")
    object Lyrics : Screen("lyrics/{songId}") { fun createRoute(id: String) = "lyrics/$id" }
}

@Composable
fun XenonNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route
) {
    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.Songs.route) { SongsScreen(navController) }
        composable(Screen.Albums.route) { AlbumsScreen(navController) }
        composable(Screen.Artists.route) { ArtistsScreen(navController) }
        composable(Screen.Genres.route) { GenresScreen(navController) }
        composable(Screen.Playlists.route) { PlaylistsScreen(navController) }
        composable(
            Screen.AlbumDetail.route,
            arguments = listOf(navArgument("albumId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("albumId") ?: ""
            AlbumDetailScreen(navController, id)
        }
        composable(
            Screen.ArtistDetail.route,
            arguments = listOf(navArgument("artistId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("artistId") ?: ""
            ArtistDetailScreen(navController, id)
        }
        composable(
            Screen.PlaylistDetail.route,
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("playlistId") ?: ""
            PlaylistDetailScreen(navController, id)
        }
        composable(Screen.NowPlaying.route) { NowPlayingScreen(navController) }
        composable(Screen.Queue.route) { QueueScreen(navController) }
        composable(Screen.Search.route) { SearchScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
        composable(Screen.Providers.route) { ProviderListScreen(navController) }
        composable(Screen.AddProvider.route) { AddProviderScreen(navController) }
        composable(Screen.Cast.route) { CastScreen(navController) }
        composable(Screen.Equalizer.route) { EqualizerScreen(navController) }
        composable(
            Screen.Lyrics.route,
            arguments = listOf(navArgument("songId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("songId") ?: ""
            LyricsScreen(navController, id)
        }
    }
}
