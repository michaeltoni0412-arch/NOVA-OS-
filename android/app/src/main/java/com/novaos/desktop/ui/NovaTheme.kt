package com.novaos.desktop.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object NovaColors {
    val BgDeep = Color(0xFF071412)
    val BgMid = Color(0xFF0D231F)
    val SurfaceGlass = Color(0xE6102824)
    val SurfaceCard = Color(0xCC15342F)
    val SurfaceHover = Color(0xFF1C433C)
    val BorderSubtle = Color(0x4D3ADFA5)
    val Accent = Color(0xFF2FD89A)
    val AccentSoft = Color(0x332FD89A)
    val TextPrimary = Color(0xFFF0FAF6)
    val TextMuted = Color(0xFF9AC2B5)
    val Warning = Color(0xFFF5B851)
    val Danger = Color(0xFFEF6C6C)
}

private val NovaDarkScheme = darkColorScheme(
    primary = NovaColors.Accent,
    onPrimary = NovaColors.BgDeep,
    secondary = Color(0xFF5CE1B8),
    onSecondary = NovaColors.BgDeep,
    background = NovaColors.BgDeep,
    onBackground = NovaColors.TextPrimary,
    surface = NovaColors.SurfaceGlass,
    onSurface = NovaColors.TextPrimary,
    surfaceVariant = NovaColors.SurfaceCard,
    onSurfaceVariant = NovaColors.TextMuted,
    outline = NovaColors.BorderSubtle,
    error = NovaColors.Danger,
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkScheme,
        content = content,
    )
}