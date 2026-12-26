package com.pcdeck.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.FileEntry
import com.pcdeck.data.FileHub
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.formatBytes
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.ScreenTitle
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.launch

@Composable
fun FilesScreen(
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    onPickStorage: () -> Unit
) {
    val context = LocalContext.current
    val hub = remember { FileHub(context, store) }
    val scope = rememberCoroutineScope()
    var currentUri by remember { mutableStateOf(storageUri ?: "") }
    var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }
    var selected by remember { mutableStateOf<FileEntry?>(null) }
    var favorites by remember { mutableStateOf(store.getFavorites()) }
    var recent by remember { mutableStateOf(store.getRecent()) }
    var showEditor by remember { mutableStateOf(false) }
    var showViewer by remember { mutableStateOf<String?>(null) }
    var showDiagnostics by remember { mutableStateOf(false) }

    suspend fun load(uri: String) {
        if (uri.isEmpty()) return
        loading = true
        entries = hub.listDir(uri)
        loading = false
    }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            currentUri = storageUri
            load(storageUri)
        }
    }

    if (storageUri == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("Select storage folder first"), color = Color.White)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onPickStorage) { Text(tr("Choose PCDeck folder")) }
            }
        }
        return
    }

    val filtered = if (query.isBlank()) entries else entries.filter { it.name.contains(query, ignoreCase = true) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenTitle(tr("File Hub"), tr("Everything inside PCDeck/"))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text(tr("Search files…")) }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("all" to "All", "games" to "Games", "docs" to "Docs", "configs" to "Configs", "archives" to "Archives", "media" to "Media", "system" to "System")) { (id, label) ->
                val active = category == id
                val accent = MaterialTheme.colorScheme.primary
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                        .border(
                            1.dp,
                            if (active) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            category = id
                            if (id != "all") {
                                scope.launch { entries = hub.search(storageUri, query, id) }
                            } else scope.launch { load(currentUri) }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        label,
                        color = if (active) accent else Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Button(onClick = {
                scope.launch {
                    entries = hub.search(storageUri, query, category)
                }
            }) { Text(tr("Search")) }
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { showDiagnostics = true }) { Text(tr("Diagnostics")) }
        }
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF22D3EE))
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered) { e ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Color(0xFF161B24), Color(0xFF11151D))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                        .clickable {
                            if (e.isDirectory) {
                                currentUri = e.uriString
                                scope.launch { load(e.uriString) }
                            } else {
                                selected = e
                                hub.pushRecent(e.uriString)
                                recent = store.getRecent()
                            }
                        }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (e.isDirectory) "▣" else (e.name.substringAfterLast('.', "").uppercase().take(3).ifEmpty { "FIL" }),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.padding(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 14.sp)
                        Text(
                            formatBytes(e.sizeBytes) + " · " + (e.mimeType ?: ""),
                            color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp
                        )
                    }
                    TextButton(onClick = {
                        store.toggleFavorite(e.uriString)
                        favorites = store.getFavorites()
                    }) { Text(if (store.isFavorite(e.uriString)) "★" else "☆") }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            Text(tr("Favorites"), color = Color.White, fontWeight = FontWeight.Bold)
            favorites.take(5).forEach { f ->
                Text(f.substringAfterLast("/"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        if (recent.isNotEmpty()) {
            Text(tr("Recent"), color = Color.White, fontWeight = FontWeight.Bold)
            recent.take(5).forEach { r ->
                Text(r.substringAfterLast("/"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
    }

    selected?.let { e ->
        FileActionsDialog(
            entry = e,
            currentDir = currentUri,
            onDismiss = { selected = null },
            onOpen = {
                val n = e.name.lowercase()
                when {
                    n.endsWith(".ini") || n.endsWith(".cfg") || n.endsWith(".xml") ||
                        n.endsWith(".json") || n.endsWith(".txt") || n.endsWith(".log") ||
                        n.endsWith(".md") || n.endsWith(".csv") -> showEditor = true
                    n.endsWith(".pdf") || n.endsWith(".docx") || n.endsWith(".zip") ||
                        n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".bin") -> showViewer = e.uriString
                    else -> {
                        BackendDetector(context).openWithSystem(Uri.parse(e.uriString), e.mimeType ?: "*/*")
                    }
                }
            },
            onCopy = {
                scope.launch {
                    hub.copyTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            },
            onMove = {
                scope.launch {
                    hub.moveTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            },
            onDelete = {
                scope.launch {
                    hub.delete(e.uriString)
                    load(currentUri)
                    selected = null
                }
            },
            onArchive = {
                scope.launch {
                    hub.archiveTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            }
        )
    }

    if (showEditor && selected != null) {
        ConfigEditorScreen(
            uriString = selected!!.uriString,
            fileName = selected!!.name,
            onClose = { showEditor = false; selected = null }
        )
    }

    if (showViewer != null) {
        FileViewerScreen(
            uriString = showViewer!!,
            fileName = selected?.name ?: "file",
            onClose = { showViewer = null; selected = null }
        )
    }

    if (showDiagnostics) {
        DiagnosticsScreen(
            storageUri = storageUri,
            manager = manager,
            onClose = { showDiagnostics = false }
        )
    }
}

@Composable
private fun FileActionsDialog(
    entry: FileEntry,
    currentDir: String,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.name) },
        text = {
            Column {
                Text("${formatBytes(entry.sizeBytes)} · ${entry.mimeType ?: ""}")
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text(tr("Open / Preview")) }
                Spacer(Modifier.height(6.dp))
                Row {
                    Button(onClick = onCopy) { Text(tr("Copy")) }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = onMove) { Text(tr("Move")) }
                }
                Row {
                    Button(onClick = onArchive) { Text(tr("Archive")) }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = onDelete) { Text(tr("Delete")) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Close")) } }
    )
}
