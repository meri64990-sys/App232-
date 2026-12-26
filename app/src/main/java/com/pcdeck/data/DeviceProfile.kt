package com.pcdeck.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.view.WindowManager

/**
 * Honest device profiling: what this phone actually has, and what boost preset fits it.
 * Nothing is overclocked or faked — the numbers come from the platform APIs only.
 */
data class DeviceProfile(
    val model: String,
    val manufacturer: String,
    val chipset: String,
    val abi: String,
    val cores: Int,
    val ramGb: Double,
    val refreshHz: Int,
    val screenWidth: Int,
    val screenHeight: Int,
    val dpi: Int,
    val androidRelease: String
) {
    /** low / mid / high — based on real RAM, cores and screen. */
    val tier: String
        get() = when {
            ramGb >= 7.5 && cores >= 8 -> "high"
            ramGb >= 5.5 && cores >= 6 -> "high"
            ramGb >= 3.5 && cores >= 6 -> "mid"
            ramGb >= 2.5 -> "mid"
            else -> "low"
        }

    val tierLabel: String
        get() = when (tier) {
            "high" -> "MAX"
            "mid" -> "BALANCE"
            else -> "ECONOMY"
        }

    val recommendedProfile: String
        get() = when (tier) {
            "high" -> "max"
            "mid" -> "balance"
            else -> "economy"
        }

    /** Render scale that keeps this device comfortably above 45 FPS in WebView games. */
    val recommendedRenderScale: Int
        get() {
            val bigScreen = screenHeight >= 2200
            return when (tier) {
                "high" -> if (refreshHz >= 90 && bigScreen) 85 else 100
                "mid" -> if (bigScreen) 75 else 85
                else -> if (bigScreen) 60 else 75
            }
        }

    val recommendedFpsLimit: Int
        get() = when (tier) {
            "high" -> if (refreshHz >= 120) 120 else 60
            "mid" -> 60
            else -> 30
        }

    val summary: String
        get() = "$cores× ${chipset.ifBlank { abi }} · ${
            String.format("%.1f", ramGb)
        } GB RAM · ${screenWidth}×${screenHeight} · ${refreshHz} Hz"
}

object DeviceProfiler {

    fun detect(context: Context): DeviceProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        var totalRamGb = 0.0
        if (am != null) {
            am.getMemoryInfo(memInfo)
            totalRamGb = memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        }
        if (totalRamGb <= 0.0) totalRamGb = 2.0

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        var width = 0
        var height = 0
        var dpi = 0
        var refresh = 60
        if (wm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val metrics = wm.currentWindowMetrics.bounds
                width = metrics.width()
                height = metrics.height()
            } else {
                @Suppress("DEPRECATION")
                val dm = android.util.DisplayMetrics()
                @Suppress("DEPRECATION")
                wm.defaultDisplay.getRealMetrics(dm)
                width = dm.widthPixels
                height = dm.heightPixels
                dpi = dm.densityDpi
            }
            @Suppress("DEPRECATION")
            val rate = wm.defaultDisplay.refreshRate
            if (rate > 1f) refresh = Math.round(rate)
        }
        if (dpi == 0) {
            dpi = context.resources.displayMetrics.densityDpi
        }

        return DeviceProfile(
            model = Build.MODEL ?: "Android",
            manufacturer = Build.MANUFACTURER ?: "",
            chipset = chipsetName(),
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "",
            cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            ramGb = Math.round(totalRamGb * 10.0) / 10.0,
            refreshHz = refresh.coerceIn(50, 165),
            screenWidth = width,
            screenHeight = height,
            dpi = dpi,
            androidRelease = Build.VERSION.RELEASE ?: ""
        )
    }

    private fun chipsetName(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL ?: Build.HARDWARE ?: ""
            } else {
                @Suppress("DEPRECATION")
                Build.HARDWARE ?: ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    /** Writes the recommended boost values into the per-game JSON of [game]. */
    fun applyRecommended(store: SettingsStore, profile: DeviceProfile, game: String) {
        val json = store.boostJson(game)
        json.put("profile", profile.recommendedProfile)
        json.put("renderScale", profile.recommendedRenderScale)
        json.put("fpsLimit", profile.recommendedFpsLimit)
        if (!json.has("upscaleFilter")) json.put("upscaleFilter", "bilinear")
        store.setBoostJson(game, json)
    }
}
