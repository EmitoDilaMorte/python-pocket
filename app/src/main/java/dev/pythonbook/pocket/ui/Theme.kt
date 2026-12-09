package dev.pythonbook.pocket.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PythonBlue = Color(0xFF3776AB)
private val PythonBlueLight = Color(0xFF7BAFD4)

private val LightColors = lightColorScheme(
    primary = PythonBlue,
    secondary = Color(0xFF5B5F6B),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = PythonBlueLight,
    secondary = Color(0xFFB8BDC9),
    background = Color(0xFF111317),
    surface = Color(0xFF191C21),
)

@Composable
fun PocketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
