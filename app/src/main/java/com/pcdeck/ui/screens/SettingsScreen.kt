package com.pcdeck.ui.screens

import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.ScreenTitle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.pcdeck.data.UpdateInfo
import com.pcdeck.data.UpdateManager
import com.pcdeck.data.formatBytes
import com.pcdeck.ui.theme.GlassSurface
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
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
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var updateNote by remember { mutableStateOf("") }
    var haptic by remember { mutableStateOf(store.hapticEnabled) }
    var reduceAnim by remember { mutableStateOf(store.reduceAnimations) }
    var autoBackup by remember { mutableStateOf(store.autoBackupSaves) }
    var backupLimit by remember { mutableStateOf(store.backupLimit) }
    val currentVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.3.0"
        } catch (_: Exception) { "1.3.0" }
    }
    val msgServerDown = tr("Could not reach the update server")
    val msgNewVersion = tr("New version available")
    val msgLatest = tr("You are on the latest version")
    val msgOpening = tr("Opening installer…")
    val msgDownloadFailed = tr("Download failed — opening release page")

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ScreenTitle(tr("Settings"))
        }
        item {
            GlassSurface(Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.primary) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        tr("Updates"),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("Installed version") + ": " + currentVersion,
                        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("Updates install over the current app — games, saves and settings stay."),
                        color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                checking = true
                                updateNote = ""
                                scope.launch {
                                    val latest = UpdateManager.latestRelease()
                                    checking = false
                                    if (latest == null) {
                                        updateNote = msgServerDown
                                    } else if (UpdateManager.isNewer(latest.version, currentVersion)) {
                                        updateInfo = latest
                                        updateNote = msgNewVersion + ": " + latest.version
                                    } else {
                                        updateInfo = null
                                        updateNote = msgLatest
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(if (checking) tr("Checking…") else tr("Check for updates")) }
                    }
                    if (downloading) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    updateNote.takeIf { it.isNotEmpty() }?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                    updateInfo?.let { info ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            info.notes.take(240),
                            color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                downloading = true
                                progress = 0f
                                scope.launch {
                                    val file = UpdateManager.downloadApk(context, info.apkUrl) { p ->
                                        progress = p
                                    }
                                    downloading = false
                                    if (file != null) {
                                        updateNote = msgOpening
                                        try {
                                            UpdateManager.installApk(context, file)
                                        } catch (_: Exception) {
                                            UpdateManager.openPage(context, info.pageUrl)
                                        }
                                    } else {
                                        updateNote = msgDownloadFailed
                                        UpdateManager.openPage(context, info.pageUrl)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                tr("Download and install") + " " + info.version +
                                    (if (info.sizeBytes > 0) " · " + formatBytes(info.sizeBytes) else "")
                            )
                        }
                    }
                }
            }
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
            Text(tr("Version") + " " + currentVersion + " · minSdk 26 · targetSdk 35", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}
