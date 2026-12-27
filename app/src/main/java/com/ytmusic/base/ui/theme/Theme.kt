package com.ytmusic.base.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = TextPrimary,
    secondary = AccentSecondary,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    // Sheet, menu, dan dialog dibuat hampir pekat supaya teks tetap terbaca.
    surfaceContainerLow = SurfaceElevatedDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = SurfaceElevatedDark
)

@Composable
fun YtMusicBaseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
