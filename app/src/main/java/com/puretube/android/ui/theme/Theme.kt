package com.puretube.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PureBackground = Color(0xFF0F0F12)
val PureSurface = Color(0xFF17171D)
val PureSurfaceVariant = Color(0xFF23232C)
val PureAccent = Color(0xFFFF2E4D)
val PureAccentSoft = Color(0x33FF2E4D)
val PureTextPrimary = Color(0xFFF5F5F7)
val PureTextSecondary = Color(0xFFA1A4B2)
val PureSuccess = Color(0xFF22C55E)

private val PureDarkColorScheme = darkColorScheme(
    primary = PureAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A101B),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFF7C83FD),
    onSecondary = Color.White,
    background = PureBackground,
    onBackground = PureTextPrimary,
    surface = PureSurface,
    onSurface = PureTextPrimary,
    surfaceVariant = PureSurfaceVariant,
    onSurfaceVariant = PureTextSecondary,
    outline = Color(0xFF32323F)
)

@Composable
fun PureTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PureDarkColorScheme,
        content = content
    )
}
