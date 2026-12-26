package com.pcdeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDeep = Color(0xFF0B0D12)
val SurfaceCard = Color(0xFF141821)
val SurfaceCard2 = Color(0xFF1B202C)
val OutlineSoft = Color(0xFF2A3142)
val AccentCyan = Color(0xFF22D3EE)
val AccentAmber = Color(0xFFF59E0B)
val AccentEmerald = Color(0xFF10B981)
val AccentPurple = Color(0xFFA78BFA)

fun accentFor(name: String): Color = when (name) {
    "amber" -> AccentAmber
    "emerald" -> AccentEmerald
    "purple" -> AccentPurple
    else -> AccentCyan
}

@Composable
fun PCDeckTheme(
    accent: String = "cyan",
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val accentColor = accentFor(accent)
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF0B0D12),
        primaryContainer = accentColor.copy(alpha = 0.2f),
        onPrimaryContainer = Color.White,
        secondary = accentColor,
        background = BgDeep,
        onBackground = Color.White,
        surface = SurfaceCard,
        onSurface = Color.White,
        surfaceVariant = SurfaceCard2,
        onSurfaceVariant = Color.White.copy(alpha = 0.8f),
        outline = OutlineSoft
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
