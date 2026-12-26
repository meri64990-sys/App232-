package com.pcdeck.ui.screens

import com.pcdeck.ui.tr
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
import com.pcdeck.ui.L10n
import com.pcdeck.ui.LocalLang

@Composable
fun SettingsScreen(
    store: SettingsStore,
    onAccent: (String) -> Unit,
    onPickStorage: () -> Unit,
    onLang: (String) -> Unit,
    fullscreen: Boolean = true,
    onFullscreen: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var accent by remember { mutableStateOf(store.accent) }
    val lang = LocalLang.current
    var haptic by remember { mutableStateOf(store.hapticEnabled) }
    var reduceAnim by remember { mutableStateOf(store.reduceAnimations) }
    var autoBackup by remember { mutableStateOf(store.autoBackupSaves) }
    var backupLimit by remember { mutableStateOf(store.backupLimit) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(tr("Settings"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Text(tr("Accent theme"), color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                listOf("cyan" to "Cyan", "amber" to "Amber", "emerald" to "Emerald", "purple" to "Purple").forEach { (id, label) ->
                    TextButton(onClick = { accent = id; store.accent = id; onAccent(id) }) {
                        Text(if (accent == id) "● " + tr(label) else "○ " + tr(label))
                    }
                }
            }
        }
        item {
            Text(tr("Language"), color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { onLang(L10n.RU) }) {
                    Text(if (lang == L10n.RU) "● " + tr("Russian") else "○ " + tr("Russian"))
                }
                TextButton(onClick = { onLang(L10n.EN) }) {
                    Text(if (lang == L10n.EN) "● " + tr("English") else "○ " + tr("English"))
                }
            }
            Text(tr("Language applies instantly."), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = haptic, onCheckedChange = { haptic = it; store.hapticEnabled = it })
                Text(tr("Haptic feedback"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = fullscreen, onCheckedChange = { onFullscreen(it) })
                Text(tr("Fullscreen (immersive)"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = reduceAnim, onCheckedChange = { reduceAnim = it; store.reduceAnimations = it })
                Text(tr("Reduce animations (Game Boost)"), color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = autoBackup, onCheckedChange = { autoBackup = it; store.autoBackupSaves = it })
                Text(tr("Auto-backup saves on exit"), color = Color.White)
            }
            Text("Keep copies: $backupLimit", color = Color.White)
            Row {
                Button(onClick = { backupLimit = (backupLimit - 1).coerceAtLeast(1); store.backupLimit = backupLimit }) { Text(tr("-")) }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = { backupLimit = (backupLimit + 1).coerceAtMost(20); store.backupLimit = backupLimit }) { Text(tr("+")) }
            }
        }
        item {
            Button(onClick = onPickStorage, modifier = Modifier.fillMaxWidth()) { Text(tr("Change storage folder")) }
            Text("Current: ${store.rootUri ?: "not set"}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Text(tr("About"), color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                "PC Deck — universal console launcher, container manager and file hub for any Android phone or tablet. Honest launch: HTML5/WebGL, text, PDF, DOCX, ZIP, media and external backends via Intent. No fake x86_64 execution.",
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(8.dp))
            Text(tr("Version 1.1.0 · minSdk 26 · targetSdk 35"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}
