package com.pcdeck.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.ui.theme.SurfaceCard2

/**
 * Smooth spring "press" feedback for any card or tile: the element shrinks slightly under the
 * finger and springs back. Purely visual, no layout cost.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.955f,
    enabled: Boolean = true
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Shimmering skeleton placeholder used while big folders are being scanned. */
@Composable
fun shimmerBrush(shape: Shape = RoundedCornerShape(14.dp)): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmerProgress"
    )
    val sweep = 1600f * progress
    return Brush.linearGradient(
        colors = listOf(SurfaceCard, SurfaceCard2, SurfaceCard),
        start = Offset(sweep - 600f, 0f),
        end = Offset(sweep, 800f)
    )
}

@Composable
fun SkeletonBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(14.dp)) {
    androidx.compose.foundation.layout.Box(modifier.clip(shape).background(shimmerBrush(shape)))
}

/**
 * Slowly drifting accent gradient for the hero banner — catches the eye without being noisy.
 */
@Composable
fun accentGlowBrush(accent: Color): Brush {
    val transition = rememberInfiniteTransition(label = "glow")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing)),
        label = "glowDrift"
    )
    val shift = 900f * drift
    return Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.30f),
            Color(0xFF141821).copy(alpha = 0.92f),
            accent.copy(alpha = 0.16f)
        ),
        start = Offset(shift - 700f, 0f),
        end = Offset(shift + 700f, 900f)
    )
}

/** Haptics helper: respects the user's "Haptic feedback" switch. */
@Composable
fun rememberHaptics(enabled: Boolean): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val current = remember(enabled) { enabled }
    return remember(current) {
        {
            if (current) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}
