package com.aurakeyboard

import android.graphics.RectF

/** X-overlap aware hit test helpers kept allocation-free. */
internal fun RectF.containsXY(x: Float, y: Float): Boolean =
    x >= left && x < right && y >= top && y < bottom
