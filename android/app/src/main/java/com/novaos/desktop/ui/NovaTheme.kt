package com.novaos.desktop.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class NovaPalette(
    val bgDeep: Color,
    val surfaceGlass: Color,
    val surfaceCard: Color,
    val borderSubtle: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val warning: Color,
    val danger: Color,
)

val NovaAccentChoices = listOf(
    "Emerald" to Color(0xFF2FD89A),
    "Cyan" to Color(0xFF38BDF8),
    "Amber" to Color(0xFFF59E0B),
    "Coral" to Color(0xFFFB7185),
)

fun buildNovaPalette(darkMode: Boolean, accentIndex: Int): NovaPalette {
    val accent = NovaAccentChoices[accentIndex.coerceIn(0, NovaAccentChoices.lastIndex)].second
    return if (darkMode) {
        NovaPalette(
            bgDeep = Color(0xFF071412),
            surfaceGlass = Color(0xEB102622),
            surfaceCard = Color(0xD916352F),
            borderSubtle = accent.copy(alpha = 0.34f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.20f),
            onAccent = Color(0xFF061411),
            textPrimary = Color(0xFFF0FAF6),
            textMuted = Color(0xFF9AC2B5),
            warning = Color(0xFFF5B851),
            danger = Color(0xFFEF6C6C),
        )
    } else {
        NovaPalette(
            bgDeep = Color(0xFFEAF3F0),
            surfaceGlass = Color(0xF2F7FBF9),
            surfaceCard = Color(0xFFE0ECE7),
            borderSubtle = accent.copy(alpha = 0.45f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.18f),
            onAccent = Color(0xFF05130F),
            textPrimary = Color(0xFF0F2621),
            textMuted = Color(0xFF456960),
            warning = Color(0xFFB45309),
            danger = Color(0xFFDC2626),
        )
    }
}

val LocalNovaPalette = staticCompositionLocalOf { buildNovaPalette(darkMode = true, accentIndex = 0) }

@Composable
fun NovaTheme(
    darkMode: Boolean = true,
    accentIndex: Int = 0,
    content: @Composable () -> Unit,
) {
    val palette = buildNovaPalette(darkMode, accentIndex)
    val scheme = if (darkMode) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.bgDeep,
            onBackground = palette.textPrimary,
            surface = palette.surfaceGlass,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceCard,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderSubtle,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.bgDeep,
            onBackground = palette.textPrimary,
            surface = palette.surfaceGlass,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceCard,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderSubtle,
            error = palette.danger,
        )
    }
    CompositionLocalProvider(LocalNovaPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}