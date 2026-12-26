package com.pcdeck.boost

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class BoostSettings(
    val profile: String = "balance",
    val renderScale: Int = 100,
    val fpsLimit: Int = 0,
    val upscaleFilter: String = "bilinear",
    val keepScreenOn: Boolean = true,
    val immersive: Boolean = true,
    val gestureGuard: Boolean = true,
    val lockRotation: Boolean = false,
    val dnd: Boolean = false
)

object GameBoost {

    fun applyToActivity(activity: Activity, settings: BoostSettings) {
        val window = activity.window
        if (settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (settings.immersive) {
            val decor = activity.window.decorView
            @Suppress("DEPRECATION")
            decor.systemUiVisibility =
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        if (settings.gestureGuard && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val decor = activity.window.decorView
                val w = decor.width
                val h = decor.height
                val rects = listOf(
                    android.graphics.Rect(0, 0, 24, h),
                    android.graphics.Rect(w - 24, 0, w, h),
                    android.graphics.Rect(0, 0, w, 24)
                )
                decor.systemGestureExclusionRects = rects
            } catch (_: Exception) { }
        }
    }

    fun setDnd(context: Context, enabled: Boolean): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!nm.isNotificationPolicyAccessGranted) return false
            val filter = if (enabled) {
                android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
            return true
        }
        return false
    }

    fun isDndGranted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) nm.isNotificationPolicyAccessGranted else false
    }

    fun isPowerSave(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isPowerSaveMode ?: false
    }

    fun thermalStatus(context: Context): Int {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return -1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                pm.javaClass.getMethod("getThermalStatus").invoke(pm) as? Int ?: 0
            } catch (_: Exception) { 0 }
        } else -1
    }

    fun thermalLabel(status: Int): String = when (status) {
        0 -> "Normal"
        1 -> "Light"
        2 -> "Moderate"
        3 -> "Severe"
        4 -> "Critical"
        5 -> "Shutdown"
        6 -> "Thermal shutdown"
        else -> "Unknown"
    }

    fun renderScaleToDpr(scale: Int): Double = scale / 100.0

    fun webViewScaleJs(scale: Int, filter: String): String {
        val dpr = renderScaleToDpr(scale)
        val smoothing = if (filter == "nearest") "image-rendering:pixelated;" else "image-rendering:auto;"
        return """
            (function(){
              try {
                Object.defineProperty(window, 'devicePixelRatio', {get: function(){ return $dpr; }});
                var style = document.createElement('style');
                style.id = 'pcdeck-scale';
                style.textContent = 'canvas{ $smoothing }';
                document.head.appendChild(style);
                window.dispatchEvent(new Event('resize'));
              } catch(e) {}
            })();
        """.trimIndent()
    }

    fun fpsDelayMs(fpsLimit: Int): Long = if (fpsLimit <= 0) 0L else (1000L / fpsLimit)

    val RESOLUTION_PRESETS = listOf(
        100 to "100% (Native)",
        85 to "85%",
        75 to "75%",
        60 to "60%",
        50 to "50%"
    )

    val FPS_PRESETS = listOf(0, 30, 45, 60, 90, 120)

    fun profileDefaults(profile: String): BoostSettings = when (profile) {
        "economy" -> BoostSettings(profile = "economy", renderScale = 60, fpsLimit = 30)
        "max" -> BoostSettings(profile = "max", renderScale = 100, fpsLimit = 0)
        else -> BoostSettings(profile = "balance", renderScale = 85, fpsLimit = 60)
    }
}

class ShizukuHelper(private val context: Context) {

    fun isAvailable(): Boolean {
        return try {
            context.packageManager.getPackageInfo("rikka.shizuku", 0)
            // Real check via reflection: Shizuku.getVersion / binder state.
            // If the API class is absent we still report package presence,
            // but resolution changes require the binder — verified below.
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val ping = clazz.getMethod("pingBinder")
            ping.invoke(null) as? Boolean ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val m = clazz.getMethod("checkSelfPermission")
            m.invoke(null) as? Boolean ?: false
        } catch (_: Exception) { false }
    }

    fun requestPermission() {
        try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val m = clazz.getMethod("requestPermission", Int::class.javaPrimitiveType)
            m.invoke(null, 1001)
        } catch (_: Exception) { }
    }

    fun runCommand(command: String): String {
        return try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val newProcess = clazz.getMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            val proc = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
            if (proc == null) return ""
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out
        } catch (_: Exception) { "" }
    }

    fun setResolution(width: Int, height: Int, density: Int, scope: CoroutineScope): Job {
        return scope.launch(Dispatchers.IO) {
            val prev = runCommand("wm size")
            runCommand("wm size ${width}x${height}")
            if (density > 0) runCommand("wm density $density")
            delay(10_000)
            // Mandatory 10s auto-revert without confirmation.
            runCommand("wm size reset")
            runCommand("wm density reset")
            prev.length
        }
    }

    fun setRefreshRate(hz: Int, scope: CoroutineScope): Job {
        return scope.launch(Dispatchers.IO) {
            runCommand("cmd display set-refresh-rate $hz")
            delay(10_000)
            runCommand("cmd display reset-refresh-rate")
        }
    }
}
