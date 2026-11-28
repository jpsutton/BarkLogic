package io.github.jpsutton.barklogic.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color(0xFFFFF8E7),
    background = Color(0xFFFFF8E7),
    surface = Color(0xFFFFF8E7),
    surfaceVariant = Color(0xFFEFE7D2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7BC47F),
    onPrimary = Color(0xFF10250F),
    background = Color(0xFF14181A),
    surface = Color(0xFF14181A),
    surfaceVariant = Color(0xFF232A2D),
)

/** Follows the system light or dark setting. */
@Composable
fun BarkLogicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
