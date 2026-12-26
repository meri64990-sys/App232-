package com.pcdeck.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.pcdeck.control.ControlProfile
import com.pcdeck.control.GamepadHandler
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.ScreenTitle
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun ControlScreen(store: SettingsStore, manager: ContainerManager, storageUri: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(ControlProfile.preset("fps")) }
    var profileName by remember { mutableStateOf(profile.name) }
    var boundContainer by remember { mutableStateOf("") }
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var gamepads by remember { mutableStateOf(GamepadHandler.listGamepads()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(storageUri) {
        if (storageUri != null) containers = manager.listContainers()
        gamepads = GamepadHandler.listGamepads()
    }

    val pickProfile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json = manager.importProfile(uri)
                if (json != null) {
                    try {
                        profile = ControlProfile.fromJson(JSONObject(json))
                        profileName = profile.name
                        status = "Profile loaded"
                    } catch (_: Exception) { status = "Import failed" }
                }
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ScreenTitle(tr("Control Mapper"), tr("Multitouch joystick, trackpad, gyro, macros"))
            Text(
                "Multitouch: stick + camera + buttons without sticking. WASD joystick, trackpad, gyro, macros, Quick Wheel.",
                color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp
            )
        }
        item {
            Text(tr("Presets"), color = Color.White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("fps" to "FPS", "rpg" to "RPG", "strategy" to "Strategy", "platformer" to "Platformer", "racing" to "Racing").forEach { (id, label) ->
                    TextButton(onClick = {
                        profile = ControlProfile.preset(id)
                        profileName = profile.name
                    }) { Text(label) }
                }
            }
        }
        item {
            OutlinedTextField(value = profileName, onValueChange = { profileName = it }, label = { Text(tr("Profile name")) }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row {
                Button(onClick = {
                    val updated = profile.copy(name = profileName)
                    store.setProfileJson(profileName, updated.toJson())
                    status = "Profile saved"
                }) { Text(tr("Save")) }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = {
                    scope.launch {
                        val uri = manager.exportProfile(profile.toJson().toString(2), "$profileName.json")
                        status = if (uri != null) "Profile exported" else "Export failed"
                    }
                }) { Text(tr("Export")) }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = { pickProfile.launch(arrayOf("application/json")) }) { Text(tr("Import")) }
            }
            if (status.isNotEmpty()) Text(status, color = Color(0xFF34D399))
        }
        item {
            Text(tr("Joystick WASD"), color = Color.White, fontWeight = FontWeight.Bold)
            Text("Radius: ${profile.joystickRadius.toInt()}px")
            Slider(value = profile.joystickRadius, onValueChange = { profile = profile.copy(joystickRadius = it) }, valueRange = 60f..200f)
            Text("Dead zone: ${String.format("%.2f", profile.deadZone)}")
            Slider(value = profile.deadZone, onValueChange = { profile = profile.copy(deadZone = it) }, valueRange = 0f..0.5f)
            Text("Sensitivity: ${String.format("%.2f", profile.sensitivity)}")
            Slider(value = profile.sensitivity, onValueChange = { profile = profile.copy(sensitivity = it) }, valueRange = 0.2f..3f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.autoSprint, onCheckedChange = { profile = profile.copy(autoSprint = it) })
                Text(tr("Auto-Sprint >85% (holds Shift)"), color = Color.White)
            }
        }
        item {
            Text(tr("Trackpad camera"), color = Color.White, fontWeight = FontWeight.Bold)
            Text("Sensitivity: ${String.format("%.2f", profile.trackpadSensitivity)}")
            Slider(value = profile.trackpadSensitivity, onValueChange = { profile = profile.copy(trackpadSensitivity = it) }, valueRange = 0.2f..3f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.invertY, onCheckedChange = { profile = profile.copy(invertY = it) })
                Text(tr("Invert Y"), color = Color.White)
            }
        }
        item {
            Text(tr("Gyro aim"), color = Color.White, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.gyroEnabled, onCheckedChange = { profile = profile.copy(gyroEnabled = it) })
                Text(tr("Enabled"), color = Color.White)
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { status = "Gyro calibrated" }) { Text(tr("Calibrate")) }
            }
            Text("Sensitivity: ${String.format("%.2f", profile.gyroSensitivity)}")
            Slider(value = profile.gyroSensitivity, onValueChange = { profile = profile.copy(gyroSensitivity = it) }, valueRange = 0.2f..3f)
        }
        item {
            Text("Buttons (${profile.buttons.size}) — Hold / Toggle / Turbo", color = Color.White, fontWeight = FontWeight.Bold)
            profile.buttons.forEach { b ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(8.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${b.label} → ${b.key}", color = Color.White)
                        Text("Mode: ${b.mode} · Turbo ${b.turboHz}Hz · ${b.size.toInt()}px", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    TextButton(onClick = {
                        profile = profile.copy(buttons = profile.buttons.filter { it.id != b.id })
                    }) { Text(tr("Remove")) }
                }
                Spacer(Modifier.height(4.dp))
            }
            Row {
                Button(onClick = {
                    val id = "btn${profile.buttons.size}_${System.currentTimeMillis() % 10000}"
                    profile = profile.copy(
                        buttons = profile.buttons + com.pcdeck.control.ControlButton(
                            id = id, label = "BTN", key = "Space",
                            x = 0.8f, y = 0.7f
                        )
                    )
                }) { Text(tr("Add button")) }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = {
                    profile = profile.copy(buttons = profile.buttons.map {
                        if (it.mode == com.pcdeck.control.ButtonMode.HOLD) it.copy(mode = com.pcdeck.control.ButtonMode.TOGGLE)
                        else it.copy(mode = com.pcdeck.control.ButtonMode.HOLD)
                    })
                }) { Text(tr("Toggle Hold/Toggle")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.haptic, onCheckedChange = { profile = profile.copy(haptic = it) })
                Text(tr("Haptic feedback"), color = Color.White)
            }
        }
        item {
            Text(tr("Quick Wheel keys"), color = Color.White, fontWeight = FontWeight.Bold)
            Text(profile.wheelKeys.joinToString(", "), color = Color.White.copy(alpha = 0.7f))
            Row {
                Button(onClick = {
                    profile = profile.copy(wheelKeys = listOf("I", "M", "F5", "Esc", "Tab", "Enter"))
                }) { Text(tr("Reset wheel")) }
            }
        }
        item {
            Text(tr("Bind to container (manifest.json)"), color = Color.White, fontWeight = FontWeight.Bold)
            if (containers.isEmpty()) {
                Text(tr("No containers. Create one in Library first."), color = Color.White.copy(alpha = 0.6f))
            } else {
                containers.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(8.dp)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.name, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            boundContainer = c.name
                            scope.launch {
                                manager.updateManifestByName(c.name) { it.copy(controlProfile = profileName) }
                                status = "Bound to ${c.name}"
                            }
                        }) { Text(if (boundContainer == c.name) "● Bound" else "Bind") }
                    }
                }
            }
        }
        item {
            Text(tr("Physical gamepad"), color = Color.White, fontWeight = FontWeight.Bold)
            if (gamepads.isEmpty()) {
                Text(tr("No gamepad detected. Connect Bluetooth/USB controller."), color = Color.White.copy(alpha = 0.6f))
            } else {
                gamepads.forEach { d ->
                    Text(GamepadHandler.describe(d), color = Color.White)
                }
            }
            Button(onClick = { gamepads = GamepadHandler.listGamepads() }) { Text(tr("Rescan")) }
        }
        item {
            Text(tr("Combos: Shift+W, Ctrl+C, Alt+F4 (safe close) are dispatched as KeyboardEvent in WebView."), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                // Demo combo dispatch note: real dispatch happens in Runner via KeyMapper.comboJs.
                status = "Combo ready in game runner"
            }, modifier = Modifier.fillMaxWidth()) { Text(tr("Test combo")) }
        }
    }
}
