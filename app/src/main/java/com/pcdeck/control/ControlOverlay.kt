package com.pcdeck.control

import com.pcdeck.ui.tr
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

@Composable
fun ControlOverlay(
    profile: ControlProfile,
    visible: Boolean,
    onKey: (String, Boolean) -> Unit,
    onMove: (Float, Float) -> Unit,
    onMouseMove: (Float, Float) -> Unit,
    onWheel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val context = LocalContext.current
    BoxWithConstraints(modifier = modifier) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        // Joystick (bottom-left)
        Joystick(
            radius = profile.joystickRadius,
            deadZone = profile.deadZone,
            sensitivity = profile.sensitivity,
            autoSprint = profile.autoSprint,
            onMove = onMove,
            onKey = onKey,
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 24.dp, y = (-24).dp)
        )
        // Trackpad (right side, above buttons)
        Trackpad(
            sensitivity = profile.trackpadSensitivity,
            invertY = profile.invertY,
            onMouseMove = onMouseMove,
            modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-16).dp, y = (-40).dp)
        )
        // Action buttons
        for (btn in profile.buttons) {
            val px = btn.x * maxW
            val py = btn.y * maxH
            ActionButton(
                button = btn,
                haptic = profile.haptic,
                onKey = onKey,
                modifier = Modifier.offset(x = (px - btn.size / 2).dp, y = (py - btn.size / 2).dp)
            )
        }
        // Quick Wheel button (top-right)
        var wheelOpen by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-16).dp, y = 16.dp)
                .size(56.dp)
                .background(Color(0x5522D3EE), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { wheelOpen = !wheelOpen }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(tr("◎"), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (wheelOpen) {
            QuickWheel(
                keys = profile.wheelKeys,
                onPick = { k -> onWheel(k); wheelOpen = false },
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 84.dp)
            )
        }
        // Gyro
        if (profile.gyroEnabled) {
            GyroAim(
                sensitivity = profile.gyroSensitivity,
                onMouseMove = onMouseMove,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-16).dp, y = (-16).dp)
            )
        }
    }
}

@Composable
private fun Joystick(
    radius: Float,
    deadZone: Float,
    sensitivity: Float,
    autoSprint: Boolean,
    onMove: (Float, Float) -> Unit,
    onKey: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val rPx = with(density) { radius.toDp().toPx() }
    Box(
        modifier = modifier
            .size((radius * 2).dp)
            .pointerInput(radius, deadZone, sensitivity) {
                detectDragGestures(
                    onDragStart = { active = true },
                    onDragEnd = {
                        active = false
                        knob = Offset.Zero
                        onMove(0f, 0f)
                        onKey("ShiftLeft", false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > rPx) next * (rPx / dist) else next
                        knob = clamped
                        val nx = clamped.x / rPx
                        val ny = clamped.y / rPx
                        val mag = hypot(nx, ny)
                        if (mag < deadZone) {
                            onMove(0f, 0f)
                        } else {
                            val curve = mag * sensitivity
                            val scale = if (mag > 0) curve / mag else 0f
                            onMove(nx * scale, ny * scale)
                            if (autoSprint && mag > 0.85f) onKey("ShiftLeft", true)
                            else onKey("ShiftLeft", false)
                        }
                    }
                )
            }
    ) {
        Canvas(Modifier.size((radius * 2).dp)) {
            drawCircle(color = Color(0x33222222), radius = size.minDimension / 2)
            drawCircle(color = Color(0x6622D3EE), radius = size.minDimension / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
        }
        val knobOffset = if (active) knob else Offset.Zero
        Box(
            modifier = Modifier
                .size(56.dp)
                .align(Alignment.Center)
                .offset(x = with(density) { knobOffset.x.toDp() }, y = with(density) { knobOffset.y.toDp() })
                .background(Color(0xAA22D3EE), CircleShape)
        )
    }
}

@Composable
private fun Trackpad(
    sensitivity: Float,
    invertY: Boolean,
    onMouseMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 140.dp, height = 110.dp)
            .background(Color(0x22222222), CircleShape)
            .pointerInput(sensitivity, invertY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val dx = dragAmount.x * sensitivity
                    val dy = dragAmount.y * sensitivity * if (invertY) -1f else 1f
                    onMouseMove(dx, dy)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(tr("CAM"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
    }
}

@Composable
private fun ActionButton(
    button: ControlButton,
    haptic: Boolean,
    onKey: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    var toggled by remember { mutableStateOf(false) }
    val vibrator = remember { context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator }
    fun buzz() {
        if (!haptic) return
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) { }
    }
    LaunchedEffect(button.mode, pressed, toggled) {
        if (button.mode == ButtonMode.TURBO && (pressed || toggled)) {
            while (true) {
                onKey(button.key, true)
                delay((1000 / button.turboHz.coerceAtLeast(1)).toLong())
                onKey(button.key, false)
                delay((1000 / button.turboHz.coerceAtLeast(1)).toLong())
            }
        }
    }
    Box(
        modifier = modifier
            .size(button.size.dp)
            .background(
                if (pressed || toggled) Color(0xCC22D3EE) else Color(0x6622D3EE),
                CircleShape
            )
            .pointerInput(button.id, button.mode) {
                detectTapGestures(
                    onPress = {
                        buzz()
                        when (button.mode) {
                            ButtonMode.HOLD -> {
                                pressed = true
                                onKey(button.key, true)
                                tryAwaitRelease()
                                pressed = false
                                onKey(button.key, false)
                            }
                            ButtonMode.TOGGLE -> {
                                toggled = !toggled
                                onKey(button.key, toggled)
                            }
                            ButtonMode.TURBO -> {
                                toggled = !toggled
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(button.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun QuickWheel(
    keys: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(180.dp)) {
        Canvas(Modifier.size(180.dp)) {
            drawCircle(color = Color(0xDD141821), radius = size.minDimension / 2)
            drawCircle(color = Color(0xFF22D3EE), radius = size.minDimension / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
        }
        val n = keys.size.coerceAtLeast(1)
        for (i in keys.indices) {
            val angle = (i * 360.0 / n - 90.0) * Math.PI / 180.0
            val cx = 90f + 62f * kotlin.math.cos(angle).toFloat()
            val cy = 90f + 62f * kotlin.math.sin(angle).toFloat()
            Box(
                modifier = Modifier
                    .offset(x = (cx - 22).dp, y = (cy - 22).dp)
                    .size(44.dp)
                    .background(Color(0xFF1B202C), CircleShape)
                    .pointerInput(keys[i]) {
                        detectTapGestures { onPick(keys[i]) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(keys[i], color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GyroAim(
    sensitivity: Float,
    onMouseMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var trigger by remember { mutableStateOf(false) }
    var calibrated by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf<FloatArray?>(null) }
    var last by remember { mutableStateOf<FloatArray?>(null) }
    DisposableEffect(context, trigger, calibrated) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!trigger || sensor == null) return
                val x = event.values[0]
                val y = event.values[1]
                if (!calibrated) {
                    base = floatArrayOf(x, y)
                    calibrated = true
                    return
                }
                val b = base ?: return
                val l = last ?: floatArrayOf(x, y)
                val dx = (x - b[0] - (l[0] - b[0])) * sensitivity * 120f
                val dy = (y - b[1] - (l[1] - b[1])) * sensitivity * 120f
                last = floatArrayOf(x, y)
                if (dx != 0f || dy != 0f) onMouseMove(dx, dy)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (trigger && sm != null && sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }
    Box(
        modifier = modifier
            .size(56.dp)
            .background(if (trigger) Color(0xCC10B981) else Color(0x6610B981), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { trigger = !trigger }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(tr("GYRO"), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

fun joystickToWasd(x: Float, y: Float): Map<String, Boolean> {
    val out = mutableMapOf<String, Boolean>()
    out["KeyW"] = y < -0.3f
    out["KeyS"] = y > 0.3f
    out["KeyA"] = x < -0.3f
    out["KeyD"] = x > 0.3f
    return out
}

fun angleFromJoystick(x: Float, y: Float): Double = atan2(y.toDouble(), x.toDouble())

fun magnitude(x: Float, y: Float): Float = sqrt(x * x + y * y)
