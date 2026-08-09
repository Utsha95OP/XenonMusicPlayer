package app.symfonik.music.player

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import app.symfonik.music.player.data.preferences.SettingsDataStore
import app.symfonik.music.player.ui.navigation.XenonNavGraph
import app.symfonik.music.player.ui.theme.XenonMusicPlayerTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDataStore: SettingsDataStore

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        var themeMode by mutableStateOf("SYSTEM")
        var dynamicColor by mutableStateOf(true)

        lifecycleScope.launch {
            themeMode = settingsDataStore.getThemeMode()
            dynamicColor = settingsDataStore.isDynamicColor()
        }

        // Keep splash until loaded
        splash.setKeepOnScreenCondition { false }

        setContent {
            val themeFlow by settingsDataStore.themeModeFlow().collectAsState(initial = themeMode)
            val dynamicFlow by settingsDataStore.dynamicColorFlow().collectAsState(initial = dynamicColor)
            val isDark = when(themeFlow) {
                "LIGHT" -> false
                "DARK" -> true
                "AMOLED" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val amoled = themeFlow == "AMOLED"

            XenonMusicPlayerTheme(darkTheme = isDark, dynamicColor = dynamicFlow, amoled = amoled) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val permissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        rememberMultiplePermissionsState(listOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
                    } else {
                        rememberMultiplePermissionsState(listOf(Manifest.permission.READ_EXTERNAL_STORAGE))
                    }

                    LaunchedEffect(Unit) {
                        if (!permissionsState.allPermissionsGranted) {
                            permissionsState.launchMultiplePermissionRequest()
                        }
                    }

                    val navController = rememberNavController()
                    Box(Modifier.fillMaxSize()) {
                        XenonNavGraph(navController = navController)
                    }
                }
            }
        }
    }
}
