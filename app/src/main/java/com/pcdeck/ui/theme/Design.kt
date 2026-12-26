package com.pcdeck.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Visual language of PC Deck: deep obsidian glass, a single accent light source,
 * oversized typography and soft gradients instead of hard boxes.
 */

/** Layered background: vertical night gradient + two coloured light pools. */
@Composable
fun DeckBackground(
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF0A0C11),
                    0.45f to Color(0xFF0C1017),
                    1f to Color(0xFF080A0E)
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(1000f, -180f),
                        radius = 1150f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF2E5BFF).copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(-220f, 1500f),
                        radius = 1250f
                    )
                )
        )
        content()
    }
}

/** Translucent surface with an accent sheen — the base card of the whole UI. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    radius: Int = 26,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius.dp)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF171C26), Color(0xFF11151D))
                )
            )
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.10f), Color.Transparent, Color.White.copy(alpha = 0.03f))
                )
            )
    ) {
        content()
    }
}

/** Deterministic cover art for a game without a poster: a unique gradient. */
fun coverColors(seed: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED)),
        listOf(Color(0xFF0E7490), Color(0xFF22D3EE)),
        listOf(Color(0xFFB45309), Color(0xFFF59E0B)),
        listOf(Color(0xFF065F46), Color(0xFF10B981)),
        listOf(Color(0xFF7F1D1D), Color(0xFFF97316)),
        listOf(Color(0xFF3B0764), Color(0xFFA78BFA)),
        listOf(Color(0xFF0F172A), Color(0xFF38BDF8)),
        listOf(Color(0xFF4C1D95), Color(0xFFEC4899))
    )
    val idx = (seed.hashCode().let { if (it < 0) -it else it }) % palettes.size
    return palettes[idx]
}

fun monogramFor(name: String): String {
    val words = name.trim().split(" ", "_", "-").filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "PC"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    caption: String? = null
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.15f))))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            title.uppercase(),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        if (caption != null) {
            Spacer(Modifier.width(10.dp))
            Text(caption, color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
        }
    }
}

@Composable
fun AccentChip(text: String, accent: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** Consistent screen title used by every tab: tiny wordmark + oversized title. */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    androidx.compose.foundation.layout.Column {
        Text(
            "PC DECK",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )
        Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
        if (subtitle != null) {
            Text(subtitle, color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp)
        }
    }
}
