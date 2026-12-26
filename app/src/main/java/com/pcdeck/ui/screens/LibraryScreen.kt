package com.pcdeck.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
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
import com.pcdeck.data.BackendDetector
import com.pcdeck.data.ContainerInfo
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.StorageBreakdown
import com.pcdeck.data.formatBytes
import com.pcdeck.data.formatDuration
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.ui.theme.SurfaceCard2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    onPickStorage: () -> Unit,
    onOpenGame: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<ContainerInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<ContainerInfo?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var breakdown by remember { mutableStateOf<StorageBreakdown?>(null) }
    var backends by remember { mutableStateOf(com.pcdeck.data.BackendDetector(context).backends()) }
    var logsText by remember { mutableStateOf("") }
    var duplicates by remember { mutableStateOf<List<com.pcdeck.data.DuplicateGroup>>(emptyList()) }

    suspend fun refresh() {
        loading = true
        containers = manager.listContainers()
        backends = BackendDetector(context).backends()
        loading = false
    }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            manager.ensureStructure()
            refresh()
        } else loading = false
    }

    if (storageUri == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text(tr("Storage folder not selected"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pick a folder in shared storage (e.g. PCDeck/). Files stay visible to you and other emulators without Android/data locks.",
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onPickStorage) { Text(tr("Choose PCDeck folder")) }
            }
        }
        return
    }

    val lastGame = containers.maxByOrNull { it.manifest.lastPlayedMs }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(tr("Library"), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Storage ready · ${containers.size} containers", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        item {
            // Hero banner: Continue playing
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard2),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(tr("Continue playing"), color = Color(0xFF22D3EE), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (lastGame != null) {
                        Text(lastGame.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Play time: ${formatDuration(lastGame.manifest.totalPlayMs)} · Size: ${formatBytes(lastGame.sizeBytes)}",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                        )
                        Text(
                            "Control profile: ${lastGame.manifest.controlProfile.ifEmpty { "—" }}",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            onOpenGame(
                                lastGame.name, lastGame.manifest.mainFile,
                                lastGame.manifest.launchType, lastGame.uriString
                            )
                        }) { Text(tr("Play")) }
                    } else {
                        Text(tr("No game launched yet. Add a game to start."), color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showCreate = true }) { Text(tr("Add game")) }
                Button(onClick = { showImport = true }) { Text(tr("Import")) }
                Button(onClick = { scope.launch { refresh() } }) { Text(tr("Scan")) }
            }
        }
        item {
            Text(tr("Categories"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Games", "Launchers", "Apps", "Archives")) { cat ->
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard)) {
                        Text(cat, color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    }
                }
            }
        }
        item {
            if (loading) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF22D3EE))
                }
            } else if (containers.isEmpty()) {
                Text(tr("Library is empty. Import your first game."), color = Color.White.copy(alpha = 0.7f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(containers) { c ->
                        GameCard(c, onClick = {
                            selected = c
                            scope.launch {
                                val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(c.uriString))
                                if (dir != null) breakdown = manager.breakdown(dir)
                                logsText = manager.readLogs(c.name)
                            }
                        })
                    }
                }
            }
        }
        item {
            Text(tr("External backends"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            backends.forEach { b ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(10.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(b.label, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (b.installed) "Installed" else "Not installed",
                            color = if (b.installed) Color(0xFF34D399) else Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                    }
                    if (b.installed) {
                        Button(onClick = { BackendDetector(context).launchBackend(b.packageName, null, null) }) {
                            Text(tr("Launch"))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        item {
            Text(tr("Storage analyzer"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                scope.launch {
                    duplicates = com.pcdeck.data.StorageAnalyzer(context).findDuplicates(storageUri)
                }
            }) { Text(tr("Find duplicates")) }
            if (duplicates.isNotEmpty()) {
                duplicates.forEach { d ->
                    Text(
                        "${formatBytes(d.sizeBytes)} × ${d.paths.size}: ${d.paths.joinToString(", ")}",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                    )
                }
            }
            breakdown?.let { bd ->
                Spacer(Modifier.height(8.dp))
                bd.asMap().forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(k, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                        Text(formatBytes(v), color = Color.White)
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateContainerDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, type, launch ->
                scope.launch {
                    val ok = manager.createContainer(name, type, launch)
                    if (ok) refresh()
                    showCreate = false
                }
            }
        )
    }

    if (showImport) {
        ImportDialog(
            containers = containers,
            onDismiss = { showImport = false },
            onImportFile = { container, sub, uri, name ->
                scope.launch {
                    manager.importFileToContainer(container, sub, uri, name)
                    refresh()
                    showImport = false
                }
            },
            onImportFolder = { container, sub, uri ->
                scope.launch {
                    manager.importFolderToContainer(container, sub, uri)
                    refresh()
                    showImport = false
                }
            },
            onCreateNew = { name, type, launch ->
                scope.launch {
                    manager.createContainer(name, type, launch)
                    refresh()
                    showImport = false
                }
            }
        )
    }

    selected?.let { c ->
        ContainerDetailDialog(
            container = c,
            breakdown = breakdown,
            logsText = logsText,
            onDismiss = { selected = null },
            onPlay = {
                onOpenGame(c.name, c.manifest.mainFile, c.manifest.launchType, c.uriString)
            },
            onToggleMod = { mod ->
                scope.launch {
                    manager.toggleMod(c.name, mod)
                    refresh()
                    selected = containers.firstOrNull { it.name == c.name }
                }
            },
            onClean = {
                scope.launch {
                    manager.cleanLogsTemp(c.name)
                    refresh()
                }
            },
            onClone = {
                scope.launch {
                    manager.cloneContainer(c.name, c.name + "_copy")
                    refresh()
                    selected = null
                }
            },
            onBackup = {
                scope.launch {
                    manager.exportBackup(c.name)
                    refresh()
                }
            },
            onDelete = {
                scope.launch {
                    manager.deleteContainer(c.name)
                    refresh()
                    selected = null
                }
            },
            onShowFolder = {
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(c.uriString), "application/*")
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try { context.startActivity(intent) } catch (_: Exception) { }
            },
            onCheckHash = { uriStr ->
                scope.launch {
                    val h = com.pcdeck.data.StorageAnalyzer(context).sha256(Uri.parse(uriStr))
                    logsText = "SHA-256: $h"
                }
            }
        )
    }
}

@Composable
private fun GameCard(c: ContainerInfo, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(c.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                "${c.manifest.launchType} · ${c.manifest.type}",
                color = Color(0xFF22D3EE), fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(formatBytes(c.sizeBytes), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Text("DLC/mods: ${c.dlcCount}/${c.modsCount} (${c.modsEnabled} on)", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateContainerDialog(onDismiss: () -> Unit, onCreate: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("game") }
    var launch by remember { mutableStateOf("html") }
    var typeExpanded by remember { mutableStateOf(false) }
    var launchExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("New container")) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Container name")) })
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true,
                        label = { Text(tr("Type")) }, modifier = Modifier.menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) }
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        listOf("game", "launcher", "app", "archive").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { type = it; typeExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = launchExpanded, onExpandedChange = { launchExpanded = !launchExpanded }) {
                    OutlinedTextField(
                        value = launch, onValueChange = {}, readOnly = true,
                        label = { Text(tr("Launch type")) }, modifier = Modifier.menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(launchExpanded) }
                    )
                    ExposedDropdownMenu(expanded = launchExpanded, onDismissRequest = { launchExpanded = false }) {
                        listOf("html", "text", "pdf", "media", "external").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { launch = it; launchExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onCreate(name.trim(), type, launch) }) { Text(tr("Create")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
    )
}

@Composable
private fun ImportDialog(
    containers: List<ContainerInfo>,
    onDismiss: () -> Unit,
    onImportFile: (String, String, Uri, String) -> Unit,
    onImportFolder: (String, String, Uri) -> Unit,
    onCreateNew: (String, String, String) -> Unit
) {
    var mode by remember { mutableStateOf("new") }
    var target by remember { mutableStateOf(containers.firstOrNull()?.name ?: "") }
    var sub by remember { mutableStateOf("app") }
    var newName by remember { mutableStateOf("") }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && target.isNotEmpty()) {
            val name = uri.lastPathSegment?.substringAfterLast("/") ?: "imported.bin"
            onImportFile(target, sub, uri, name)
        }
    }
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && target.isNotEmpty()) onImportFolder(target, sub, uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Smart import")) },
        text = {
            Column {
                Row {
                    TextButton(onClick = { mode = "new" }) { Text(if (mode == "new") "● New container" else "○ New container") }
                    TextButton(onClick = { mode = "existing" }) { Text(if (mode == "existing") "● Existing" else "○ Existing") }
                }
                if (mode == "new") {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text(tr("Container name")) })
                } else {
                    Text("Target container: $target", color = Color.White)
                    Text("Target subfolder: $sub", color = Color.White)
                    Row {
                        listOf("app", "dlc", "mods", "configs", "saves").forEach { s ->
                            TextButton(onClick = { sub = s }) { Text(if (sub == s) "● $s" else "○ $s") }
                        }
                    }
                    if (containers.size > 1) {
                        LazyRow {
                            items(containers.map { it.name }) { n ->
                                TextButton(onClick = { target = n }) { Text(if (target == n) "● $n" else "○ $n") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (mode == "new") {
                    Button(onClick = { if (newName.isNotBlank()) onCreateNew(newName.trim(), "game", "html") }) {
                        Text(tr("Create"))
                    }
                } else {
                    Button(onClick = { pickFile.launch(arrayOf("*/*")) }) { Text(tr("Choose file / archive")) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { pickTree.launch(null) }) { Text(tr("Choose folder")) }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
    )
}

@Composable
private fun ContainerDetailDialog(
    container: ContainerInfo,
    breakdown: StorageBreakdown?,
    logsText: String,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleMod: (String) -> Unit,
    onClean: () -> Unit,
    onClone: () -> Unit,
    onBackup: () -> Unit,
    onDelete: () -> Unit,
    onShowFolder: () -> Unit,
    onCheckHash: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mods by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var dlc by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(container.name) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(container.uriString))
            val modsDir = root?.findFile("mods")
            val dlcDir = root?.findFile("dlc")
            mods = modsDir?.listFiles()?.map {
                com.pcdeck.data.FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type)
            } ?: emptyList()
            dlc = dlcDir?.listFiles()?.map {
                com.pcdeck.data.FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type)
            } ?: emptyList()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(container.name) },
        text = {
            LazyColumn(Modifier.fillMaxWidth()) {
                item {
                    Text("Type: ${container.manifest.type} · Launch: ${container.manifest.launchType} · v${container.manifest.version}")
                    Text("Play time: ${formatDuration(container.manifest.totalPlayMs)} · Last: ${container.manifest.lastPlayedMs}")
                    Text("Main file: ${container.manifest.mainFile.ifEmpty { "—" }}")
                    Text("Control profile: ${container.manifest.controlProfile.ifEmpty { "—" }}")
                    Text("Boost: ${container.manifest.boostProfile} · ${container.manifest.renderScale}% · FPS ${container.manifest.fpsLimit}")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onPlay, modifier = Modifier.fillMaxWidth()) { Text(tr("Play")) }
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    Text("DLC (${dlc.size})", fontWeight = FontWeight.Bold)
                    dlc.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(d.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onCheckHash(d.uriString) }) { Text(tr("SHA-256")) }
                        }
                    }
                    Text("Mods (${mods.size})", fontWeight = FontWeight.Bold)
                    mods.forEach { m ->
                        val enabled = !(m.name.endsWith(".disabled"))
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, modifier = Modifier.weight(1f))
                            Switch(checked = enabled, onCheckedChange = { onToggleMod(m.name) })
                            TextButton(onClick = { onCheckHash(m.uriString) }) { Text(tr("SHA-256")) }
                        }
                    }
                }
                item {
                    breakdown?.let { bd ->
                        Text(tr("Storage breakdown"), fontWeight = FontWeight.Bold)
                        bd.asMap().forEach { (k, v) ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(k, modifier = Modifier.weight(1f))
                                Text(formatBytes(v))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = onClean) { Text(tr("Clean logs+temp")) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onBackup) { Text(tr("Backup")) }
                    }
                    Row {
                        Button(onClick = onClone) { Text(tr("Clone")) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onShowFolder) { Text(tr("Show in folder")) }
                    }
                    if (logsText.isNotEmpty()) {
                        Text(tr("Logs / hash:"), fontWeight = FontWeight.Bold)
                        Text(logsText.take(2000), fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                Button(onClick = onDelete) { Text(tr("Confirm delete")) }
            } else {
                TextButton(onClick = { confirmDelete = true }) { Text(tr("Delete")) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Close")) } }
    )
}
