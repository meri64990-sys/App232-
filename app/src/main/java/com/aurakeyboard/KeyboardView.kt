package com.aurakeyboard

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Live key object. Created during geometry pre-computation only; the draw and
 * touch loops merely read/mutate its primitive fields.
 */
class Key {
    var type: Int = KeyType.CHAR
    var code: Int = 0
    var label: String = ""
    var upperLabel: String = ""
    var subLabel: String = ""
    val rect = RectF()
    var pressed: Boolean = false
    var pressMs: Long = 0L
    var releaseMs: Long = 0L
}

/** One multitouch slot. A fixed pool is allocated once — no HashMap, no boxing. */
class TouchSlot {
    var pointerId: Int = -1
    var mode: Int = MODE_NONE
    var keyIndex: Int = -1
    var btnId: Int = -1
    var downX = 0f
    var downY = 0f
    var lastX = 0f
    var lastY = 0f
    var accX = 0f
    var accY = 0f
    var downMs = 0L
    var committed = false
    var handled = false
    var consumed = false
    var langDone = false
    var longFired = false
    var cursorBase: Int = -1
    var wordThreshold = 0f
    var wordDeletes = 0
    var refText: String? = null
    var refKind: Int = 0 // 0 history, 1 pinned
    var choiceIndex: Int = -1

    fun reset() {
        pointerId = -1
        mode = MODE_NONE
        keyIndex = -1
        btnId = -1
        committed = false
        handled = false
        consumed = false
        langDone = false
        longFired = false
        cursorBase = -1
        wordDeletes = 0
        refText = null
        choiceIndex = -1
    }

    companion object {
        const val MODE_NONE = 0
        const val MODE_KEY = 1
        const val MODE_SPACE = 2
        const val MODE_BACKSPACE = 3
        const val MODE_TOOLBAR = 4
        const val MODE_PAD = 5
        const val MODE_ALT = 6
        const val MODE_CLIP = 7
    }
}

/**
 * The whole keyboard: one hardware-accelerated [View] + [Canvas].
 *
 * Performance contract (enforced by construction):
 *  - all geometry (key rects, toolbar rects, chip rects) is precomputed in
 *    [rebuildGeometry], which runs only on size/layout/settings changes;
 *  - [onDraw] and [onTouchEvent] perform **zero allocations**: paints and
 *    scratch rects are fields, touch state lives in a fixed pool, effects run
 *    through a pooled renderer, and committed characters reuse a buffer in
 *    the service;
 *  - the frame loop runs only while something animates
 *    ([postInvalidateOnAnimation] gated by [needsFrame]); at rest this view
 *    costs 0% CPU;
 *  - animation progress is derived from `elapsedRealtime()` deltas, so it is
 *    equally smooth on 60/90/120 Hz panels.
 */
class KeyboardView(context: Context) : View(context) {

    interface Listener {
        fun commitCodePoint(cp: Int)
        fun commitText(text: String)
        fun deleteOnce()
        fun deleteWord()
        fun performEnter()
        fun currentSelectionStart(): Int
        fun setSelection(pos: Int): Boolean
        fun sendDpad(keyCode: Int, extendSelection: Boolean)
        fun openSettings()
        fun clipboardHistory(): List<String>
        fun pinnedSnippets(): List<String>
        fun togglePinned(text: String)
    }

    var listener: Listener? = null

    private val prefs: SharedPreferences = Prefs.get(context)
    private val density: Float = resources.displayMetrics.density

    // ---- settings snapshot (refreshed by applySettings) -------------------
    private var palette: Palette = Themes.build(Prefs.theme(prefs), Prefs.accent(prefs))
    private var fxEnabled = true
    private var fxRipple = true
    private var fxPopup = true
    private var fxBounce = true
    private var fxGlow = true
    private var fxTrail = true
    private var rippleCountCfg = 2
    private var rippleDurationCfg = 550
    private var rippleThicknessCfg = 5
    private var rippleRadiusCfgDp = 84
    private var rippleColorModeCfg = 0
    private var gameManual = false
    private var gameAutoPref = true
    private var gameInstantDown = true
    private var gameLightEffects = true
    private var reduceOnPowersave = true
    private var fontScalePct = 100
    private var heightScalePct = 100
    private var cornerPx = 16f * density
    private var gapPxCfg = 5f * density
    private var numberRowPref = false
    private var gesturesEnabled = true
    private var spaceSwipeLang = true
    private var doubleSpacePeriod = true
    private var autoSpacePunct = false
    private var vibrationEnabled = true
    private var vibrationStrength = 2
    private var toolbarEnabledPref = true
    private var toolbarExpandedPref = true
    private var clipboardEnabledPref = true
    private var oneHandedPref = 0

    // ---- dynamic state ------------------------------------------------------
    private var layoutId = Layouts.EN
    private var lastLetterLayout = Layouts.EN
    private var shiftState = 0 // 0 off, 1 one-shot, 2 caps lock
    private var autoGameActive = false
    private var powerSaveActive = false
    private var effectiveGame = false
    private var padMode = false
    private var clipboardOpen = false
    private var passwordField = false
    private var enterLabel = "Enter"
    private var transitionStartMs = 0L
    private var panelStartMs = 0L
    private var toolbarAnimStartMs = 0L
    private var lastSpaceMs = 0L
    private var doubleSpaceArmed = false

    // ---- geometry -----------------------------------------------------------
    private var viewW = 0
    private var viewH = 0
    private var bottomInsetPx = 0
    private var keys: Array<Key> = emptyArray()
    private var currentRows = 4
    private var rowHPx = 0f
    private var keyFontPx = 40f
    private var textLiftPx = 0f
    private var avgKeyWPx = 0f
    private var keysTopY = 0f
    private var toolbarFullPx = 0f
    private var toolbarMiniPx = 0f
    private var spaceLabel = "space"
    private var enterBgColor: Int = 0

    // one-handed animated transform
    private var oneHandScale = 1f
    private var oneHandOffsetX = 0f
    private var oneHandLastMs = 0L

    // ---- toolbar --------------------------------------------------------------
    private val tbRects = Array(TB_COUNT) { RectF() }
    private val tbLabels = arrayOf("Буфер", "Курсор", "Одна рука", "Игра", "Эффекты", "Настройки", "")
    private var tbFontPx = 30f

    // ---- clipboard panel --------------------------------------------------------
    private var chipHistory: List<String> = emptyList()
    private var chipPinned: List<String> = emptyList()
    private val chipRects = Array(MAX_CHIPS) { RectF() }
    private val chipLabels = arrayOfNulls<String>(MAX_CHIPS)
    private val chipKinds = IntArray(MAX_CHIPS)
    private val chipTexts = arrayOfNulls<String>(MAX_CHIPS)
    private var chipCount = 0
    private var chipRows = 0
    private var pinnedRowsEnd = 0
    private val clipCloseRect = RectF()
    private var clipHeaderPx = 0f
    private var clipChipHPx = 0f

    // ---- long-press alternatives panel -------------------------------------------
    private var altOpen = false
    private var altStartMs = 0L
    private val altChoices = arrayOfNulls<String>(MAX_ALT)
    private var altChoiceCount = 0
    private val altRects = Array(MAX_ALT) { RectF() }
    private val altPanelRect = RectF()
    private var altFontPx = 40f

    // ---- touch pool ---------------------------------------------------------------
    private val slots = Array(MAX_TOUCH) { TouchSlot() }
    private var lpPointerId = -1
    private var padExtendSelection = false

    // ---- effects & paints ------------------------------------------------------------
    val effects = EffectsRenderer()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val toolbarPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val toolbarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scratchRect = RectF()
    private val iconLines = FloatArray(40)
    private val mediumTypeface: Typeface = keyTextPaint.typeface

    // ---- vibration (effects precreated once) ------------------------------------------
    private val vibrator: Vibrator? = try {
        context.getSystemService(Vibrator::class.java)
    } catch (_: Exception) {
        null
    }
    private val vibLow: VibrationEffect? = VibrationEffect.createOneShot(8L, 90)
    private val vibMed: VibrationEffect? = VibrationEffect.createOneShot(14L, 170)
    private val vibHigh: VibrationEffect? = VibrationEffect.createOneShot(24L, 255)

    // ---- repeat / long-press runnables (single instances) --------------------------------
    private var repeatingBackspace = false
    private var repeatCount = 0
    private val repeatRunnable: Runnable = object : Runnable {
        override fun run() {
            if (!repeatingBackspace) return
            listener?.deleteOnce()
            repeatCount++
            var interval = 140L - repeatCount * 9L
            if (interval < 38L) interval = 38L
            postDelayed(this, interval)
        }
    }
    private val longPressRunnable: Runnable = object : Runnable {
        override fun run() {
            onLongPressFired()
        }
    }

    init {
        setWillNotDraw(false)
        isFocusable = false
        isFocusableInTouchMode = false
        clipHeaderPx = 38f * density
        clipChipHPx = 38f * density
        setOnApplyWindowInsetsListener { _, insets ->
            val newBottom = if (android.os.Build.VERSION.SDK_INT >= 30) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                // Deprecated pre-API30 path (warning only, still compiles on SDK 35).
                insets.systemWindowInsets.bottom
            }
            if (newBottom != bottomInsetPx) {
                bottomInsetPx = newBottom
                requestLayout()
            }
            insets
        }
        applySettings()
    }

    // ======================================================================
    // Public control API (called by the IME service)
    // ======================================================================

    /** Re-reads every preference and pushes the snapshot into the renderer. */
    fun applySettings() {
        fxEnabled = Prefs.fxEnabled(prefs)
        fxRipple = Prefs.fxRipple(prefs)
        fxPopup = Prefs.fxPopup(prefs)
        fxBounce = Prefs.fxBounce(prefs)
        fxGlow = Prefs.fxGlow(prefs)
        fxTrail = Prefs.fxTrail(prefs)
        rippleCountCfg = Prefs.rippleCount(prefs)
        rippleDurationCfg = Prefs.rippleDurationMs(prefs)
        rippleThicknessCfg = Prefs.rippleThicknessDp(prefs)
        rippleRadiusCfgDp = Prefs.rippleRadiusDp(prefs)
        rippleColorModeCfg = Prefs.rippleColorMode(prefs)
        gameManual = Prefs.gameManual(prefs)
        gameAutoPref = Prefs.gameAuto(prefs)
        gameInstantDown = Prefs.gameInstantDown(prefs)
        gameLightEffects = Prefs.gameLightEffects(prefs)
        reduceOnPowersave = Prefs.reduceOnPowersave(prefs)
        fontScalePct = Prefs.fontScale(prefs)
        heightScalePct = Prefs.heightScale(prefs)
        cornerPx = Prefs.cornerDp(prefs) * density
        gapPxCfg = Prefs.gapDp(prefs) * density
        numberRowPref = Prefs.numberRow(prefs)
        gesturesEnabled = Prefs.gestures(prefs)
        spaceSwipeLang = Prefs.spaceSwipeLang(prefs)
        doubleSpacePeriod = Prefs.doubleSpacePeriod(prefs)
        autoSpacePunct = Prefs.autoSpacePunct(prefs)
        vibrationEnabled = Prefs.vibration(prefs)
        vibrationStrength = Prefs.vibrationStrength(prefs)
        toolbarEnabledPref = Prefs.toolbar(prefs)
        toolbarExpandedPref = Prefs.toolbarExpanded(prefs)
        clipboardEnabledPref = Prefs.clipboard(prefs)
        if (!clipboardEnabledPref && clipboardOpen) clipboardOpen = false
        oneHandedPref = Prefs.oneHanded(prefs)
        palette = Themes.build(Prefs.theme(prefs), Prefs.accent(prefs))
        enterBgColor = (0x40 shl 24) or (palette.accent and 0xFFFFFF)

        effects.enabled = fxEnabled
        effects.rippleEnabled = fxRipple
        effects.popupEnabled = fxPopup
        effects.glowEnabled = fxGlow
        effects.trailEnabled = fxTrail
        effects.rippleCount = rippleCountCfg
        effects.rippleDurationMs = rippleDurationCfg.toLong()
        effects.rippleThicknessPx = rippleThicknessCfg * density
        effects.rippleMaxRadiusPx = rippleRadiusCfgDp * density
        effects.rippleColorMode = rippleColorModeCfg
        effects.setPopupColors(palette.popupBg, palette.keyText)
        updateReducedFlag()
        updateEffectiveGame()
        if (!fxEnabled) effects.clearAll()
        if (viewW > 0) rebuildGeometry(viewW, viewH)
        requestLayout()
        scheduleFrame()
    }

    fun setPowerSaveMode(on: Boolean) {
        if (powerSaveActive == on) return
        powerSaveActive = on
        updateReducedFlag()
        scheduleFrame()
    }

    fun setAutoGameMode(on: Boolean) {
        val effective = on && gameAutoPref
        if (autoGameActive == effective) return
        autoGameActive = effective
        updateEffectiveGame()
        requestLayout()
        scheduleFrame()
    }

    fun setEnterLabel(label: String) {
        if (label == enterLabel) return
        enterLabel = label
        if (viewW > 0) rebuildGeometry(viewW, viewH)
        invalidate()
    }

    fun setEditorContext(isPassword: Boolean) {
        passwordField = isPassword
        if (isPassword && clipboardOpen) {
            clipboardOpen = false
            requestLayout()
        }
        invalidate()
    }

    fun setInitialLetterLayout(layout: Int) {
        if (layout == Layouts.RU || layout == Layouts.EN) {
            layoutId = layout
            lastLetterLayout = layout
            if (viewW > 0) rebuildGeometry(viewW, viewH)
            invalidate()
        }
    }

    fun resetState() {
        cancelAllTouches()
        stopRepeat()
        removeCallbacks(longPressRunnable)
        lpPointerId = -1
        altOpen = false
        padMode = false
        padExtendSelection = false
        effects.clearAll()
        invalidate()
    }

    // ======================================================================
    // Measuring & geometry pre-computation
    // ======================================================================

    private fun toolbarVisiblePx(): Float = when {
        !toolbarEnabledPref -> 0f
        toolbarExpandedPref -> toolbarFullPx
        else -> toolbarMiniPx
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_PORTRAIT

    private fun desiredRowHeightPx(): Float {
        var h = 57f * density
        if (isLandscape()) h *= 0.84f
        if (effectiveGame) h *= 0.78f
        h *= heightScalePct / 100f
        return h
    }

    private fun rowsForLayout(): Int {
        var rows = 3 // letter/symbol rows
        if (numberRowPref && (layoutId == Layouts.EN || layoutId == Layouts.RU)) rows++
        return rows + 1 // bottom action row
    }

    private fun desiredHeightPx(): Int {
        toolbarFullPx = 46f * density
        toolbarMiniPx = 22f * density
        val top = toolbarVisiblePx()
        val body: Float = if (clipboardOpen) {
            clipHeaderPx + chipRows * (clipChipHPx + 8f * density) + 16f * density
        } else {
            desiredRowHeightPx() * rowsForLayout() + 10f * density
        }
        return (top + body + bottomInsetPx).toInt().coerceAtLeast(1)
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val wMode = MeasureSpec.getMode(widthSpec)
        val wSize = MeasureSpec.getSize(widthSpec)
        val width = if (wMode == MeasureSpec.UNSPECIFIED) {
            resources.displayMetrics.widthPixels
        } else {
            wSize
        }
        setMeasuredDimension(width, desiredHeightPx())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        viewW = w
        viewH = h
        if (w > 0 && h > 0) {
            // Rotation / resize: in-flight touches refer to stale geometry.
            cancelAllTouches()
            effects.clearAll()
            altOpen = false
            rebuildGeometry(w, h)
        }
    }

    private fun rebuildGeometry(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        toolbarFullPx = 46f * density
        toolbarMiniPx = 22f * density
        tbFontPx = 12.5f * density
        val tbVis = toolbarVisiblePx()
        keysTopY = tbVis
        buildToolbarRects(w.toFloat(), tbVis)
        if (clipboardOpen) {
            buildClipboardChips(w.toFloat())
            return
        }
        val defs = Layouts.build(layoutId, numberRowPref, enterLabel)
        currentRows = defs.size
        val gap = gapPxCfg
        val padX = gap
        val topPad = gap * 0.8f
        val bottomPad = gap * 0.8f + bottomInsetPx
        val availH = (h - tbVis - topPad - bottomPad).coerceAtLeast(10f)
        rowHPx = availH / currentRows
        keyFontPx = (rowHPx * 0.40f * (fontScalePct / 100f)).coerceIn(13f * density, 34f * density)
        keyTextPaint.textSize = keyFontPx
        subPaint.textSize = keyFontPx * 0.48f
        val fm = keyTextPaint.fontMetrics
        textLiftPx = -(fm.ascent + fm.descent) * 0.5f
        var totalKeys = 0
        for (row in defs) totalKeys += row.size
        if (keys.size != totalKeys) keys = Array(totalKeys) { Key() }
        spaceLabel = if (lastLetterLayout == Layouts.RU) "пробел" else "space"
        var idx = 0
        var firstCharW = 0f
        for (r in defs.indices) {
            val row = defs[r]
            var totalWeight = 0f
            for (d in row) totalWeight += d.weight
            val rowW = w - padX * 2f
            val rowY = tbVis + topPad + r * rowHPx
            var x = padX
            for (d in row) {
                val kw = rowW * d.weight / totalWeight
                val key = keys[idx]
                key.type = d.type
                key.code = d.code
                key.label = d.label
                key.upperLabel = if (Layouts.isLetterCode(d.code)) {
                    Character.toUpperCase(d.code).toString()
                } else {
                    d.label
                }
                key.subLabel = when {
                    d.type != KeyType.CHAR -> ""
                    d.code in '0'.code..'9'.code -> Layouts.shiftedCode(d.code).toChar().toString()
                    d.code == 0x435 -> "ё"
                    else -> ""
                }
                val insetX = gap * 0.5f
                val insetY = gap * 0.5f
                key.rect.set(x + insetX, rowY + insetY, x + kw - insetX, rowY + rowHPx - insetY)
                key.pressed = false
                if (d.type == KeyType.CHAR && firstCharW == 0f) firstCharW = kw
                x += kw
                idx++
            }
        }
        avgKeyWPx = if (firstCharW > 0f) firstCharW else (w / 10f)
        altFontPx = keyFontPx * 1.05f
    }

    private fun buildToolbarRects(w: Float, tbVis: Float) {
        for (r in tbRects) r.setEmpty()
        if (!toolbarEnabledPref) return
        if (!toolbarExpandedPref) {
            tbRects[TB_COLLAPSE].set(0f, 0f, w, tbVis)
            return
        }
        val gap = 6f * density
        val pad = 6f * density
        val collapseW = 38f * density
        val usable = (w - pad * 2f - gap * TB_BUTTONS - collapseW).coerceAtLeast(10f)
        val btnW = usable / TB_BUTTONS
        val top = 5f * density
        val height = tbVis - 10f * density
        for (i in 0 until TB_BUTTONS) {
            val left = pad + i * (btnW + gap)
            tbRects[i].set(left, top, left + btnW, top + height)
        }
        tbRects[TB_COLLAPSE].set(w - pad - 34f * density, top, w - pad, top + height)
    }

    // ======================================================================
    // Drawing
    // ======================================================================

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = SystemClock.elapsedRealtime()

        bgPaint.color = palette.background
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val animating = updateOneHandTransform(now)

        // Layout-switch transition (fade handled per-key alpha, slide via translate).
        val transP = transitionProgress(now)
        val slideY = if (transP < 1f) (1f - transP) * 10f * density else 0f

        drawToolbar(canvas, now)

        if (clipboardOpen) {
            drawClipboardPanel(canvas, now)
        } else if (padMode) {
            drawPad(canvas, now)
            val still = effects.hasActiveEffects(now)
            if (animating || still) postInvalidateOnAnimation()
            return
        } else {
            canvas.save()
            if (slideY != 0f) canvas.translate(0f, slideY)
            canvas.translate(oneHandOffsetX, 0f)
            canvas.scale(oneHandScale, 1f)
            effects.drawGlowLayer(canvas, now, palette.accent, cornerPx)
            drawKeys(canvas, now, transP)
            effects.drawOverLayer(canvas, now, palette.accent, palette.accent2, w)
            if (altOpen) drawAltPanel(canvas, now)
            canvas.restore()
        }

        if (animating || effects.hasActiveEffects(now) || transP < 1f || altAnimActive(now)) {
            postInvalidateOnAnimation()
        }
    }

    private fun transitionProgress(now: Long): Float {
        val elapsed = now - transitionStartMs
        if (transitionStartMs == 0L || elapsed >= TRANSITION_MS) return 1f
        val t = elapsed.toFloat() / TRANSITION_MS
        return 1f - (1f - t) * (1f - t)
    }

    private fun altAnimActive(now: Long): Boolean =
        altOpen && now - altStartMs < ALT_ANIM_MS

    private fun needsFrame(now: Long): Boolean =
        effects.hasActiveEffects(now) || transitionProgress(now) < 1f || altAnimActive(now)

    private fun scheduleFrame() {
        postInvalidateOnAnimation()
    }

    /** Exponential smoothing toward the one-handed target; returns true while moving. */
    private fun updateOneHandTransform(now: Long): Boolean {
        val targetScale = when (oneHandedPref) {
            1, 2 -> 0.74f
            else -> 1f
        }
        val targetOffset = when (oneHandedPref) {
            2 -> width * (1f - targetScale)
            else -> 0f
        }
        var dt = now - oneHandLastMs
        if (dt <= 0L) dt = 16L
        oneHandLastMs = now
        val k = (1.0 - exp(-dt.toDouble() / 110.0)).toFloat()
        val newScale = oneHandScale + (targetScale - oneHandScale) * k
        val newOffset = oneHandOffsetX + (targetOffset - oneHandOffsetX) * k
        val moving = abs(newScale - oneHandScale) > 0.0008f || abs(newOffset - oneHandOffsetX) > 0.6f
        oneHandScale = newScale
        oneHandOffsetX = newOffset
        return moving
    }

    private fun bounceScale(key: Key, now: Long): Float {
        if (!fxEnabled || !fxBounce) return 1f
        if (key.pressed) {
            val p = ((now - key.pressMs).toFloat() / 130f).coerceIn(0f, 1f)
            return 1f - 0.085f * easeOutCubic(p)
        }
        val rel = now - key.releaseMs
        if (key.releaseMs == 0L || rel >= 210L) return 1f
        val p = rel.toFloat() / 210f
        val start = 0.915f
        return start + (1f - start) * easeOutBack(p)
    }

    private fun drawKeys(canvas: Canvas, now: Long, transP: Float) {
        val fadeAlpha = (transP * 255f).toInt().coerceIn(0, 255)
        val radius = cornerPx
        for (i in keys.indices) {
            val key = keys[i]
            if (key.type == KeyType.SPACER) continue
            val r = key.rect
            // Bounce: shrink the rect toward its centre.
            val s = bounceScale(key, now)
            val cx = (r.left + r.right) * 0.5f
            val cy = (r.top + r.bottom) * 0.5f
            val hw = (r.right - r.left) * 0.5f * s
            val hh = (r.bottom - r.top) * 0.5f * s
            scratchRect.set(cx - hw, cy - hh, cx + hw, cy + hh)
            keyPaint.color = keyBackground(key)
            keyPaint.alpha = fadeAlpha
            if (palette.border != 0) {
                // 1px inset same-colour stroke look: draw slightly larger base first.
                canvas.drawRoundRect(scratchRect, radius, radius, keyPaint)
                keyPaint.color = palette.border
                keyPaint.alpha = (fadeAlpha * 0.55f).toInt()
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = 1f
                iconPaint.color = keyPaint.color
                iconPaint.alpha = keyPaint.alpha
                canvas.drawRoundRect(scratchRect, radius, radius, iconPaint)
            } else {
                canvas.drawRoundRect(scratchRect, radius, radius, keyPaint)
            }
            keyPaint.alpha = 255
            drawKeyFace(canvas, key, cx, cy, fadeAlpha)
        }
    }

    private fun keyBackground(key: Key): Int = when (key.type) {
        KeyType.ENTER -> if (key.pressed) palette.accent else enterBgColor
        KeyType.SPACE -> if (key.pressed) palette.keyBgPressed else palette.keyBgSpecial
        KeyType.SHIFT -> if (shiftState == 2) palette.accent else if (key.pressed) palette.keyBgPressed else palette.keyBgSpecial
        else -> if (key.pressed) palette.keyBgPressed else palette.keyBg
    }

    private fun drawKeyFace(canvas: Canvas, key: Key, cx: Float, cy: Float, alpha: Int) {
        when (key.type) {
            KeyType.CHAR -> {
                val label = if (shiftState != 0 && Layouts.isLetterCode(key.code)) key.upperLabel else key.label
                keyTextPaint.color = palette.keyText
                keyTextPaint.alpha = alpha
                keyTextPaint.textSize = keyFontPx
                canvas.drawText(label, cx, cy + textLiftPx, keyTextPaint)
                if (key.subLabel.isNotEmpty()) {
                    subPaint.color = palette.subText
                    subPaint.alpha = alpha
                    canvas.drawText(key.subLabel, key.rect.right - 5f * density, key.rect.top + keyFontPx * 0.62f, subPaint)
                }
            }
            KeyType.MODE, KeyType.ENTER -> {
                keyTextPaint.color = if (key.type == KeyType.ENTER && key.pressed) {
                    palette.background
                } else if (key.type == KeyType.ENTER) {
                    palette.keyText
                } else {
                    palette.subText
                }
                keyTextPaint.alpha = alpha
                keyTextPaint.textSize = keyFontPx * 0.6f
                canvas.drawText(key.label, cx, cy + textLiftPx * 0.7f, keyTextPaint)
            }
            KeyType.SPACE -> {
                keyTextPaint.color = palette.subText
                keyTextPaint.alpha = alpha
                keyTextPaint.textSize = keyFontPx * 0.42f
                canvas.drawText(spaceLabel, cx, cy + textLiftPx * 0.7f, keyTextPaint)
            }
            KeyType.SHIFT -> drawShiftIcon(canvas, key, cx, cy, alpha)
            KeyType.BACKSPACE -> drawBackspaceIcon(canvas, key, alpha)
            KeyType.GLOBE -> drawGlobeIcon(canvas, key, cx, cy, alpha)
        }
        keyTextPaint.alpha = 255
    }

    private fun drawShiftIcon(canvas: Canvas, key: Key, cx: Float, cy: Float, alpha: Int) {
        val w = key.rect.width()
        val h = key.rect.height()
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 2.4f * density
        iconPaint.color = if (shiftState != 0) palette.accent else palette.keyText
        iconPaint.alpha = alpha
        val p = iconLines
        var o = 0
        // stem
        p[o++] = cx; p[o++] = cy + h * 0.24f; p[o++] = cx; p[o++] = cy - h * 0.20f
        // head left
        p[o++] = cx; p[o++] = cy - h * 0.20f; p[o++] = cx - w * 0.16f; p[o++] = cy - h * 0.02f
        // head right
        p[o++] = cx; p[o++] = cy - h * 0.20f; p[o++] = cx + w * 0.16f; p[o++] = cy - h * 0.02f
        // base bar
        p[o++] = cx - w * 0.20f; p[o++] = cy + h * 0.24f; p[o++] = cx + w * 0.20f; p[o++] = cy + h * 0.24f
        canvas.drawLines(p, 0, o, iconPaint)
        if (shiftState == 2) {
            // Caps Lock indicator dot.
            val dotPaint = iconPaint
            dotPaint.style = Paint.Style.FILL
            canvas.drawCircle(cx, cy + h * 0.36f, 3.2f * density, dotPaint)
            dotPaint.style = Paint.Style.STROKE
        }
        iconPaint.alpha = 255
    }

    private fun drawBackspaceIcon(canvas: Canvas, key: Key, alpha: Int) {
        val r = key.rect
        val w = r.width()
        val h = r.height()
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 2.2f * density
        iconPaint.color = palette.keyText
        iconPaint.alpha = alpha
        val left = r.left + w * 0.20f
        val right = r.right - w * 0.20f
        val top = r.top + h * 0.26f
        val bottom = r.bottom - h * 0.26f
        val midY = r.top + h * 0.5f
        val p = iconLines
        var o = 0
        // outline: notch on the left
        p[o++] = left + w * 0.14f; p[o++] = top; p[o++] = right; p[o++] = top
        p[o++] = right; p[o++] = top; p[o++] = right; p[o++] = bottom
        p[o++] = right; p[o++] = bottom; p[o++] = left + w * 0.14f; p[o++] = bottom
        p[o++] = left + w * 0.14f; p[o++] = bottom; p[o++] = left; p[o++] = midY
        p[o++] = left; p[o++] = midY; p[o++] = left + w * 0.14f; p[o++] = top
        // X inside
        val cx = (left + right) * 0.5f + w * 0.04f
        val x1 = cx - w * 0.09f
        val x2 = cx + w * 0.09f
        val y1 = midY - h * 0.11f
        val y2 = midY + h * 0.11f
        p[o++] = x1; p[o++] = y1; p[o++] = x2; p[o++] = y2
        p[o++] = x1; p[o++] = y2; p[o++] = x2; p[o++] = y1
        canvas.drawLines(p, 0, o, iconPaint)
        iconPaint.alpha = 255
    }

    private fun drawGlobeIcon(canvas: Canvas, key: Key, cx: Float, cy: Float, alpha: Int) {
        val r = min(key.rect.width(), key.rect.height()) * 0.28f
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 2f * density
        iconPaint.color = palette.keyText
        iconPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, iconPaint)
        // equator
        canvas.drawLine(cx - r, cy, cx + r, cy, iconPaint)
        // meridian ellipse (two arcs, scratch rect reused)
        scratchRect.set(cx - r * 0.55f, cy - r, cx + r * 0.55f, cy + r)
        canvas.drawArc(scratchRect, -90f, 180f, false, iconPaint)
        canvas.drawArc(scratchRect, 90f, 180f, false, iconPaint)
        iconPaint.alpha = 255
    }

    private fun drawToolbar(canvas: Canvas, now: Long) {
        if (!toolbarEnabledPref) return
        val tbVis = toolbarVisiblePx()
        // Slide-in animation after expand/collapse toggles.
        val elapsed = now - toolbarAnimStartMs
        val p: Float = if (toolbarAnimStartMs == 0L || elapsed >= 200L) {
            1f
        } else {
            val t = elapsed.toFloat() / 200f
            1f - (1f - t) * (1f - t)
        }
        canvas.save()
        if (p < 1f) canvas.translate(0f, -(1f - p) * tbVis)
        toolbarPaint.color = palette.toolbarBg
        canvas.drawRect(0f, 0f, width.toFloat(), tbVis, toolbarPaint)
        if (!toolbarExpandedPref) {
            toolbarTextPaint.color = palette.subText
            toolbarTextPaint.textSize = tbFontPx
            canvas.drawText("^ Панель", width * 0.5f, tbVis * 0.5f + tbFontPx * 0.35f, toolbarTextPaint)
            canvas.restore()
            return
        }
        val radius = 10f * density
        for (i in 0 until TB_BUTTONS) {
            val rect = tbRects[i]
            if (rect.isEmpty) continue
            val active = toolbarButtonActive(i)
            toolbarPaint.color = if (active) palette.accent else palette.keyBgSpecial
            canvas.drawRoundRect(rect, radius, radius, toolbarPaint)
            toolbarTextPaint.color = if (active) palette.background else palette.keyText
            toolbarTextPaint.textSize = tbFontPx
            canvas.drawText(tbLabels[i], (rect.left + rect.right) * 0.5f, (rect.top + rect.bottom) * 0.5f + tbFontPx * 0.36f, toolbarTextPaint)
        }
        // Collapse handle (right edge strip inside the last rect area is the button itself; draw affordance text)
        val cr = tbRects[TB_COLLAPSE]
        if (!cr.isEmpty) {
            toolbarTextPaint.color = palette.subText
            toolbarTextPaint.textSize = tbFontPx
            canvas.drawText("v", (cr.left + cr.right) * 0.5f, (cr.top + cr.bottom) * 0.5f + tbFontPx * 0.36f, toolbarTextPaint)
        }
        canvas.restore()
    }

    private fun toolbarButtonActive(i: Int): Boolean = when (i) {
        TB_CLIP -> clipboardOpen
        TB_PAD -> padMode
        TB_HAND -> oneHandedPref != 0
        TB_GAME -> effectiveGame
        TB_FX -> fxEnabled
        else -> false
    }

    private fun drawPad(canvas: Canvas, now: Long) {
        val top = toolbarVisiblePx()
        val bottom = height - bottomInsetPx
        val bg = palette.keyBgSpecial
        bgPaint.color = bg
        canvas.drawRect(0f, top, width.toFloat(), bottom, bgPaint)
        // Grid (plain lines, no allocations).
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 1f
        iconPaint.color = palette.subText
        iconPaint.alpha = 90
        val step = 34f * density
        var x = step
        while (x < width) {
            canvas.drawLine(x, top + 4f * density, x, bottom - 4f * density, iconPaint)
            x += step
        }
        var y = top + step
        while (y < bottom) {
            canvas.drawLine(4f * density, y, width - 4f * density, y, iconPaint)
            y += step
        }
        iconPaint.alpha = 255
        // Centre marker.
        val cx = width * 0.5f
        val cy = (top + bottom) * 0.5f
        iconPaint.color = palette.accent
        iconPaint.strokeWidth = 2.4f * density
        canvas.drawCircle(cx, cy, 12f * density, iconPaint)
        canvas.drawLine(cx - 20f * density, cy, cx + 20f * density, cy, iconPaint)
        canvas.drawLine(cx, cy - 20f * density, cx, cy + 20f * density, iconPaint)
        keyTextPaint.color = palette.keyText
        keyTextPaint.textSize = keyFontPx * 0.62f
        canvas.drawText("← ↑ → ↓", cx, cy - 26f * density, keyTextPaint)
        keyTextPaint.color = palette.subText
        keyTextPaint.textSize = keyFontPx * 0.5f
        canvas.drawText("Трекпад: движение — курсор · второй палец — выделение", cx, bottom - 14f * density, keyTextPaint)
        // Trail on top of the pad.
        effects.drawOverLayer(canvas, now, palette.accent, palette.accent2, width.toFloat())
    }

    private fun drawClipboardPanel(canvas: Canvas, now: Long) {
        val top = toolbarVisiblePx()
        val bottom = height - bottomInsetPx
        panelPaint.color = palette.toolbarBg
        canvas.drawRect(0f, top, width.toFloat(), bottom, panelPaint)
        val padX = 10f * density
        // Header
        keyTextPaint.textAlign = Paint.Align.LEFT
        keyTextPaint.color = palette.keyText
        keyTextPaint.textSize = 15f * density
        keyTextPaint.alpha = 255
        canvas.drawText("Буфер обмена", padX, top + clipHeaderPx * 0.62f, keyTextPaint)
        // Close button
        chipPaint.color = palette.keyBgSpecial
        canvas.drawRoundRect(clipCloseRect, 10f * density, 10f * density, chipPaint)
        keyTextPaint.textAlign = Paint.Align.CENTER
        keyTextPaint.color = palette.keyText
        keyTextPaint.textSize = 13f * density
        canvas.drawText("Готово", (clipCloseRect.left + clipCloseRect.right) * 0.5f, (clipCloseRect.top + clipCloseRect.bottom) * 0.5f + 13f * density * 0.36f, keyTextPaint)
        keyTextPaint.textAlign = Paint.Align.LEFT

        if (passwordField) {
            keyTextPaint.textAlign = Paint.Align.CENTER
            keyTextPaint.color = palette.subText
            keyTextPaint.textSize = 14f * density
            canvas.drawText(
                "История скрыта в поле пароля",
                width * 0.5f,
                top + clipHeaderPx + 40f * density,
                keyTextPaint
            )
            keyTextPaint.textAlign = Paint.Align.LEFT
            return
        }
        if (chipCount == 0) {
            keyTextPaint.textAlign = Paint.Align.CENTER
            keyTextPaint.color = palette.subText
            keyTextPaint.textSize = 14f * density
            canvas.drawText(
                "Пусто. Скопируйте текст в любом приложении — он появится здесь.",
                width * 0.5f,
                top + clipHeaderPx + 40f * density,
                keyTextPaint
            )
            keyTextPaint.textAlign = Paint.Align.LEFT
            return
        }
        var y = top + clipHeaderPx
        // Section captions are drawn where their chips start (rows tracked at build).
        var rowStartY = y + 4f * density
        var currentRow = -1
        for (i in 0 until chipCount) {
            val rect = chipRects[i]
            if (rect.top != rowStartY && currentRow >= 0 && rect.top > rowStartY) {
                y = rect.top
                rowStartY = rect.top
            }
            if (currentRow == -1 || rect.top != rowStartY) {
                currentRow = i
                if (chipKinds[i] == 1 && pinnedRowsEnd == 0) { /* first pinned row */ }
            }
            val pinned = chipKinds[i] == 1
            chipPaint.color = if (pinned) palette.accent else palette.keyBg
            chipPaint.alpha = if (pinned) 200 else 255
            canvas.drawRoundRect(rect, clipChipHPx * 0.28f, clipChipHPx * 0.28f, chipPaint)
            chipPaint.alpha = 255
            keyTextPaint.color = if (pinned) palette.background else palette.keyText
            keyTextPaint.textSize = 13.5f * density
            val label = chipLabels[i] ?: continue
            canvas.drawText(label, rect.left + 10f * density, (rect.top + rect.bottom) * 0.5f + 13.5f * density * 0.36f, keyTextPaint)
        }
        keyTextPaint.color = palette.subText
        keyTextPaint.textSize = 11f * density
        canvas.drawText(
            "Тап — вставить · долгая кнопка — закрепить · бирюзовые — закреплённые",
            padX,
            bottom - 8f * density,
            keyTextPaint
        )
        keyTextPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawAltPanel(canvas: Canvas, now: Long) {
        val elapsed = now - altStartMs
        val t = if (elapsed >= ALT_ANIM_MS) 1f else {
            val u = elapsed.toFloat() / ALT_ANIM_MS
            1f - (1f - u) * (1f - u)
        }
        canvas.save()
        canvas.translate(0f, -(1f - t) * 12f * density)
        // Fake soft shadow: offset translucent rect (no shadow layer!).
        panelPaint.color = Color.BLACK
        panelPaint.alpha = (90 * t).toInt()
        scratchRect.set(
            altPanelRect.left,
            altPanelRect.top + 3f * density,
            altPanelRect.right,
            altPanelRect.bottom + 3f * density
        )
        canvas.drawRoundRect(scratchRect, 14f * density, 14f * density, panelPaint)
        panelPaint.color = palette.popupBg
        panelPaint.alpha = (255 * t).toInt()
        canvas.drawRoundRect(altPanelRect, 14f * density, 14f * density, panelPaint)
        panelPaint.alpha = 255
        keyTextPaint.color = palette.keyText
        keyTextPaint.alpha = (255 * t).toInt()
        keyTextPaint.textSize = altFontPx
        for (i in 0 until altChoiceCount) {
            val rect = altRects[i]
            chipPaint.color = palette.keyBgSpecial
            chipPaint.alpha = (255 * t).toInt()
            canvas.drawRoundRect(rect, 10f * density, 10f * density, chipPaint)
            chipPaint.alpha = 255
            val label = altChoices[i] ?: continue
            canvas.drawText(label, (rect.left + rect.right) * 0.5f, (rect.top + rect.bottom) * 0.5f + altFontPx * 0.36f, keyTextPaint)
        }
        keyTextPaint.alpha = 255
        canvas.restore()
    }

    // ======================================================================
    // Touch handling (fixed pool, no GestureDetector, no allocations)
    // ======================================================================

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val now = SystemClock.elapsedRealtime()
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                if (idx < event.pointerCount) {
                    onTouchDown(event.getPointerId(idx), event.getX(idx), event.getY(idx), now)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                var i = 0
                while (i < event.pointerCount) {
                    val slot = findSlot(event.getPointerId(i))
                    if (slot != null) onTouchMove(slot, event.getX(i), event.getY(i), now)
                    i++
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                if (idx < event.pointerCount) {
                    onTouchUp(event.getPointerId(idx), event.getX(idx), event.getY(idx), now)
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                resetState()
            }
        }
        return true
    }

    private fun findSlot(pointerId: Int): TouchSlot? {
        for (s in slots) if (s.pointerId == pointerId) return s
        return null
    }

    private fun allocSlot(pointerId: Int): TouchSlot? {
        for (s in slots) {
            if (s.pointerId == -1) {
                s.reset()
                s.pointerId = pointerId
                return s
            }
        }
        return null
    }

    private fun freeSlot(slot: TouchSlot) {
        if (slot.keyIndex >= 0 && slot.keyIndex < keys.size) {
            val key = keys[slot.keyIndex]
            // Release unless another finger still holds the same key.
            var stillHeld = false
            for (s in slots) {
                if (s !== slot && s.pointerId != -1 && s.keyIndex == slot.keyIndex) stillHeld = true
            }
            if (!stillHeld) {
                key.pressed = false
                key.releaseMs = SystemClock.elapsedRealtime()
            }
        }
        if (slot.mode == TouchSlot.MODE_PAD) {
            var anyPad = false
            for (s in slots) if (s !== slot && s.pointerId != -1 && s.mode == TouchSlot.MODE_PAD) anyPad = true
            if (!anyPad) padExtendSelection = false
        }
        if (lpPointerId == slot.pointerId) {
            removeCallbacks(longPressRunnable)
            lpPointerId = -1
        }
        slot.reset()
    }

    private fun cancelAllTouches() {
        for (s in slots) {
            if (s.pointerId == -1) continue
            if (s.keyIndex >= 0 && s.keyIndex < keys.size) {
                val key = keys[s.keyIndex]
                key.pressed = false
                key.releaseMs = SystemClock.elapsedRealtime()
            }
            s.reset()
        }
        padExtendSelection = false
        lpPointerId = -1
    }

    /** View x -> logical keyboard-content x (inverse of the one-handed transform). */
    private fun toLogicalX(viewX: Float): Float {
        val s = if (oneHandScale == 0f) 1f else oneHandScale
        return (viewX - oneHandOffsetX) / s
    }

    private fun findKeyAt(lx: Float, ly: Float): Int {
        for (i in keys.indices) {
            val key = keys[i]
            if (key.type == KeyType.SPACER) continue
            if (key.rect.containsXY(lx, ly)) return i
        }
        return -1
    }

    private fun onTouchDown(pointerId: Int, x: Float, y: Float, now: Long) {
        val slot = allocSlot(pointerId) ?: return
        slot.downX = x; slot.downY = y
        slot.lastX = x; slot.lastY = y
        slot.downMs = now
        slot.wordThreshold = 30f * density

        // 1) Open alternatives panel consumes the next tap.
        if (altOpen) {
            val lx = toLogicalX(x)
            for (i in 0 until altChoiceCount) {
                if (altRects[i].containsXY(lx, y)) {
                    slot.mode = TouchSlot.MODE_ALT
                    slot.choiceIndex = i
                    scheduleFrame()
                    return
                }
            }
            altOpen = false // tap outside: dismiss and fall through to the key below
        }

        // 2) Toolbar.
        if (toolbarEnabledPref && y < toolbarVisiblePx()) {
            if (!toolbarExpandedPref) {
                slot.mode = TouchSlot.MODE_TOOLBAR
                slot.btnId = TB_COLLAPSE
            } else {
                for (i in 0 until TB_BUTTONS) {
                    if (tbRects[i].containsXY(x, y)) {
                        slot.mode = TouchSlot.MODE_TOOLBAR
                        slot.btnId = i
                        break
                    }
                }
                if (slot.mode != TouchSlot.MODE_TOOLBAR && tbRects[TB_COLLAPSE].containsXY(x, y)) {
                    slot.mode = TouchSlot.MODE_TOOLBAR
                    slot.btnId = TB_COLLAPSE
                }
            }
            if (slot.mode == TouchSlot.MODE_TOOLBAR) {
                vibrate()
                scheduleFrame()
                return
            }
        }

        // 3) Clipboard panel chips.
        if (clipboardOpen) {
            for (i in 0 until chipCount) {
                if (chipRects[i].containsXY(x, y)) {
                    slot.mode = TouchSlot.MODE_CLIP
                    slot.refText = chipTexts[i]
                    slot.refKind = chipKinds[i]
                    scheduleLongPress(slot, LONG_PRESS_CLIP_MS)
                    vibrate()
                    scheduleFrame()
                    return
                }
            }
            if (clipCloseRect.containsXY(x, y)) {
                slot.mode = TouchSlot.MODE_TOOLBAR
                slot.btnId = TB_CLIP
                return
            }
            slot.mode = TouchSlot.MODE_NONE
            return
        }

        // 4) Cursor pad.
        if (padMode) {
            slot.mode = TouchSlot.MODE_PAD
            slot.cursorBase = listener?.currentSelectionStart() ?: -1
            var others = 0
            for (s in slots) if (s !== slot && s.pointerId != -1 && s.mode == TouchSlot.MODE_PAD) others++
            if (others > 0) padExtendSelection = true
            effects.addTrailPoint(x, y, now)
            scheduleFrame()
            return
        }

        // 5) Keys.
        val lx = toLogicalX(x)
        val keyIdx = findKeyAt(lx, y)
        if (keyIdx < 0) {
            slot.mode = TouchSlot.MODE_NONE
            return
        }
        val key = keys[keyIdx]
        slot.keyIndex = keyIdx
        slot.mode = when (key.type) {
            KeyType.SPACE -> TouchSlot.MODE_SPACE
            KeyType.BACKSPACE -> TouchSlot.MODE_BACKSPACE
            else -> TouchSlot.MODE_KEY
        }
        key.pressed = true
        key.pressMs = now
        vibrate()
        if (fxEnabled) {
            effects.spawnRipple(lx, y, now, 3)
            effects.spawnGlow(key.rect, now)
        }
        when (key.type) {
            KeyType.CHAR -> {
                if (effectiveGame && gameInstantDown) {
                    slot.committed = true
                    commitChar(key, now, lx, y)
                } else if (Layouts.alternatives(key.code) != null && !effectiveGame) {
                    scheduleLongPress(slot, LONG_PRESS_MS)
                }
            }
            KeyType.BACKSPACE -> {
                listener?.deleteOnce()
                startRepeat()
            }
            KeyType.SPACE -> {
                if (gesturesEnabled) {
                    slot.cursorBase = listener?.currentSelectionStart() ?: -1
                }
            }
            KeyType.SHIFT -> {
                if (effectiveGame && gameInstantDown) {
                    slot.handled = true
                    cycleShift()
                }
            }
            KeyType.ENTER, KeyType.GLOBE, KeyType.MODE -> {
                if (effectiveGame && gameInstantDown) {
                    slot.handled = true
                    activateSpecial(key.type)
                }
            }
        }
        scheduleFrame()
    }

    private fun onTouchMove(slot: TouchSlot, x: Float, y: Float, now: Long) {
        val dxTotal = x - slot.downX
        val dyTotal = y - slot.downY
        when (slot.mode) {
            TouchSlot.MODE_KEY -> {
                // Slide-to-retarget for character keys.
                if (slot.keyIndex >= 0 && slot.keyIndex < keys.size) {
                    val key = keys[slot.keyIndex]
                    if (key.type == KeyType.CHAR && !slot.committed) {
                        val lx = toLogicalX(x)
                        val hit = findKeyAt(lx, y)
                        if (hit >= 0 && hit != slot.keyIndex) {
                            key.pressed = false
                            key.releaseMs = now
                            slot.keyIndex = hit
                            val nk = keys[hit]
                            nk.pressed = true
                            nk.pressMs = now
                            cancelLongPressFor(slot)
                            if (Layouts.alternatives(nk.code) != null && !effectiveGame) {
                                scheduleLongPress(slot, LONG_PRESS_MS)
                            }
                            if (fxEnabled) effects.spawnGlow(nk.rect, now)
                        }
                    }
                }
                maybeAddTrail(slot, x, y, now)
            }
            TouchSlot.MODE_SPACE -> {
                if (!gesturesEnabled) return
                // Swipe UP on space: switch language (optional).
                if (spaceSwipeLang && !slot.langDone && dyTotal < -36f * density && abs(dyTotal) > abs(dxTotal)) {
                    slot.langDone = true
                    slot.consumed = true
                    cycleLanguage()
                    vibrate()
                    return
                }
                // Horizontal swipe: move cursor char by char.
                val step = max(avgKeyWPx * 0.55f, 18f * density)
                slot.accX += x - slot.lastX
                var guard = 0
                while (abs(slot.accX) >= step && guard < 8) {
                    val dir = if (slot.accX > 0f) 1 else -1
                    cursorStep(slot, dir)
                    slot.accX -= dir * step
                    slot.consumed = true
                    guard++
                }
                maybeAddTrail(slot, x, y, now)
            }
            TouchSlot.MODE_BACKSPACE -> {
                maybeAddTrail(slot, x, y, now)
                if (gesturesEnabled && dxTotal < -slot.wordThreshold) {
                    stopRepeat()
                    listener?.deleteWord()
                    slot.wordDeletes++
                    // Next word goes after another ~30dp of travel.
                    slot.wordThreshold = 30f * density * (slot.wordDeletes + 1)
                    slot.consumed = true
                    vibrate()
                }
            }
            TouchSlot.MODE_PAD -> {
                val ddx = x - slot.lastX
                val ddy = y - slot.lastY
                slot.accX += ddx
                slot.accY += ddy
                val stepX = 14f * density
                val stepY = 30f * density
                var guard = 0
                while (abs(slot.accX) >= stepX && guard < 10) {
                    val dir = if (slot.accX > 0f) 1 else -1
                    if (padExtendSelection) {
                        sendDpadStep(slot, dir)
                    } else {
                        cursorStep(slot, dir)
                    }
                    slot.accX -= dir * stepX
                    guard++
                }
                guard = 0
                while (abs(slot.accY) >= stepY && guard < 6) {
                    val dir = if (slot.accY > 0f) 1 else -1
                    listener?.sendDpad(
                        if (dir > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP,
                        padExtendSelection
                    )
                    slot.accY -= dir * stepY
                    guard++
                }
                effects.addTrailPoint(x, y, now)
                scheduleFrame()
            }
            else -> {
                // Toolbar / clipboard / alt: ignore movement.
            }
        }
        slot.lastX = x
        slot.lastY = y
    }

    private fun onTouchUp(pointerId: Int, x: Float, y: Float, now: Long) {
        val slot = findSlot(pointerId) ?: return
        val lx = toLogicalX(x)
        when (slot.mode) {
            TouchSlot.MODE_ALT -> {
                val ci = slot.choiceIndex
                if (ci in 0 until altChoiceCount) {
                    val text = altChoices[ci]
                    if (text != null) {
                        listener?.commitText(text)
                        doubleSpaceArmed = false
                    }
                }
                altOpen = false
            }
            TouchSlot.MODE_TOOLBAR -> {
                if (slot.btnId >= 0) handleToolbarButton(slot.btnId)
            }
            TouchSlot.MODE_CLIP -> {
                if (!slot.longFired) {
                    val text = slot.refText
                    if (text != null) {
                        listener?.commitText(text)
                        doubleSpaceArmed = false
                        vibrate()
                    }
                }
            }
            TouchSlot.MODE_PAD -> {
                // Cursor already moved incrementally; nothing to commit.
            }
            TouchSlot.MODE_BACKSPACE -> {
                stopRepeat()
            }
            TouchSlot.MODE_SPACE -> {
                if (!slot.consumed) {
                    commitSpace(now)
                }
            }
            TouchSlot.MODE_KEY -> {
                val keyIdx = slot.keyIndex
                if (keyIdx >= 0 && keyIdx < keys.size) {
                    val key = keys[keyIdx]
                    when (key.type) {
                        KeyType.CHAR -> {
                            if (!slot.committed && !slot.longFired) {
                                // Commit the key actually under the finger (slide typing);
                                // fall back to the originally pressed key.
                                val hit = findKeyAt(lx, y)
                                val target = if (hit >= 0 && keys[hit].type == KeyType.CHAR) keys[hit] else key
                                commitChar(target, now, lx, y)
                            }
                        }
                        KeyType.SHIFT -> if (!slot.handled) cycleShift()
                        KeyType.ENTER, KeyType.GLOBE, KeyType.MODE -> {
                            if (!slot.handled) activateSpecial(key.type)
                        }
                    }
                }
            }
        }
        freeSlot(slot)
        scheduleFrame()
    }

    private fun maybeAddTrail(slot: TouchSlot, x: Float, y: Float, now: Long) {
        if (!fxEnabled || !fxTrail) return
        val dx = x - slot.lastX
        val dy = y - slot.lastY
        if (dx * dx + dy * dy > 16f * density * density) {
            effects.addTrailPoint(toLogicalX(x), y, now)
            scheduleFrame()
        }
    }

    // ======================================================================
    // Actions
    // ======================================================================

    private fun commitChar(key: Key, now: Long, touchX: Float, touchY: Float) {
        var cp = key.code
        val shifted = shiftState != 0
        if (shifted) {
            cp = if (Layouts.isLetterCode(cp)) Character.toUpperCase(cp) else Layouts.shiftedCode(cp)
        }
        listener?.commitCodePoint(cp)
        doubleSpaceArmed = false
        if (shiftState == 1) shiftState = 0
        // Optional automatic space after sentence punctuation.
        if (autoSpacePunct && !effectiveGame && (cp == '.'.code || cp == '!'.code || cp == '?'.code)) {
            listener?.commitCodePoint(' '.code)
        }
        // Floating preview from the key itself (suppressed in game mode / reduced).
        if (fxEnabled && fxPopup && !effectiveGame) {
            val label = when {
                shifted && Layouts.isLetterCode(key.code) -> key.upperLabel
                shifted && key.subLabel.isNotEmpty() -> key.subLabel
                else -> key.label
            }
            val cx = (key.rect.left + key.rect.right) * 0.5f
            effects.spawnPopup(label, cx, key.rect.top, keyFontPx * 1.2f, now)
        }
        if (fxEnabled && effectiveGame && !gameInstantDown) {
            effects.spawnRipple(touchX, touchY, now, 1)
        }
    }

    private fun commitSpace(now: Long) {
        if (doubleSpacePeriod && doubleSpaceArmed && now - lastSpaceMs < DOUBLE_SPACE_MS) {
            // "...word..␣␣" -> replace the previous space with ". "
            listener?.deleteOnce()
            listener?.commitText(". ")
            doubleSpaceArmed = false
        } else {
            listener?.commitCodePoint(' '.code)
            doubleSpaceArmed = true
        }
        lastSpaceMs = now
    }

    private fun cycleShift() {
        shiftState = when (shiftState) {
            0 -> 1
            1 -> 2
            else -> 0
        }
        vibrate()
    }

    private fun activateSpecial(type: Int) {
        when (type) {
            KeyType.ENTER -> listener?.performEnter()
            KeyType.GLOBE -> cycleLanguage()
            KeyType.MODE -> cycleModePage()
        }
    }

    private fun cycleLanguage() {
        val target = when (layoutId) {
            Layouts.RU -> Layouts.EN
            Layouts.EN -> Layouts.RU
            else -> lastLetterLayout
        }
        if (target != layoutId) {
            layoutId = target
            lastLetterLayout = target
            shiftState = 0
            onLayoutChanged()
        }
    }

    private fun cycleModePage() {
        layoutId = when (layoutId) {
            Layouts.NUMBERS -> Layouts.SYMBOLS
            Layouts.SYMBOLS -> lastLetterLayout
            else -> Layouts.NUMBERS
        }
        shiftState = 0
        onLayoutChanged()
    }

    private fun onLayoutChanged() {
        transitionStartMs = SystemClock.elapsedRealtime()
        toolbarAnimStartMs = 0L
        resetTouchKeyPresses()
        if (viewW > 0) rebuildGeometry(viewW, viewH)
        requestLayout()
        scheduleFrame()
    }

    private fun resetTouchKeyPresses() {
        for (s in slots) {
            if (s.keyIndex >= 0 && s.keyIndex < keys.size) keys[s.keyIndex].pressed = false
        }
    }

    private fun cursorStep(slot: TouchSlot, dir: Int) {
        val base = slot.cursorBase
        if (base >= 0) {
            val next = base + dir
            if (next >= 0 && (listener?.setSelection(next) == true)) {
                slot.cursorBase = next
                return
            }
            slot.cursorBase = -1
        }
        listener?.sendDpad(if (dir > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT, false)
    }

    private fun sendDpadStep(slot: TouchSlot, dir: Int) {
        // Selection extension needs real key events with SHIFT meta.
        listener?.sendDpad(if (dir > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT, true)
        if (slot.cursorBase >= 0) slot.cursorBase += dir
    }

    private fun handleToolbarButton(id: Int) {
        when (id) {
            TB_CLIP -> {
                if (!clipboardEnabledPref) return
                if (clipboardOpen) {
                    clipboardOpen = false
                } else {
                    padMode = false
                    chipHistory = listener?.clipboardHistory() ?: emptyList()
                    chipPinned = listener?.pinnedSnippets() ?: emptyList()
                    clipboardOpen = true
                    panelStartMs = SystemClock.elapsedRealtime()
                    if (viewW > 0) buildClipboardChips(viewW.toFloat())
                }
                requestLayout()
                vibrate()
            }
            TB_PAD -> {
                padMode = !padMode
                if (padMode) clipboardOpen = false
                requestLayout()
                vibrate()
            }
            TB_HAND -> {
                val next = when (oneHandedPref) {
                    0 -> 1
                    1 -> 2
                    else -> 0
                }
                prefs.edit().putInt(Prefs.ONE_HANDED, next).apply()
                vibrate()
            }
            TB_GAME -> {
                prefs.edit().putBoolean(Prefs.GAME_MODE_MANUAL, !gameManual).apply()
                vibrate()
            }
            TB_FX -> {
                prefs.edit().putBoolean(Prefs.FX_ENABLED, !fxEnabled).apply()
                vibrate()
            }
            TB_SETTINGS -> {
                listener?.openSettings()
            }
            TB_COLLAPSE -> {
                prefs.edit().putBoolean(Prefs.TOOLBAR_EXPANDED, !toolbarExpandedPref).apply()
                toolbarAnimStartMs = SystemClock.elapsedRealtime()
                requestLayout()
                vibrate()
            }
        }
        scheduleFrame()
    }

    /** Called when the clipboard store changed (pushed by the service). */
    fun refreshClipboardPanel() {
        if (!clipboardOpen) return
        chipHistory = listener?.clipboardHistory() ?: emptyList()
        chipPinned = listener?.pinnedSnippets() ?: emptyList()
        if (viewW > 0) buildClipboardChips(viewW.toFloat())
        requestLayout()
        invalidate()
    }

    private fun buildClipboardChips(w: Float) {
        chipCount = 0
        chipRows = 0
        pinnedRowsEnd = 0
        val padX = 10f * density
        val gap = 8f * density
        val top = toolbarVisiblePx() + clipHeaderPx + 6f * density
        // Close button in the header.
        val closeW = 86f * density
        clipCloseRect.set(w - padX - closeW, toolbarVisiblePx() + 7f * density, w - padX, toolbarVisiblePx() + clipHeaderPx - 7f * density)
        if (passwordField) {
            chipRows = 1
            return
        }
        chipPaint.textSize = 13.5f * density
        var x = padX
        var y = top
        var col = 0
        // Panel never grows past ~5 chip rows: IME windows are height-capped by the system.
        val maxBottom = top + MAX_CLIP_ROWS * (clipChipHPx + gap)
        // Pinned first.
        for (text in chipPinned) {
            if (chipCount >= MAX_CHIPS) break
            val label = ellipsize(text, 26)
            val textW = chipPaint.measureText(label)
            val cw = textW + 20f * density
            if (x + cw > w - padX && x > padX) {
                x = padX
                y += clipChipHPx + gap
                col = 0
            }
            if (y + clipChipHPx > maxBottom) break
            chipRects[chipCount].set(x, y, x + cw, y + clipChipHPx)
            chipLabels[chipCount] = label
            chipTexts[chipCount] = text
            chipKinds[chipCount] = 1
            chipCount++
            x += cw + gap
            col++
    x = padX
            y += clipChipHPx + gap
            col = 0
        }
        for (text in chipHistory) {
            if (chipCount >= MAX_CHIPS) break
            if (chipPinned.contains(text)) continue
            val label = ellipsize(text, 26)
            val textW = chipPaint.measureText(label)
            val cw = textW + 20f * density
            if (x + cw > w - padX && x > padX) {
                x = padX
                y += clipChipHPx + gap
                col = 0
            }
            if (y + clipChipHPx > maxBottom) break
            chipRects[chipCount].set(x, y, x + cw, y + clipChipHPx)
            chipLabels[chipCount] = label
            chipTexts[chipCount] = text
            chipKinds[chipCount] = 0
            chipCount++
            x += cw + gap
            col++
        }
        chipRows = if (chipCount == 0) 1 else {
            var rows = 1
            var prevTop = chipRects[0].top
            for (i in 1 until chipCount) {
                if (chipRects[i].top > prevTop) {
                    rows++
                    prevTop = chipRects[i].top
                }
            }
            rows
        }
    }

    private fun ellipsize(text: String, maxChars: Int): String {
        val flat = text.replace('\n', ' ').replace('\r', ' ')
        return if (flat.length <= maxChars) flat else flat.substring(0, maxChars - 1) + "…"
    }

    // ---- long press -----------------------------------------------------------

    private fun scheduleLongPress(slot: TouchSlot, delayMs: Long) {
        removeCallbacks(longPressRunnable)
        lpPointerId = slot.pointerId
        postDelayed(longPressRunnable, delayMs)
    }

    private fun cancelLongPressFor(slot: TouchSlot) {
        if (lpPointerId == slot.pointerId) {
            removeCallbacks(longPressRunnable)
            lpPointerId = -1
        }
    }

    private fun onLongPressFired() {
        val slot = findSlot(lpPointerId) ?: return
        lpPointerId = -1
        when (slot.mode) {
            TouchSlot.MODE_KEY -> {
                if (slot.committed || slot.keyIndex !in keys.indices) return
                val key = keys[slot.keyIndex]
                if (key.type != KeyType.CHAR) return
                val alts = Layouts.alternatives(key.code) ?: return
                openAltPanel(slot, key, alts)
            }
            TouchSlot.MODE_CLIP -> {
                val text = slot.refText ?: return
                slot.longFired = true
                listener?.togglePinned(text)
                vibrate()
                chipHistory = listener?.clipboardHistory() ?: emptyList()
                chipPinned = listener?.pinnedSnippets() ?: emptyList()
                if (viewW > 0) buildClipboardChips(viewW.toFloat())
                requestLayout()
                scheduleFrame()
            }
        }
    }

    private fun openAltPanel(slot: TouchSlot, key: Key, alternatives: String) {
        altChoiceCount = 0
        var i = 0
        while (i < alternatives.length && altChoiceCount < MAX_ALT) {
            val cp = alternatives.codePointAt(i)
            altChoices[altChoiceCount] = String(Character.toChars(cp))
            i += Character.charCount(cp)
            altChoiceCount++
        }
        if (altChoiceCount == 0) return
        val choiceW = 46f * density
        val choiceH = 50f * density
        val pad = 6f * density
        val panelW = altChoiceCount * choiceW + pad * 2f + (altChoiceCount - 1) * 4f * density
        val panelH = choiceH + pad * 2f
        val w = width.toFloat()
        var left = (key.rect.left + key.rect.right) * 0.5f - panelW * 0.5f
        if (left < 4f * density) left = 4f * density
        if (left + panelW > w - 4f * density) left = (w - 4f * density - panelW).coerceAtLeast(4f * density)
        var top = key.rect.top - panelH - 8f * density
        val minTop = toolbarVisiblePx() + 4f * density
        if (top < minTop) top = key.rect.bottom + 8f * density
        if (top + panelH > height - bottomInsetPx - 4f * density) {
            top = (height - bottomInsetPx - 4f * density - panelH).coerceAtLeast(minTop)
        }
        altPanelRect.set(left, top, left + panelW, top + panelH)
        for (c in 0 until altChoiceCount) {
            val cx = left + pad + c * (choiceW + 4f * density)
            altRects[c].set(cx, top + pad, cx + choiceW, top + pad + choiceH)
        }
        altOpen = true
        altStartMs = SystemClock.elapsedRealtime()
        slot.mode = TouchSlot.MODE_ALT
        slot.choiceIndex = -1
        vibrate()
        scheduleFrame()
    }

    // ---- repeat (backspace hold) --------------------------------------------------

    private fun startRepeat() {
        stopRepeat()
        repeatingBackspace = true
        repeatCount = 0
        postDelayed(repeatRunnable, REPEAT_INITIAL_MS)
    }

    private fun stopRepeat() {
        repeatingBackspace = false
        removeCallbacks(repeatRunnable)
    }

    // ---- misc helpers -------------------------------------------------------------

    private fun updateReducedFlag() {
        val byPower = powerSaveActive && reduceOnPowersave
        val byGame = effectiveGame && gameLightEffects
        effects.reduced = byPower || byGame
    }

    private fun updateEffectiveGame() {
        val was = effectiveGame
        effectiveGame = gameManual || autoGameActive
        updateReducedFlag()
        if (was != effectiveGame) {
            if (effectiveGame) {
                altOpen = false
                removeCallbacks(longPressRunnable)
                lpPointerId = -1
            }
            if (viewW > 0) rebuildGeometry(viewW, viewH)
            requestLayout()
        }
    }

    private fun vibrate() {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        val effect = when (vibrationStrength) {
            1 -> vibLow
            3 -> vibHigh
            else -> vibMed
        } ?: return
        try {
            v.vibrate(effect)
        } catch (_: Exception) {
            // Vibration is best-effort (some OEMs block it in IME processes).
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        resetState()
    }

    companion object {
        const val MAX_TOUCH = 10
        const val MAX_ALT = 12
        const val MAX_CHIPS = 40
        const val MAX_CLIP_ROWS = 5
        const val TB_CLIP = 0
        const val TB_PAD = 1
        const val TB_HAND = 2
        const val TB_GAME = 3
        const val TB_FX = 4
        const val TB_SETTINGS = 5
        const val TB_COLLAPSE = 6
        const val TB_BUTTONS = 6
        const val TB_COUNT = 7
        private const val LONG_PRESS_MS = 380L
        private const val LONG_PRESS_CLIP_MS = 450L
        private const val REPEAT_INITIAL_MS = 380L
        private const val DOUBLE_SPACE_MS = 550L
        private const val TRANSITION_MS = 190L
        private const val ALT_ANIM_MS = 170L
    }
}

private fun easeOutCubic(t: Float): Float {
    val u = 1f - t
    return 1f - u * u * u
}

private fun easeOutBack(t: Float): Float {
    val u = t - 1f
    val s = 1.70158f
    return 1f + (s + 1f) * u * u * u + s * u * u
}
eOutBack(t: Float): Float {
    val u = t - 1f
    val s = 1.70158f
    return 1f + (s + 1f) * u * u * u + s * u * u
}
