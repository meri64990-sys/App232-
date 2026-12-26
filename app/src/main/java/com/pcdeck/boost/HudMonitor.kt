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

    Box(
        modifier = modifier
            .background(Color(0xCC0B0D12), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HudItem("FPS", String.format("%.0f", state.fps))
                HudItem("1% low", String.format("%.0f", state.low1Pct))
                HudItem("Frame", String.format("%.1f ms", state.frametimeMs))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HudItem("RAM", "${state.ramUsedMb}/${state.ramTotalMb} MB")
                HudItem("Batt", String.format("%.1f°C%s", state.batteryTempC, if (state.charging) " ⚡" else ""))
                HudItem("Thermal", GameBoost.thermalLabel(state.thermal))
            }
            Canvas(Modifier.size(width = 220.dp, height = 36.dp)) {
                if (frameTimes.isEmpty()) return@Canvas
                val max = (frameTimes.maxOrNull() ?: 16.0).coerceAtLeast(16.0)
                val step = size.width / frameTimes.size
                for (i in frameTimes.indices) {
                    val v = frameTimes[i]
                    val h = (v / max * size.height).toFloat()
                    drawRect(
                        color = if (v > 33.0) Color(0xFFF87171) else if (v > 20.0) Color(0xFFFBBF24) else Color(0xFF34D399),
                        topLeft = androidx.compose.ui.geometry.Offset(i * step, size.height - h),
                        size = androidx.compose.ui.geometry.Size(step * 0.8f, h)
                    )
                }
            }
            Text(tr("Frametime sparkline"),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp
            )
        }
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
