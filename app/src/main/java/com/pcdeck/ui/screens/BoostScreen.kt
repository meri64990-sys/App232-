package com.pcdeck.ui.screens

import com.pcdeck.ui.tr
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.boost.GameBoost
import com.pcdeck.boost.HudMonitor
import com.pcdeck.boost.HudState
import com.pcdeck.boost.ShizukuHelper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.DeviceProfile
import com.pcdeck.data.DeviceProfiler
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.formatBytes
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun BoostScreen(store: SettingsStore, manager: ContainerManager, storageUri: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var selectedGame by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf("balance") }
    var renderScale by remember { mutableIntStateOf(100) }
    var fpsLimit by remember { mutableIntStateOf(0) }
    var upscale by remember { mutableStateOf("bilinear") }
    var keepScreen by remember { mutableStateOf(true) }
    var immersive by remember { mutableStateOf(true) }
    var gestureGuard by remember { mutableStateOf(true) }
    var lockRotation by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    var shizukuAvailable by remember { mutableStateOf(false) }
    var shizukuPerm by remember { mutableStateOf(false) }
    var hudState by remember { mutableStateOf(HudState()) }
    var sessions by remember { mutableStateOf(store.getSessions()) }
    var status by remember { mutableStateOf("") }
    val device = remember { DeviceProfiler.detect(context) }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            containers = manager.listContainers()
            if (containers.isNotEmpty() && selectedGame.isEmpty()) selectedGame = containers.first().name
        }
        val helper = ShizukuHelper(context)
        shizukuAvailable = helper.isAvailable()
        shizukuPerm = helper.hasPermission()
        sessions = store.getSessions()
    }

    fun loadBoost(game: String) {
        val j = store.boostJson(game)
        profile = j.optString("profile", "balance")
        renderScale = j.optInt("renderScale", 100)
        fpsLimit = j.optInt("fpsLimit", 0)
        upscale = j.optString("upscaleFilter", "bilinear")
        keepScreen = j.optBoolean("keepScreenOn", true)
        immersive = j.optBoolean("immersive", true)
        gestureGuard = j.optBoolean("gestureGuard", true)
        lockRotation = j.optBoolean("lockRotation", false)
        dnd = j.optBoolean("dnd", false)
    }

    fun saveBoost(game: String) {
        val j = JSONObject()
        j.put("profile", profile)
        j.put("renderScale", renderScale)
        j.put("fpsLimit", fpsLimit)
        j.put("upscaleFilter", upscale)
        j.put("keepScreenOn", keepScreen)
        j.put("immersive", immersive)
        j.put("gestureGuard", gestureGuard)
        j.put("lockRotation", lockRotation)
        j.put("dnd", dnd)
        store.setBoostJson(game, j)
        scope.launch {
            manager.updateManifestByName(game) {
                it.copy(boostProfile = profile, renderScale = renderScale, fpsLimit = fpsLimit, upscaleFilter = upscale)
            }
        }
        status = "Boost saved for $game"
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(tr("Game Boost"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(tr("Per-game profiles. Resolution scale works without root/ADB via WebView buffer scaling."), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("Your device"), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        device.manufacturer + " " + device.model,
                        color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold
                    )
                    Text(device.summary, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                device.tierLabel, color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.padding(4.dp))
                        Text(
                            tr("Recommended") + ": " + device.recommendedProfile + " · " +
                                device.recommendedRenderScale + "% · " +
                                (if (device.recommendedFpsLimit == 0) tr("Unlimited") else device.recommendedFpsLimit.toString() + " FPS"),
                            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val optimizedLabel = tr("Optimized for your device")
                    val createFirstLabel = tr("Create a game first")
                    Button(
                        onClick = {
                            val target = selectedGame.ifEmpty { containers.firstOrNull()?.name ?: "" }
                            if (target.isNotEmpty()) {
                                DeviceProfiler.applyRecommended(store, device, target)
                                loadBoost(target)
                                store.deviceTier = device.tier
                                store.autoOptimized = true
                                status = optimizedLabel + ": " + target
                            } else {
                                status = createFirstLabel
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(tr("Auto-optimize for this device"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Text(tr("Game"), color = Color.White, fontWeight = FontWeight.Bold)
            if (containers.isEmpty()) Text(tr("No containers yet."), color = Color.White.copy(alpha = 0.6f))
            containers.forEach { c ->
                TextButton(onClick = { selectedGame = c.name; loadBoost(c.name) }) {
                    Text(if (selectedGame == c.name) "● ${c.name}" else "○ ${c.name}")
                }
            }
        }
        item {
            Text(tr("Profile"), color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                listOf("economy" to "Economy", "balance" to "Balance", "max" to "Max").forEach { (id, label) ->
                    TextButton(onClick = {
                        profile = id
                        val d = GameBoost.profileDefaults(id)
                        renderScale = d.renderScale
                        fpsLimit = d.fpsLimit
                    }) { Text(if (profile == id) "● $label" else "○ $label") }
                }
            }
        }
        item {
            Text("Render resolution: $renderScale%", color = Color.White)
            Slider(value = renderScale.toFloat(), onValueChange = { renderScale = it.toInt() }, valueRange = 50f..100f)
            Row {
                GameBoost.RESOLUTION_PRESETS.forEach { (v, label) ->
                    TextButton(onClick = { renderScale = v }) { Text(label) }
                }
            }
            Text(tr("Upscale filter"), color = Color.White)
            Row {
                TextButton(onClick = { upscale = "bilinear" }) { Text(if (upscale == "bilinear") "● Bilinear" else "○ Bilinear") }
                TextButton(onClick = { upscale = "nearest" }) { Text(if (upscale == "nearest") "● Nearest" else "○ Nearest") }
            }
        }
        item {
            Text("FPS limit: ${if (fpsLimit == 0) "Unlimited" else fpsLimit}", color = Color.White)
            Row {
                GameBoost.FPS_PRESETS.forEach { fps ->
                    TextButton(onClick = { fpsLimit = fps }) {
                        Text(if (fpsLimit == fps) "● ${if (fps == 0) "∞" else fps}" else "${if (fps == 0) "∞" else fps}")
                    }
                }
            }
        }
        item {
            Text(tr("Shizuku (optional, honest check)"), color = Color.White, fontWeight = FontWeight.Bold)
            if (!shizukuAvailable) {
                Text(tr("Shizuku not available — resolution/density changes are disabled. No fake status is shown."), color = Color.White.copy(alpha = 0.7f))
            } else {
                Text(tr("Shizuku available. System resolution changes will auto-revert in 10 seconds."), color = Color(0xFF34D399))
                Text("Permission: ${if (shizukuPerm) "granted" else "not granted"}", color = Color.White)
                Row {
                    Button(onClick = { ShizukuHelper(context).requestPermission() }) { Text(tr("Request permission")) }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = {
                        scope.launch {
                            ShizukuHelper(context).setResolution(1280, 720, 320, scope)
                            status = "Shizuku: resolution set, will revert in 10s"
                        }
                    }) { Text(tr("720p test (10s)")) }
                }
            }
        }
        item {
            Text(tr("Focus & protection"), color = Color.White, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = keepScreen, onCheckedChange = { keepScreen = it })
                Text(tr("Keep screen on"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = immersive, onCheckedChange = { immersive = it })
                Text(tr("Immersive mode"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = gestureGuard, onCheckedChange = { gestureGuard = it })
                Text(tr("Gesture guard (edge exclusion)"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = lockRotation, onCheckedChange = { lockRotation = it })
                Text(tr("Lock rotation"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = dnd, onCheckedChange = {
                    dnd = it
                    val ok = GameBoost.setDnd(context, it)
                    status = if (ok) (if (it) "Do Not Disturb on" else "Do Not Disturb off")
                    else "DND permission not granted"
                })
                Text(tr("Do Not Disturb"), color = Color.White)
                if (!GameBoost.isDndGranted(context)) {
                    TextButton(onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        } catch (_: Exception) { }
                    }) { Text(tr("Grant")) }
                }
            }
        }
        item {
            Button(onClick = { if (selectedGame.isNotEmpty()) saveBoost(selectedGame) }, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Save boost settings"))
            }
            if (status.isNotEmpty()) Text(status, color = Color(0xFF34D399))
            Button(onClick = {
                scope.launch {
                    if (selectedGame.isNotEmpty()) {
                        manager.cleanLogsTemp(selectedGame)
                        status = "Cleaned"
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(tr("Clean cache (temp + logs)")) }
        }
        item {
            Text(tr("HUD monitor (live)"), color = Color.White, fontWeight = FontWeight.Bold)
            HudMonitor(running = true, fpsLimit = fpsLimit, onStats = { hudState = it })
            Text(
                "FPS ${String.format("%.0f", hudState.fps)} · 1% low ${String.format("%.0f", hudState.low1Pct)} · RAM ${hudState.ramUsedMb}MB · ${String.format("%.1f", hudState.batteryTempC)}°C · ${GameBoost.thermalLabel(hudState.thermal)}",
                color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
            )
            if (hudState.thermal >= 2) Text(tr("Device is hot — throttling possible"), color = Color(0xFFFBBF24))
        }
        item {
            Text(tr("Sessions"), color = Color.White, fontWeight = FontWeight.Bold)
            sessions.take(10).forEach { s ->
                Text(
                    "${s.gameName} · ${s.durationMs / 1000}s · avg ${String.format("%.1f", s.avgFps)} · min ${String.format("%.1f", s.minFps)} · peak ${String.format("%.1f", s.peakTempC)}°C",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                )
            }
        }
    }
}
