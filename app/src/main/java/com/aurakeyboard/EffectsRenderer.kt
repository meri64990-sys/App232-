package com.aurakeyboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/**
 * Visual-effects engine for the keyboard.
 *
 * Hard performance rules honoured here:
 *  - **Zero allocations in the hot path**: every [Paint], [RectF], array and the
 *    HSV scratch buffer are created once in the constructor. [draw] / [spawn]
 *    only mutate primitive fields of preallocated pool slots.
 *  - **No GPU-heavy primitives**: no `BlurMaskFilter`, no `ShadowLayer`, no
 *    `saveLayer`. Glow is faked with a few concentric alpha-filled rounded
 *    rects — cheap on Mali/Adreno.
 *  - **Time-based animation**: all progress is computed from an externally
 *    supplied `elapsedRealtime()` timestamp (delta-time), so the same effects
 *    run identically at 60 / 90 / 120 Hz.
 *  - The owner ([KeyboardView]) only keeps invalidating while
 *    [hasActiveEffects] is true; at rest the render loop fully stops.
 *
 * Touch coordinates passed to [spawnRipple] are in *keyboard-content* space:
 * the view applies its one-handed transform to the canvas around the draw
 * call, so effects stay glued to the touched key.
 */
class EffectsRenderer {

    // ---- configuration (pushed by KeyboardView.applySettings) ------------
    var enabled: Boolean = true
    var rippleEnabled: Boolean = true
    var rippleCount: Int = 2
    var rippleDurationMs: Long = 550L
    var rippleThicknessPx: Float = 5f
    var rippleMaxRadiusPx: Float = 160f
    var rippleColorMode: Int = 0 // 0 accent, 1 gradient, 2 rainbow
    var popupEnabled: Boolean = true
    var glowEnabled: Boolean = true
    var trailEnabled: Boolean = true
    /** Battery-saver / game reductions set by the view. */
    var reduced: Boolean = false

    // ---- paints (created once) -------------------------------------------
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val popupBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val hsvScratch = FloatArray(3)
    private val glowRect = RectF()

    // ---- ripple pool ------------------------------------------------------
    private val rippleActive = BooleanArray(MAX_RIPPLES)
    private val rippleX = FloatArray(MAX_RIPPLES)
    private val rippleY = FloatArray(MAX_RIPPLES)
    private val rippleStartMs = LongArray(MAX_RIPPLES)
    private val rippleDelayMs = LongArray(MAX_RIPPLES)
    private val rippleSeed = FloatArray(MAX_RIPPLES)

    // ---- glow pool (round-robin ring) -------------------------------------
    private val glowRects = Array(MAX_GLOW) { RectF() }
    private val glowStartMs = LongArray(MAX_GLOW)
    private val glowActive = BooleanArray(MAX_GLOW)
    private var glowCursor = 0

    // ---- floating popup (single instance) ----------------------------------
    private var popupActive = false
    private var popupStartMs = 0L
    private var popupLabel: String? = null
    private var popupCx = 0f
    private var popupTopY = 0f
    private var popupFontPx = 40f

    // ---- gesture trail (circular buffer) -----------------------------------
    private val trailX = FloatArray(MAX_TRAIL)
    private val trailY = FloatArray(MAX_TRAIL)
    private val trailStartMs = LongArray(MAX_TRAIL)
    private var trailHead = 0 // next write index
    private var trailCount = 0

    fun clearAll() {
        for (i in 0 until MAX_RIPPLES) rippleActive[i] = false
        for (i in 0 until MAX_GLOW) glowActive[i] = false
        popupActive = false
        trailCount = 0
        trailHead = 0
    }

    // ---- spawns ------------------------------------------------------------

    fun spawnRipple(x: Float, y: Float, nowMs: Long, countCap: Int) {
        if (!enabled || !rippleEnabled) return
        var count = if (reduced) 1 else rippleCount
        if (count > countCap) count = countCap
        if (count < 1) count = 1
        var spawned = 0
        var i = 0
        while (spawned < count && i < MAX_RIPPLES) {
            if (!rippleActive[i]) {
                rippleActive[i] = true
                rippleX[i] = x
                rippleY[i] = y
                rippleStartMs[i] = nowMs
                rippleDelayMs[i] = spawned * 70L
                rippleSeed[i] = ((x * 0.37f + y * 0.91f) % 360f + 360f) % 360f
                spawned++
            }
            i++
        }
    }

    fun spawnPopup(label: String, cx: Float, topY: Float, fontPx: Float, nowMs: Long) {
        if (!enabled || !popupEnabled || reduced) return
        popupActive = true
        popupLabel = label
        popupCx = cx
        popupTopY = topY
        popupFontPx = fontPx
        popupStartMs = nowMs
    }

    fun spawnGlow(rect: RectF, nowMs: Long) {
        if (!enabled || !glowEnabled) return
        val slot = glowCursor
        glowCursor = (glowCursor + 1) % MAX_GLOW
        glowRects[slot].set(rect)
        glowStartMs[slot] = nowMs
        glowActive[slot] = true
    }

    fun addTrailPoint(x: Float, y: Float, nowMs: Long) {
        when {
            !enabled || !trailEnabled || reduced -> return
        }
        trailX[trailHead] = x
        trailY[trailHead] = y
        trailStartMs[trailHead] = nowMs
        trailHead = (trailHead + 1) % MAX_TRAIL
        if (trailCount < MAX_TRAIL) trailCount++
    }

    fun clearTrail() {
        trailCount = 0
        trailHead = 0
    }

    // ---- queries -------------------------------------------------------------

    fun hasActiveEffects(nowMs: Long): Boolean {
        if (!enabled) return false
        val dur = effectiveDurationMs()
        for (i in 0 until MAX_RIPPLES) {
            if (rippleActive[i] && nowMs - rippleStartMs[i] - rippleDelayMs[i] < dur) return true
        }
        if (popupActive && nowMs - popupStartMs < POPUP_DURATION_MS) return true
        for (i in 0 until MAX_GLOW) {
            if (glowActive[i] && nowMs - glowStartMs[i] < GLOW_DURATION_MS) return true
        }
        if (trailCount > 0) {
            val newest = trailStartMs[(trailHead - 1 + MAX_TRAIL) % MAX_TRAIL]
            if (nowMs - newest < TRAIL_FADE_MS) return true
        }
        return false
    }

    private fun effectiveDurationMs(): Long =
        if (reduced) rippleDurationMs.coerceAtMost(320L) else rippleDurationMs

    // ---- drawing -------------------------------------------------------------

    fun draw(canvas: Canvas, nowMs: Long, accent: Int, accent2: Int, viewWidth: Float) {
        drawGlowLayer(canvas, nowMs, accent, 0f)
        drawOverLayer(canvas, nowMs, accent, accent2, viewWidth)
    }

    /**
     * Glow pass — the view draws this *under* the keys so glyphs stay crisp,
     * then [drawOverLayer] after the keys for ripples/trail/popup.
     */
    fun drawGlowLayer(canvas: Canvas, nowMs: Long, accent: Int, @Suppress("UNUSED_PARAMETER") cornerPx: Float) {
        if (!enabled) return
        drawGlow(canvas, nowMs, accent)
    }

    fun drawOverLayer(canvas: Canvas, nowMs: Long, accent: Int, accent2: Int, viewWidth: Float) {
        if (!enabled) return
        drawRipples(canvas, nowMs, accent, accent2)
        drawTrail(canvas, nowMs, accent)
        drawPopup(canvas, nowMs, viewWidth)
    }

    private fun drawRipples(canvas: Canvas, nowMs: Long, accent: Int, accent2: Int) {
        val dur = effectiveDurationMs().toFloat()
        ripplePaint.strokeWidth = rippleThicknessPx
        for (i in 0 until MAX_RIPPLES) {
            if (!rippleActive[i]) continue
            val elapsed = (nowMs - rippleStartMs[i] - rippleDelayMs[i]).toFloat()
            if (elapsed < 0f) continue
            val p = elapsed / dur
            if (p >= 1f) {
                rippleActive[i] = false
                continue
            }
            val eased = 1f - (1f - p) * (1f - p) * (1f - p) // easeOutCubic
            val radius = 6f + eased * rippleMaxRadiusPx
            val alpha = ((1f - p) * (1f - p) * 210f).toInt()
            ripplePaint.color = when (rippleColorMode) {
                1 -> lerpColor(accent, accent2, p, alpha)
                2 -> {
                    hsvScratch[0] = (rippleSeed[i] + p * 150f) % 360f
                    hsvScratch[1] = 0.85f
                    hsvScratch[2] = 1f
                    Color.HSVToColor(alpha, hsvScratch)
                }
                else -> (alpha shl 24) or (accent and 0xFFFFFF)
            }
            canvas.drawCircle(rippleX[i], rippleY[i], radius, ripplePaint)
        }
    }

    private fun drawGlow(canvas: Canvas, nowMs: Long, accent: Int) {
        for (i in 0 until MAX_GLOW) {
            if (!glowActive[i]) continue
            val p = (nowMs - glowStartMs[i]).toFloat() / GLOW_DURATION_MS
            if (p >= 1f) {
                glowActive[i] = false
                continue
            }
            val fade = 1f - p
            val base = glowRects[i]
            val corner = minOf(base.width(), base.height()) * 0.22f
            // Three cheap concentric fills instead of any blur filter.
            for (layer in 0 until GLOW_LAYERS) {
                val expand = (layer + 1) * 3f
                glowRect.set(base.left - expand, base.top - expand, base.right + expand, base.bottom + expand)
                val a = (fade * (70f - layer * 22f)).toInt().coerceIn(0, 255)
                glowPaint.color = (a shl 24) or (accent and 0xFFFFFF)
                canvas.drawRoundRect(glowRect, corner + expand, corner + expand, glowPaint)
            }
        }
    }

    private fun drawTrail(canvas: Canvas, nowMs: Long, accent: Int) {
        if (trailCount < 2) return
        val startIdx = (trailHead - trailCount + MAX_TRAIL) % MAX_TRAIL
        var prevX = trailX[startIdx]
        var prevY = trailY[startIdx]
        for (k in 1 until trailCount) {
            val idx = (startIdx + k) % MAX_TRAIL
            val age = (nowMs - trailStartMs[idx]).toFloat() / TRAIL_FADE_MS
            if (age >= 1f) {
                prevX = trailX[idx]; prevY = trailY[idx]
                continue
            }
            val fade = 1f - age
            val a = (fade * 190f).toInt()
            trailPaint.color = (a shl 24) or (accent and 0xFFFFFF)
            trailPaint.strokeWidth = 2f + fade * 5f
            canvas.drawLine(prevX, prevY, trailX[idx], trailY[idx], trailPaint)
            prevX = trailX[idx]
            prevY = trailY[idx]
        }
    }

    // Popup colours are pushed via drawPopup params to avoid stored state.
    private var popupBgColorValue: Int = 0xFF26334F.toInt()
    private var popupTextColorValue: Int = 0xFFFFFFFF.toInt()

    fun setPopupColors(bg: Int, text: Int) {
        popupBgColorValue = bg
        popupTextColorValue = text
    }

    private fun drawPopup(canvas: Canvas, nowMs: Long, viewWidth: Float) {
        if (!popupActive) return
        val label = popupLabel ?: return
        val t = (nowMs - popupStartMs).toFloat() / POPUP_DURATION_MS
        if (t >= 1f) {
            popupActive = false
            popupLabel = null
            return
        }
        // Springy entrance (overshoot), gentle rise, fade-out at the tail.
        val inT = (t / 0.38f).coerceAtMost(1f)
        val scale = springOut(inT)
        val rise = easeOutCubic(t) * popupFontPx * 1.35f
        val alpha = when {
            t < 0.12f -> (t / 0.12f * 255f).toInt()
            t > 0.68f -> ((1f - (t - 0.68f) / 0.32f) * 255f).toInt().coerceIn(0, 255)
            else -> 255
        }
        val radius = popupFontPx * 0.82f * scale
        var cx = popupCx
        val minCx = radius + 2f
        val maxCx = viewWidth - radius - 2f
        if (cx < minCx) cx = minCx
        if (cx > maxCx && maxCx > minCx) cx = maxCx
        val cy = popupTopY - radius - rise
        popupBgPaint.color = (alpha shl 24) or (popupBgColorValue and 0xFFFFFF)
        canvas.drawCircle(cx, cy, radius, popupBgPaint)
        popupTextPaint.color = (alpha shl 24) or (popupTextColorValue and 0xFFFFFF)
        popupTextPaint.textSize = popupFontPx * scale
        canvas.drawText(label, cx, cy + popupFontPx * scale * 0.36f, popupTextPaint)
    }

    // ---- helpers -------------------------------------------------------------

    private fun lerpColor(c1: Int, c2: Int, t: Float, alpha: Int): Int {
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt()
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt()
        return (alpha shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun easeOutCubic(t: Float): Float {
        val u = 1f - t
        return 1f - u * u * u
    }

    /** Overshooting spring ease-out (back-out), reaches 1 with a little bounce. */
    private fun springOut(t: Float): Float {
        val u = t - 1f
        val s = 1.70158f
        return 1f + (s + 1f) * u * u * u + s * u * u
    }

    companion object {
        const val MAX_RIPPLES = 24
        const val MAX_GLOW = 12
        const val GLOW_LAYERS = 3
        const val MAX_TRAIL = 160
        const val POPUP_DURATION_MS = 430L
        const val GLOW_DURATION_MS = 360L
        const val TRAIL_FADE_MS = 420L
    }
}
