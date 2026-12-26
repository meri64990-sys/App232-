package com.pcdeck.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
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
import com.pcdeck.data.QuickAdd
import com.pcdeck.data.formatDuration
import com.pcdeck.ui.SkeletonBlock
import com.pcdeck.ui.accentGlowBrush
import com.pcdeck.ui.pressScale
import com.pcdeck.ui.rememberHaptics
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
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val haptics = rememberHaptics(store.hapticEnabled)

    suspend fun refresh() {
        loading = true
        containers = manager.listContainers()
        backends = BackendDetector(context).backends()
        loading = false
    }

    // One tap: pick files -> containers are created automatically, no dialogs, no manual typing.
    val pickFiles = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            busy = true
            scope.launch {
                var added = 0
                for (u in uris) {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            u, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) { }
                    if (QuickAdd.addFile(context, manager, u) != null) added++
                }
                busy = false
                refresh()
                note = if (added > 0) "Added: $added" else "Nothing added"
            }
        }
    }

    // One tap: pick a game folder -> whole tree lands in <Game>/app/.
    val pickGameFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (_: Exception) { }
                val folderName = androidx.documentfile.provider.DocumentFile
                    .fromTreeUri(context, uri)?.name
                val created = QuickAdd.addFolder(manager, uri, folderName)
                busy = false
                refresh()
                note = if (created != null) "Added: $created" else "Nothing added"
            }
        }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Library"), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${containers.size} " + tr("containers") + " · " + tr("Storage ready"),
                        color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp
                    )
                }
            }
        }
        item {
            val accent = MaterialTheme.colorScheme.primary
            val glow = accentGlowBrush(accent)
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard2),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(glow)
                        .padding(22.dp)
                ) {
                    Column {
                        Text(
                            tr("Continue playing"),
                            color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        if (lastGame != null) {
                            Text(lastGame.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                formatDuration(lastGame.manifest.totalPlayMs) + " · " + formatBytes(lastGame.sizeBytes) +
                                    " · " + lastGame.manifest.launchType,
                                color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                            )
                            Spacer(Modifier.height(16.dp))
                            val interaction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    haptics()
                                    onOpenGame(
                                        lastGame.name, lastGame.manifest.mainFile,
                                        lastGame.manifest.launchType, lastGame.uriString
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.pressScale(interaction)
                            ) {
                                androidx.compose.material3.Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Play"), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                tr("No game launched yet. Add a game to start."),
                                color = Color.White.copy(alpha = 0.75f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr("Pick a file or a folder — the container is created automatically"),
                                color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { haptics(); pickFiles.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(tr("Add game file"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = { haptics(); pickGameFolder.launch(null) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(tr("Add game folder"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            if (busy) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (note.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(note, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showCreate = true }) { Text(tr("New container"), fontSize = 12.sp) }
                TextButton(onClick = { showImport = true }) { Text(tr("Smart import"), fontSize = 12.sp) }
                TextButton(onClick = { scope.launch { refresh() } }) { Text(tr("Scan"), fontSize = 12.sp) }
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(Modifier.weight(1f).height(92.dp))
                        SkeletonBlock(Modifier.weight(1f).height(92.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(Modifier.weight(1f).height(92.dp))
                        SkeletonBlock(Modifier.weight(1f).height(92.dp))
                    }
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
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.22f), SurfaceCard2)
                        ),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.BottomStart
            ) {
                Text(
                    (c.manifest.launchType).uppercase(),
                    color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(c.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                c.manifest.type + " · " + formatBytes(c.sizeBytes),
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
            )
            Text(
                "DLC/mods: " + c.dlcCount + "/" + c.modsCount + " (" + c.modsEnabled + " on)",
                color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp
            )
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
