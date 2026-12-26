package com.pcdeck.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.DocxParser
import com.pcdeck.data.FileHub
import com.pcdeck.data.HexReader
import com.pcdeck.data.PeAnalyzer
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.ZipBrowser
import com.pcdeck.data.formatBytes
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ConfigEditorScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val hub = remember { FileHub(context, store) }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var original by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var backups by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(uriString) {
        text = hub.readText(uriString)
        original = text
        backups = hub.listBackups(uriString)
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Config editor: $fileName", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tr("Auto-backup .bak in configs/auto-backups/ before each save"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        OutlinedTextField(
            value = text, onValueChange = { text = it; saved = false },
            modifier = Modifier.fillMaxWidth().weight(1f),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.White)
        )
        Spacer(Modifier.height(8.dp))
        Row {
            OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text(tr("Find")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text(tr("Replace")) }, modifier = Modifier.weight(1f))
        }
        Button(onClick = {
            if (find.isNotEmpty()) text = text.replace(find, replace)
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Find & replace")) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            scope.launch {
                hub.createBackupBak(uriString)
                hub.writeText(uriString, text)
                original = text
                saved = true
                backups = hub.listBackups(uriString)
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Save (with .bak)")) }
        if (saved) Text(tr("Saved"), color = Color(0xFF34D399))
        if (text != original) {
            Text(tr("Diff (was / now):"), color = Color.White, fontWeight = FontWeight.Bold)
            Text("Was: ${original.take(500)}", color = Color(0xFFF87171), fontSize = 11.sp)
            Text("Now: ${text.take(500)}", color = Color(0xFF34D399), fontSize = 11.sp)
        }
        if (backups.isNotEmpty()) {
            Text(tr("Backups (rollback in 1 tap):"), color = Color.White, fontWeight = FontWeight.Bold)
            backups.take(5).forEach { b ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(b.name, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        scope.launch {
                            val restored = hub.readText(b.uriString)
                            hub.writeText(uriString, restored)
                            text = restored
                            original = restored
                        }
                    }) { Text(tr("Rollback")) }
                }
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun FileViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val n = fileName.lowercase()
    when {
        n.endsWith(".pdf") -> PdfViewerScreen(uriString, fileName, onClose)
        n.endsWith(".docx") -> DocxViewerScreen(uriString, fileName, onClose)
        n.endsWith(".zip") -> ZipViewerScreen(uriString, fileName, onClose)
        n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".bin") || n.endsWith(".msi") ->
            PeAnalyzerScreen(uriString, fileName, onClose)
        else -> HexViewerScreen(uriString, fileName, onClose)
    }
}

@Composable
fun PdfViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var renderer by remember { mutableStateOf<android.graphics.pdf.PdfRenderer?>(null) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var bookmarks by remember { mutableStateOf<List<String>>(emptyList()) }

    fun renderPage(r: android.graphics.pdf.PdfRenderer, p: Int, z: Float) {
        if (p !in 0 until r.pageCount) return
        val pg = r.openPage(p)
        val w = (pg.width * z).toInt().coerceAtLeast(1)
        val h = (pg.height * z).toInt().coerceAtLeast(1)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        pg.close()
        bitmap = bmp
    }

    LaunchedEffect(uriString) {
        withContext(Dispatchers.IO) {
            val fd = context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
            if (fd != null) {
                val r = android.graphics.pdf.PdfRenderer(fd)
                renderer = r
                pageCount = r.pageCount
                renderPage(r, page, zoom)
                bookmarks = (0 until r.pageCount).map { "Page ${it + 1}" }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("PDF: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        Row {
            Button(onClick = { if (page > 0) { page--; renderer?.let { renderPage(it, page, zoom) } } }) { Text(tr("Prev")) }
            Text("Page ${page + 1} / $pageCount", color = Color.White, modifier = Modifier.padding(12.dp))
            Button(onClick = { if (page < pageCount - 1) { page++; renderer?.let { renderPage(it, page, zoom) } } }) { Text(tr("Next")) }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(tr("Zoom"), color = Color.White)
            Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.5f..3f, modifier = Modifier.weight(1f))
            Button(onClick = { renderer?.let { renderPage(it, page, zoom) } }) { Text(tr("Apply")) }
        }
        if (bookmarks.isNotEmpty()) {
            Text("Bookmarks: ${bookmarks.joinToString(", ")}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        }
        bitmap?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "PDF page",
                modifier = Modifier.fillMaxSize()
            )
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun DocxViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var paragraphs by remember { mutableStateOf<List<String>>(emptyList()) }
    var tables by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(uriString) {
        val info = DocxParser.parse(context, Uri.parse(uriString))
        paragraphs = info.paragraphs
        tables = info.tables
        loading = false
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("DOCX: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        Text("Paragraphs: ${paragraphs.size} · Tables: $tables", color = Color.White.copy(alpha = 0.7f))
        LazyColumn(Modifier.weight(1f)) {
            items(paragraphs) { p ->
                Text(p, color = Color.White, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun ZipViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<com.pcdeck.data.ZipEntryInfo>>(emptyList()) }
    var preview by remember { mutableStateOf("") }
    var selectedEntry by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uriString) {
        entries = ZipBrowser.list(context, Uri.parse(uriString))
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("ZIP: $fileName (${entries.size} entries)", color = Color.White, fontWeight = FontWeight.Bold)
        Text(tr("Tree preview without full unpacking · selective extraction"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f)) {
            items(entries) { e ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard).padding(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        "${if (e.isDirectory) "📁" else "📄"} ${e.name} (${formatBytes(e.sizeBytes)})",
                        color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp
                    )
                    if (!e.isDirectory) {
                        TextButton(onClick = {
                            selectedEntry = e.name
                            scope.launch {
                                preview = ZipBrowser.previewText(context, Uri.parse(uriString), e.name)
                            }
                        }) { Text(tr("Preview")) }
                    }
                }
            }
        }
        if (preview.isNotEmpty()) {
            Text(preview.take(3000), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun HexViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var offset by remember { mutableStateOf(0L) }
    var hexText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    suspend fun loadChunk(off: Long) {
        loading = true
        val bytes = HexReader.readChunk(context, Uri.parse(uriString), off, 4096)
        hexText = HexReader.formatHex(bytes, off)
        loading = false
    }
    LaunchedEffect(uriString) { loadChunk(0L) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("HEX: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        Text(tr("Chunked view — file is not loaded fully into RAM"), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Row {
            Button(onClick = { offset = (offset - 4096).coerceAtLeast(0); scopeLoad(offset) { loadChunk(it) } }) { Text(tr("Prev chunk")) }
            Text("Offset: $offset", color = Color.White, modifier = Modifier.padding(12.dp))
            Button(onClick = { offset += 4096; scopeLoad(offset) { loadChunk(it) } }) { Text(tr("Next chunk")) }
        }
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        Text(
            hexText, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
        )
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

private fun scopeLoad(off: Long, block: suspend (Long) -> Unit) {
    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { block(off) }
}

@Composable
fun PeAnalyzerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<com.pcdeck.data.PeInfo?>(null) }
    LaunchedEffect(uriString) {
        info = PeAnalyzer.analyze(context, Uri.parse(uriString))
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Binary analyzer: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        info?.let { i ->
            Text("Magic: ${i.magic}", color = Color.White)
            Text("MZ: ${i.isMz} · PE: ${i.isPe} · Arch: ${i.machine} · PE32+: ${i.isPe32Plus}", color = Color.White)
            Text("Size: ${formatBytes(i.sizeBytes)}", color = Color.White)
            Text("Sections: ${i.sections.joinToString(", ")}", color = Color.White)
            Text(tr("Strings (ASCII/UTF-16 preview):"), color = Color.White, fontWeight = FontWeight.Bold)
            LazyColumn(Modifier.weight(1f)) {
                items(i.strings) { s ->
                    Text(s, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        } ?: CircularProgressIndicator(color = Color(0xFF22D3EE))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun DiagnosticsScreen(storageUri: String, manager: ContainerManager, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf("") }
    var sessions by remember { mutableStateOf<List<com.pcdeck.data.SessionRecord>>(emptyList()) }
    LaunchedEffect(storageUri) {
        containers = manager.listContainers()
        sessions = SettingsStore(context).getSessions()
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr("Diagnostics & crash logs"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f)) {
            items(containers) { c ->
                Row(Modifier.fillMaxWidth().background(SurfaceCard).padding(8.dp)) {
                    Text(c.name, color = Color.White, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        selected = c.name
                        scope.launch { logs = manager.readLogs(c.name) }
                    }) { Text(tr("View logs")) }
                }
            }
            item {
                if (logs.isNotEmpty()) {
                    Text(logs.take(5000), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Text(tr("Sessions"), color = Color.White, fontWeight = FontWeight.Bold)
                sessions.forEach { s ->
                    Text(
                        "${s.gameName} · ${s.durationMs / 1000}s · avg ${s.avgFps} · min ${s.minFps} · peak ${s.peakTempC}°C",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                    )
                }
            }
        }
        Button(onClick = {
            scope.launch {
                val report = buildString {
                    appendLine("PC Deck diagnostics ${System.currentTimeMillis()}")
                    appendLine("Containers: ${containers.size}")
                    sessions.forEach { appendLine("${it.gameName} avg=${it.avgFps} min=${it.minFps}") }
                    if (logs.isNotEmpty()) appendLine(logs.take(2000))
                }
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, report)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Export report"))
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Export report")) }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}

@Composable
fun StorageAnalyzerScreen(storageUri: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var duplicates by remember { mutableStateOf<List<com.pcdeck.data.DuplicateGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr("Storage analyzer"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Button(onClick = {
            loading = true
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                duplicates = com.pcdeck.data.StorageAnalyzer(context).findDuplicates(storageUri)
                loading = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Find duplicates")) }
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        LazyColumn(Modifier.weight(1f)) {
            items(duplicates) { d ->
                Text(
                    "${formatBytes(d.sizeBytes)} × ${d.paths.size}: ${d.paths.joinToString(", ")}",
                    color = Color.White, fontSize = 12.sp
                )
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr("Close")) }
    }
}
