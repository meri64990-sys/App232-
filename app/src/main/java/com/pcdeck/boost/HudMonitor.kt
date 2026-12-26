package com.pcdeck.boost

import com.pcdeck.ui.tr
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class HudState(
    val fps: Double = 0.0,
    val frametimeMs: Double = 0.0,
    val low1Pct: Double = 0.0,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 0,
    val batteryTempC: Double = 0.0,
    val charging: Boolean = false,
    val thermal: Int = 0,
    val peakTempC: Double = 0.0
)

@Composable
fun HudMonitor(
    running: Boolean,
    fpsLimit: Int,
    onStats: (HudState) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(HudState()) }
    val frameTimes = remember { mutableStateListOf<Double>() }
    val peakTemp = remember { mutableFloatStateOf(0f) }

    DisposableEffect(running, fpsLimit) {
        if (!running) return@DisposableEffect onDispose {}
        var lastNanos = 0L
        var lastFrameNanos = 0L
        var frameCount = 0
        var fpsWindowStart = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastNanos != 0L) {
                    val dt = (frameTimeNanos - lastNanos) / 1_000_000.0
                    frameTimes.add(dt)
                    if (frameTimes.size > 120) frameTimes.removeAt(0)
                    // FPS limiter: skip frames to enforce pacing.
                    if (fpsLimit > 0) {
                        val target = 1_000_000_000L / fpsLimit
                        if (frameTimeNanos - lastFrameNanos < target) {
                            Choreographer.getInstance().postFrameCallback(this)
                            return
                        }
                        lastFrameNanos = frameTimeNanos
                    }
                    frameCount++
                    if (fpsWindowStart == 0L) fpsWindowStart = frameTimeNanos
                    val elapsed = (frameTimeNanos - fpsWindowStart) / 1_000_000_000.0
                    if (elapsed >= 0.5) {
                        val fps = frameCount / elapsed
                        val sorted = frameTimes.sorted()
                        val lowIdx = ((sorted.size * 0.01).toInt()).coerceAtLeast(0)
                        val worst = sorted.getOrNull(sorted.size - 1 - lowIdx) ?: dt
                        val low1 = if (worst > 0) 1000.0 / worst else fps
                        state = state.copy(fps = fps, frametimeMs = dt, low1Pct = low1)
                        frameCount = 0
                        fpsWindowStart = frameTimeNanos
                    }
                }
                lastNanos = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(callback)
        onDispose {
            Choreographer.getInstance().removeFrameCallback(callback)
        }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val totalMb = if (mi.totalMem > 0) mi.totalMem / (1024 * 1024) else 0
            val usedMb = if (mi.totalMem > 0) (mi.totalMem - mi.availMem) / (1024 * 1024) else 0
            val batteryIntent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = tempTenths / 10.0
            if (tempC > peakTemp.floatValue) peakTemp.floatValue = tempC.toFloat()
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try { pm?.javaClass?.getMethod("getThermalStatus")?.invoke(pm) as? Int ?: 0 } catch (_: Exception) { 0 }
            } else 0
            state = state.copy(
                ramUsedMb = usedMb, ramTotalMb = totalMb,
                batteryTempC = tempC, charging = charging,
                thermal = thermal, peakTempC = peakTemp.floatValue.toDouble()
            )
            onStats(state)
            delay(500)
        }
    }

    val accent = Color(0xFF22D3EE)
    var expanded by remember { mutableStateOf(true) }
    var offset by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset(0, 0)) }
    val fpsColor = when {
        state.fps >= 55 -> Color(0xFF34D399)
        state.fps >= 35 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }
    val tempColor = when {
        state.batteryTempC >= 43 -> Color(0xFFF87171)
        state.batteryTempC >= 38 -> Color(0xFFFBBF24)
        else -> Color(0xFF34D399)
    }
    Box(
        modifier = modifier
            .offset { offset }
            .clip(RoundedCornerShape(if (expanded) 18.dp else 22.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xE60E1218), Color(0xD90A0D12))
                )
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(if (expanded) 18.dp else 22.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offset = androidx.compose.ui.unit.IntOffset(
                        offset.x + dragAmount.x.toInt(),
                        offset.y + dragAmount.y.toInt()
                    )
                }
            }
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (!expanded) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(fpsColor)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    String.format("%.0f", state.fps),
                    color = fpsColor, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                Text(" fps", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column {
                        Text(
                            String.format("%.0f", state.fps),
                            color = fpsColor, fontSize = 22.sp, fontWeight = FontWeight.Black
                        )
                        Text("FPS", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.size(14.dp))
                    Column {
                        Text(
                            String.format("%.0f", state.low1Pct),
                            color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Bold
                        )
                        Text("1% LOW", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.size(14.dp))
                    Column {
                        Text(
                            String.format("%.1f", state.frametimeMs),
                            color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Bold
                        )
                        Text("MS", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                }
                Canvas(Modifier.size(width = 172.dp, height = 30.dp)) {
                    if (frameTimes.isEmpty()) return@Canvas
                    val max = (frameTimes.maxOrNull() ?: 16.0).coerceAtLeast(20.0)
                    val step = size.width / frameTimes.size
                    for (i in frameTimes.indices) {
                        val v = frameTimes[i]
                        val h = (v / max * size.height).toFloat().coerceAtLeast(2f)
                        drawRoundRect(
                            color = if (v > 33.0) Color(0xFFF87171)
                            else if (v > 20.0) Color(0xFFFBBF24) else accent,
                            topLeft = androidx.compose.ui.geometry.Offset(i * step, size.height - h),
                            size = androidx.compose.ui.geometry.Size(
                                (step * 0.7f).coerceAtLeast(1.5f), h
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudPill(
                        String.format("%.0f°C", state.batteryTempC) + (if (state.charging) " ⚡" else ""),
                        tempColor
                    )
                    HudPill(
                        ((state.ramUsedMb / 1024.0)).let { String.format("%.1f", it) } + "/" +
                            ((state.ramTotalMb / 1024.0)).let { String.format("%.0f", it) } + " GB",
                        Color(0xFFA5B4FC)
                    )
                    if (state.thermal >= 2) {
                        HudPill(tr("HOT"), Color(0xFFF87171))
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPill(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HudItem(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

fun batteryTempC(context: Context): Double {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    return tenths / 10.0
}

fun ramInfo(context: Context): Pair<Long, Long> {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(mi)
    val total = mi.totalMem / (1024 * 1024)
    val used = (mi.totalMem - mi.availMem) / (1024 * 1024)
    return Pair(used, total)
}

fun fpsFromFrameTimes(times: List<Double>): Double {
    if (times.isEmpty()) return 0.0
    val avg = times.average()
    return if (avg > 0) 1000.0 / avg else 0.0
}

fun low1Pct(times: List<Double>): Double {
    if (times.isEmpty()) return 0.0
    val sorted = times.sorted()
    val idx = ((sorted.size * 0.01).toInt()).coerceAtLeast(0)
    val worst = sorted.getOrNull(sorted.size - 1 - idx) ?: return 0.0
    return if (worst > 0) 1000.0 / worst else 0.0
}

fun formatFps(v: Double): String = v.roundToInt().toString()
