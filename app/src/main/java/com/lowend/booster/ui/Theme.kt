package com.lowend.booster.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0E1116)
val Card = Color(0xFF171C24)
val Accent = Color(0xFF00E676)
val Warn = Color(0xFFFFB300)
val Bad = Color(0xFFFF5252)
val Muted = Color(0xFF8B96A5)

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color.Black,
    background = Bg,
    surface = Card,
    onSurface = Color(0xFFE6EAF0),
    onBackground = Color(0xFFE6EAF0),
    secondary = Accent
)

@Composable
fun BoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
