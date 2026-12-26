package com.pcdeck.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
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
import com.pcdeck.ui.theme.AccentChip
import com.pcdeck.ui.theme.DeckBackground
import com.pcdeck.ui.theme.GlassSurface
import com.pcdeck.ui.theme.SectionHeader
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.ui.theme.SurfaceCard2
import com.pcdeck.ui.theme.coverColors
import com.pcdeck.ui.theme.monogramFor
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
    var runtimes by remember { mutableStateOf(com.pcdeck.data.Runtimes.detect(context)) }
    val haptics = rememberHaptics(store.hapticEnabled)

    suspend fun refresh() {
        loading = true
        containers = manager.listContainers()
        backends = BackendDetector(context).backends()
        runtimes = com.pcdeck.data.Runtimes.detect(context)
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

    DeckBackground {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // ---------- header ----------
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "PC DECK",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                        Text(
                            tr("Library"),
                            color = Color.White,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            containers.size.toString() + " " + tr("containers") + " · " + tr("Storage ready"),
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp
                        )
                    }
                    CircleAction(icon = Icons.Filled.Add, label = tr("Add game file")) {
                        haptics()
                        pickFiles.launch(arrayOf("*/*"))
                    }
                    Spacer(Modifier.width(10.dp))
                    CircleAction(icon = Icons.Filled.Folder, label = tr("Add game folder")) {
                        haptics()
                        pickGameFolder.launch(null)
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
                    Text(note, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            }

            // ---------- hero ----------
            item {
                if (lastGame != null) {
                    HeroCard(
                        name = lastGame.name,
                        launchType = lastGame.manifest.launchType,
                        playMs = lastGame.manifest.totalPlayMs,
                        sizeBytes = lastGame.sizeBytes,
                        onPlay = {
                            haptics()
                            onOpenGame(
                                lastGame.name, lastGame.manifest.mainFile,
                                lastGame.manifest.launchType, lastGame.uriString
                            )
                        }
                    )
                } else {
                    OnboardingCard(
                        onAddFile = { pickFiles.launch(arrayOf("*/*")) },
                        onAddFolder = { pickGameFolder.launch(null) }
                    )
                }
            }

            // ---------- library shelf ----------
            item {
                SectionHeader(
                    title = tr("Library"),
                    caption = containers.size.toString()
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(containers) { c ->
                        GameTile(
                            name = c.name,
                            launchType = c.manifest.launchType,
                            sizeBytes = c.sizeBytes,
                            modsCount = c.modsCount,
                            onClick = {
                                haptics()
                                selected = c
                                scope.launch {
                                    val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                                        context, Uri.parse(c.uriString)
                                    )
                                    if (dir != null) breakdown = manager.breakdown(dir)
                                    logsText = manager.readLogs(c.name)
                                }
                            },
                            onPlay = {
                                haptics()
                                onOpenGame(c.name, c.manifest.mainFile, c.manifest.launchType, c.uriString)
                            }
                        )
                    }
                    item {
                        AddTile(
                            onAddFile = { haptics(); pickFiles.launch(arrayOf("*/*")) },
                            onAddFolder = { haptics(); pickGameFolder.launch(null) }
                        )
                    }
                }
            }

            // ---------- runtime center ----------
            item {
                SectionHeader(
                    title = tr("Runtime center"),
                    caption = runtimes.count { it.installed }.toString() + "/" + runtimes.size + " " + tr("installed")
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    runtimes.forEach { rs ->
                        RuntimeRow(
                            title = rs.runtime.title,
                            tagline = rs.runtime.tagline,
                            handles = rs.runtime.handles,
                            installed = rs.installed,
                            onInstall = { com.pcdeck.data.Runtimes.install(context, rs.runtime) },
                            onOpen = {
                                val pkg = rs.installedPackage
                                if (pkg != null) com.pcdeck.data.Runtimes.open(context, pkg)
                            }
                        )
                    }
                    Text(
                        tr("Drop .exe / .zip / .iso / a game folder — PC Deck unpacks it, finds the executable and hands it to the runtime."),
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 11.sp
                    )
                }
            }

            // ---------- storage ----------
            item {
                SectionHeader(title = tr("Storage"), caption = storageUri?.let { formatBytes(containers.sumOf { c -> c.sizeBytes }) })
            }
            item {
                GlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        if (breakdown != null) {
                            breakdown!!.asMap().forEach { (k, v) ->
                                if (v > 0) {
                                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                        Text(k, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Text(formatBytes(v), color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            Text(
                                tr("Open a game card to see its storage breakdown"),
                                color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        duplicates = com.pcdeck.data.StorageAnalyzer(context).findDuplicates(storageUri)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) { Text(tr("Find duplicates"), fontSize = 12.sp) }
                            Button(
                                onClick = { scope.launch { refresh() } },
                                shape = RoundedCornerShape(14.dp)
                            ) { Text(tr("Scan"), fontSize = 12.sp) }
                        }
                        if (duplicates.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            duplicates.take(5).forEach { d ->
                                Text(
                                    formatBytes(d.sizeBytes) + " × " + d.paths.size + ": " + d.paths.joinToString(", "),
                                    color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // ---------- advanced ----------
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showCreate = true }) { Text(tr("New container"), fontSize = 12.sp) }
                    TextButton(onClick = { showImport = true }) { Text(tr("Smart import"), fontSize = 12.sp) }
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
            onSavePc = { exe, pkg ->
                scope.launch {
                    manager.updateManifestByName(c.name) {
                        it.copy(exePath = exe, backendPackage = pkg, launchType = "external")
                    }
                    refresh()
                }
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
private fun CircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(46.dp)
            .pressScale(interaction, pressedScale = 0.9f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun HeroCard(
    name: String,
    launchType: String,
    playMs: Long,
    sizeBytes: Long,
    onPlay: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val colors = coverColors(name)
    val interaction = remember { MutableInteractionSource() }
    GlassSurface(Modifier.fillMaxWidth(), accent = accent) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .background(Brush.linearGradient(colors.map { it.copy(alpha = 0.55f) }))
        ) {
            // soft light
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(220f, 40f),
                            radius = 620f
                        )
                    )
            )
            Text(
                monogramFor(name),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 74.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.Center)
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFF0B0E13).copy(alpha = 0.92f))
                        )
                    )
            )
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Text(tr("Continue playing").uppercase(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccentChip(launchType.uppercase(), accent)
                    Spacer(Modifier.width(8.dp))
                    Text(formatDuration(playMs), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("·", color = Color.White.copy(alpha = 0.4f))
                    Spacer(Modifier.width(8.dp))
                    Text(formatBytes(sizeBytes), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            Button(
                onClick = onPlay,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp).pressScale(interaction)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Play"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun OnboardingCard(onAddFile: () -> Unit, onAddFolder: () -> Unit) {
    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(
                tr("Add your first PC game"),
                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                tr("Three steps, no setup wizard"),
                color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))
            listOf(
                tr("Pick a game file (.exe, .zip, .iso, .html, .pdf…) or a whole folder"),
                tr("PC Deck unpacks it, builds app/dlc/mods/configs/saves and finds the executable"),
                tr("Play from the big button — PC games go to Winlator, built-in runners open the rest")
            ).forEachIndexed { i, step ->
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            (i + 1).toString(),
                            color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(step, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAddFile, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                    Text(tr("Add game file"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(onClick = onAddFolder, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                    Text(tr("Add game folder"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun GameTile(
    name: String,
    launchType: String,
    sizeBytes: Long,
    modsCount: Int,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val colors = coverColors(name)
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(162.dp)
            .pressScale(interaction)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(colors))
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(120f, 30f),
                            radius = 420f
                        )
                    )
            )
            Text(
                monogramFor(name),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.Center)
            )
            if (modsCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("+" + modsCount, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                            startY = 90f
                        )
                    )
            )
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    name,
                    color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    launchType.uppercase() + " · " + formatBytes(sizeBytes),
                    color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = tr("Play"),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AddTile(onAddFile: () -> Unit, onAddFolder: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.width(162.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.03f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .clickable(onClick = onAddFile)
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = tr("Add game file"), tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(tr("Add game file"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Text(
                tr("or a folder"),
                color = accent, fontSize = 11.sp,
                modifier = Modifier.clickable(onClick = onAddFolder)
            )
        }
    }
}

@Composable
private fun RuntimeRow(
    title: String,
    tagline: String,
    handles: String,
    installed: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    GlassSurface(Modifier.fillMaxWidth(), radius = 20, accent = if (installed) accent else Color(0xFF64748B)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            if (installed) coverColors(title)
                            else listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    monogramFor(title),
                    color = Color.White.copy(alpha = if (installed) 0.95f else 0.5f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (installed) Color(0xFF34D399) else Color.White.copy(alpha = 0.2f))
                    )
                }
                Text(tagline, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                Text(handles, color = accent.copy(alpha = 0.8f), fontSize = 10.sp)
            }
            if (installed) {
                Button(onClick = onOpen, shape = RoundedCornerShape(12.dp)) {
                    Text(tr("Open"), fontSize = 12.sp)
                }
            } else {
                Button(onClick = onInstall, shape = RoundedCornerShape(12.dp)) {
                    Text(tr("Install"), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BackendRow(label: String, installed: Boolean, onLaunch: () -> Unit) {
    GlassSurface(Modifier.fillMaxWidth(), radius = 18) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (installed) Color(0xFF34D399) else Color.White.copy(alpha = 0.2f))
            )
            Spacer(Modifier.width(12.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (installed) {
                TextButton(onClick = onLaunch) { Text(tr("Launch"), fontSize = 12.sp) }
            } else {
                Text(tr("Not installed"), color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp)
            }
        }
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
    onCheckHash: (String) -> Unit,
    onSavePc: (String, String) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mods by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var dlc by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pcEntries by remember { mutableStateOf<List<com.pcdeck.data.PcEntry>>(emptyList()) }
    var pcBackends by remember { mutableStateOf(com.pcdeck.data.BackendDetector(context).backends()) }
    var chosenExe by remember { mutableStateOf(container.manifest.exePath) }
    var chosenBackend by remember { mutableStateOf(container.manifest.backendPackage) }
    LaunchedEffect(container.name) {
        withContext(Dispatchers.IO) {
            pcEntries = com.pcdeck.data.PcLaunch.scanExecutables(context, container.uriString)
            if (chosenExe.isEmpty()) chosenExe = pcEntries.firstOrNull()?.path ?: ""
            val installed = pcBackends.filter { it.installed }
            if (chosenBackend.isEmpty()) {
                chosenBackend = installed.firstOrNull { b ->
                    com.pcdeck.data.PcLaunch.preferredBackends(
                        chosenExe.ifEmpty { container.manifest.mainFile }
                    ).any { it == b.id.lowercase() }
                }?.packageName ?: installed.firstOrNull()?.packageName ?: ""
            }
        }
    }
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
                    Spacer(Modifier.height(12.dp))
                    Text(tr("PC launch"), fontWeight = FontWeight.Bold)
                    Text(
                        tr("PC Deck finds the executable and hands it to an installed runtime."),
                        fontSize = 11.sp, color = Color.White.copy(alpha = 0.55f)
                    )
                    if (pcEntries.isEmpty()) {
                        Text(
                            tr("No .exe / .iso found in app/ yet — add a game archive or folder."),
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.45f)
                        )
                    } else {
                        pcEntries.take(6).forEach { e ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    e.path,
                                    fontSize = 11.sp,
                                    color = if (e.path == chosenExe) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { chosenExe = e.path }) {
                                    Text(if (e.path == chosenExe) "●" else "○", fontSize = 12.sp)
                                }
                            }
                        }
                        Text(tr("Runtime"), fontSize = 11.sp, color = Color.White.copy(alpha = 0.55f))
                        Row {
                            pcBackends.forEach { b ->
                                TextButton(
                                    onClick = { if (b.installed) chosenBackend = b.packageName },
                                    enabled = b.installed
                                ) {
                                    Text(
                                        (if (chosenBackend == b.packageName) "● " else "○ ") + b.label,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onSavePc(chosenExe, chosenBackend)
                                val uri = pcEntries.firstOrNull { it.path == chosenExe }?.uriString
                                if (chosenBackend.isNotEmpty()) {
                                    com.pcdeck.data.PcLaunch.launchPc(
                                        context, chosenBackend, uri?.let { Uri.parse(it) }, chosenExe
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(tr("Launch via runtime")) }
                    }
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
