package com.pcdeck.ui.screens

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.SettingsStore

@Composable
fun SettingsScreen(store: SettingsStore, onAccent: (String) -> Unit, onPickStorage: () -> Unit) {
    val context = LocalContext.current
    var accent by remember { mutableStateOf(store.accent) }
    var lang by remember { mutableStateOf(store.language) }
    var haptic by remember { mutableStateOf(store.hapticEnabled) }
    var reduceAnim by remember { mutableStateOf(store.reduceAnimations) }
    var autoBackup by remember { mutableStateOf(store.autoBackupSaves) }
    var backupLimit by remember { mutableStateOf(store.backupLimit) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Settings", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Text("Accent theme", color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                listOf("cyan" to "Cyan", "amber" to "Amber", "emerald" to "Emerald", "purple" to "Purple").forEach { (id, label) ->
                    TextButton(onClick = { accent = id; store.accent = id; onAccent(id) }) {
                        Text(if (accent == id) "● $label" else "○ $label")
                    }
                }
            }
        }
        item {
            Text("Language", color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { lang = "ru"; store.language = "ru" }) { Text(if (lang == "ru") "● Russian" else "○ Russian") }
                TextButton(onClick = { lang = "en"; store.language = "en" }) { Text(if (lang == "en") "● English" else "○ English") }
            }
            Text("Restart the app to apply language (system locale).", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = haptic, onCheckedChange = { haptic = it; store.hapticEnabled = it })
                Text("Haptic feedback", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = reduceAnim, onCheckedChange = { reduceAnim = it; store.reduceAnimations = it })
                Text("Reduce animations (Game Boost)", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = autoBackup, onCheckedChange = { autoBackup = it; store.autoBackupSaves = it })
                Text("Auto-backup saves on exit", color = Color.White)
            }
            Text("Keep copies: $backupLimit", color = Color.White)
            Row {
                Button(onClick = { backupLimit = (backupLimit - 1).coerceAtLeast(1); store.backupLimit = backupLimit }) { Text("-") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = { backupLimit = (backupLimit + 1).coerceAtMost(20); store.backupLimit = backupLimit }) { Text("+") }
            }
        }
        item {
            Button(onClick = onPickStorage, modifier = Modifier.fillMaxWidth()) { Text("Change storage folder") }
            Text("Current: ${store.rootUri ?: "not set"}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Text("About", color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                "PC Deck — universal console launcher, container manager and file hub for any Android phone or tablet. Honest launch: HTML5/WebGL, text, PDF, DOCX, ZIP, media and external backends via Intent. No fake x86_64 execution.",
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(8.dp))
            Text("Version 1.0.0 · minSdk 26 · targetSdk 35", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}
