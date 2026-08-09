package app.symfonik.music.player.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FF),
    secondary = Color(0xFFB0C9D8),
    tertiary = Color(0xFFE0BFFF),
    background = Color(0xFF0F1417),
    surface = Color(0xFF0F1417),
    surfaceVariant = Color(0xFF1E2A30),
    onPrimary = Color(0xFF003355),
    onSecondary = Color(0xFF1A3441),
    onBackground = Color(0xFFE1E3E4),
    onSurface = Color(0xFFE1E3E4)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00668A),
    secondary = Color(0xFF4B626F),
    tertiary = Color(0xFF61568B),
    background = Color(0xFFFCFCFF),
    surface = Color(0xFFFCFCFF),
    surfaceVariant = Color(0xFFDEE3E8),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF191C1D),
    onSurface = Color(0xFF191C1D)
)

private val AmoledColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FF),
    secondary = Color(0xFFB0C9D8),
    tertiary = Color(0xFFE0BFFF),
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF121212),
    onPrimary = Color(0xFF003355),
    onSecondary = Color(0xFF1A3441),
    onBackground = Color(0xFFE1E3E4),
    onSurface = Color(0xFFE1E3E4)
)

@Composable
fun XenonMusicPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                if (amoled) AmoledColorScheme else dynamicDarkColorScheme(context)
            } else dynamicLightColorScheme(context)
        }
        darkTheme -> if (amoled) AmoledColorScheme else DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
