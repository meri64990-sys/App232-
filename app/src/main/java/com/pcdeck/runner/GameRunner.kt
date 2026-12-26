package com.pcdeck.runner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pcdeck.boost.GameBoost
import com.pcdeck.boost.HudMonitor
import com.pcdeck.boost.HudState
import com.pcdeck.control.ControlOverlay
import com.pcdeck.control.ControlProfile
import com.pcdeck.control.KeyMapper
import com.pcdeck.data.BackendDetector
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.DeviceProfiler
import com.pcdeck.data.DocxParser
import com.pcdeck.data.SettingsStore
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.PCDeckTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

class RunnerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        // Full-screen, edge-to-edge, cutout-aware launch for every runner (HTML5, PDF, DOCX, media).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        val gameName = intent.getStringExtra("game") ?: ""
        val mainFile = intent.getStringExtra("mainFile") ?: ""
        val launchType = intent.getStringExtra("launchType") ?: "html"
        val containerUri = intent.getStringExtra("containerUri") ?: ""
        setContent {
            PCDeckTheme {
                RunnerScreen(
                    gameName = gameName,
                    mainFile = mainFile,
                    launchType = launchType,
                    containerUri = containerUri,
                    onExit = { finish() }
                )
            }
        }
    }
}

@Composable
fun RunnerScreen(
    gameName: String,
    mainFile: String,
    launchType: String,
    containerUri: String,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val manager = remember { ContainerManager(context, store) }
    var profile by remember { mutableStateOf(ControlProfile.preset("fps")) }
    var controlsVisible by remember { mutableStateOf(true) }
    var hudVisible by remember { mutableStateOf(true) }
    var gameBarOpen by remember { mutableStateOf(false) }
    var renderScale by remember { mutableIntStateOf(100) }
    var fpsLimit by remember { mutableIntStateOf(0) }
    var gyroOn by remember { mutableStateOf(false) }
    var hudState by remember { mutableStateOf(HudState()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sessionStart by remember { mutableStateOf(System.currentTimeMillis()) }
    var fpsSamples by remember { mutableStateOf(mutableListOf<Double>()) }

    LaunchedEffect(gameName) {
        sessionStart = System.currentTimeMillis()
        val saved = store.profileJson(gameName)
        if (saved != null) {
            try { profile = ControlProfile.fromJson(saved) } catch (_: Exception) { }
        }
        val boost = store.boostJson(gameName)
        if (boost.length() > 0) {
            renderScale = boost.optInt("renderScale", 100)
            fpsLimit = boost.optInt("fpsLimit", 0)
        } else {
            // First launch of this game: start from what the device can actually handle.
            val device = DeviceProfiler.detect(context)
            renderScale = device.recommendedRenderScale
            fpsLimit = device.recommendedFpsLimit
        }
        GameBoost.applyToActivity(context as android.app.Activity, GameBoost.profileDefaults(profile.name))
    }

    fun dispatchJs(js: String) {
        webViewRef?.post { webViewRef?.evaluateJavascript(js, null) }
    }

    fun onKey(key: String, down: Boolean) {
        if (key == "MouseLeft" || key == "MouseRight") {
            val type = if (down) "mousedown" else "mouseup"
            dispatchJs(
                """
                (function(){
                  var e = new MouseEvent('$type', {button:${if (key == "MouseLeft") 0 else 2}, bubbles:true, cancelable:true});
                  window.dispatchEvent(e); document.dispatchEvent(e);
                })();
                """.trimIndent()
            )
        } else {
            KeyMapper.dispatchJs(::dispatchJs, key, if (down) "keydown" else "keyup")
        }
    }

    fun onMove(x: Float, y: Float) {
        val map = com.pcdeck.control.joystickToWasd(x, y)
        for ((k, v) in map) {
            KeyMapper.dispatchJs(::dispatchJs, k, if (v) "keydown" else "keyup")
        }
    }

    fun onMouseMove(dx: Float, dy: Float) {
        dispatchJs(
            """
            (function(){
              var e = new MouseEvent('mousemove', {movementX:$dx, movementY:$dy, bubbles:true, cancelable:true});
              window.dispatchEvent(e); document.dispatchEvent(e);
            })();
            """.trimIndent()
        )
    }

    fun onWheel(key: String) {
        KeyMapper.dispatchJs(::dispatchJs, key, "keydown")
        KeyMapper.dispatchJs(::dispatchJs, key, "keyup")
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0D12))) {
        when (launchType) {
            "html" -> HtmlGameView(
                gameName = gameName,
                mainFile = mainFile,
                containerUri = containerUri,
                renderScale = renderScale,
                upscaleFilter = "bilinear",
                onReady = { wv -> webViewRef = wv; loading = false },
                onError = { error = it; loading = false }
            )
            "text", "config" -> TextRunner(gameName, mainFile, containerUri)
            "pdf" -> PdfRunner(gameName, mainFile, containerUri)
            "docx" -> DocxRunner(gameName, mainFile, containerUri)
            "media", "image", "video", "audio" -> MediaRunner(gameName, mainFile, containerUri)
            "archive" -> ZipRunner(gameName, mainFile, containerUri, onExit)
            "external", "binary" -> ExternalRunner(gameName, mainFile, containerUri, onExit)
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Unsupported launch type: $launchType", color = Color.White)
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF22D3EE))
            }
        }
        if (error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: "", color = Color.White)
                    Button(onClick = onExit) { Text(tr("Exit")) }
                }
            }
        }

        // Control overlay (multitouch)
        ControlOverlay(
            profile = profile.copy(gyroEnabled = gyroOn),
            visible = controlsVisible,
            onKey = ::onKey,
            onMove = ::onMove,
            onMouseMove = ::onMouseMove,
            onWheel = ::onWheel,
            modifier = Modifier.fillMaxSize()
        )

        // HUD
        if (hudVisible) {
            HudMonitor(
                running = true,
                fpsLimit = fpsLimit,
                onStats = {
                    hudState = it
                    fpsSamples.add(it.fps)
                },
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
            )
        }

        // Game Bar (swipe from edge simulated by top bar button + edge tap)
        Row(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            Button(onClick = { gameBarOpen = !gameBarOpen }) { Text(tr("Game Bar")) }
            Button(onClick = { controlsVisible = !controlsVisible }) {
                Text(if (controlsVisible) "Hide" else "Show")
            }
            Button(onClick = { hudVisible = !hudVisible }) { Text(tr("HUD")) }
        }
        if (gameBarOpen) {
            GameBarPanel(
                renderScale = renderScale,
                fpsLimit = fpsLimit,
                gyroOn = gyroOn,
                onScale = { renderScale = it },
                onFps = { fpsLimit = it },
                onGyro = { gyroOn = it },
                onBackup = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        com.pcdeck.data.BackupManager(context, store).backupSaves(gameName)
                    }
                },
                onCleanCache = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        manager.cleanLogsTemp(gameName)
                        withContext(Dispatchers.Main) {
                            webViewRef?.clearCache(true)
                        }
                    }
                },
                onExit = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        val duration = System.currentTimeMillis() - sessionStart
                        val avg = if (fpsSamples.isNotEmpty()) fpsSamples.average() else 0.0
                        val min = fpsSamples.minOrNull() ?: 0.0
                        store.addSession(
                            com.pcdeck.data.SessionRecord(
                                gameName, sessionStart, duration, avg, min, hudState.peakTempC
                            )
                        )
                        manager.updateManifestByName(gameName) { m ->
                            m.copy(
                                totalPlayMs = m.totalPlayMs + duration,
                                lastPlayedMs = System.currentTimeMillis()
                            )
                        }
                        if (store.autoBackupSaves) {
                            com.pcdeck.data.BackupManager(context, store).backupSaves(gameName)
                        }
                        store.lastGame = gameName
                    }
                    onExit()
                },
                modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp)
            )
        }
    }
}

@Composable
private fun HtmlGameView(
    gameName: String,
    mainFile: String,
    containerUri: String,
    renderScale: Int,
    upscaleFilter: String,
    onReady: (WebView) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    LaunchedEffect(renderScale) {
        if (renderScale != 100) {
            webView?.evaluateJavascript(GameBoost.webViewScaleJs(renderScale, upscaleFilter), null)
        }
    }
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript(GameBoost.webViewScaleJs(renderScale, upscaleFilter), null)
                    }
                }
                webView = this
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                            ctx, Uri.parse(containerUri)
                        )
                        val appDir = root?.findFile("app")
                        val mainDoc = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                        val htmlFile = mainDoc ?: appDir?.listFiles()?.firstOrNull {
                            (it.name ?: "").endsWith(".html", ignoreCase = true)
                        }
                        val zipFile = mainDoc ?: appDir?.listFiles()?.firstOrNull {
                            (it.name ?: "").endsWith(".zip", ignoreCase = true)
                        }
                        val tmpDir = File(ctx.cacheDir, "pcdeck_$gameName")
                        tmpDir.deleteRecursively()
                        tmpDir.mkdirs()
                        if (htmlFile != null && (htmlFile.name ?: "").endsWith(".html", ignoreCase = true)) {
                            val dest = File(tmpDir, htmlFile.name ?: "index.html")
                            ctx.contentResolver.openInputStream(htmlFile.uri)?.use { input ->
                                dest.outputStream().use { out -> input.copyTo(out) }
                            }
                            withContext(Dispatchers.Main) {
                                loadUrl("file://${dest.absolutePath}")
                                onReady(this@apply)
                            }
                        } else if (zipFile != null && (zipFile.name ?: "").endsWith(".zip", ignoreCase = true)) {
                            ctx.contentResolver.openInputStream(zipFile.uri)?.use { input ->
                                ZipInputStream(input).use { zip ->
                                    var e = zip.nextEntry
                                    while (e != null) {
                                        val outFile = File(tmpDir, e.name)
                                        outFile.parentFile?.mkdirs()
                                        if (!e.isDirectory) {
                                            outFile.outputStream().use { out -> zip.copyTo(out) }
                                        }
                                        zip.closeEntry()
                                        e = zip.nextEntry
                                    }
                                }
                            }
                            val index = File(tmpDir, "index.html").takeIf { it.exists() }
                                ?: tmpDir.walkTopDown().firstOrNull { it.name == "index.html" }
                            if (index != null) {
                                withContext(Dispatchers.Main) {
                                    loadUrl("file://${index.absolutePath}")
                                    onReady(this@apply)
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    onError("index.html not found in archive")
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                onError("No .html or .zip with index.html in app/")
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { onError(e.message ?: "Load failed") }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun TextRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                context, Uri.parse(containerUri)
            )
            val appDir = root?.findFile("app")
            val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
            val target = f ?: appDir?.listFiles()?.firstOrNull { it.isFile }
            if (target != null) {
                val bytes = context.contentResolver.openInputStream(target.uri)?.use { it.readBytes() }
                    ?: ByteArray(0)
                text = String(bytes, Charsets.UTF_8)
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        items(text.lines()) { line -> Text(line, color = Color.White, style = MaterialTheme.typography.bodySmall) }
    }
}

private fun renderPdfPage(
    r: android.graphics.pdf.PdfRenderer,
    pageIndex: Int,
    zoom: Float
): android.graphics.Bitmap? {
    if (pageIndex < 0 || pageIndex >= r.pageCount) return null
    val pg = r.openPage(pageIndex)
    val w = (pg.width * zoom).toInt().coerceIn(1, 4096)
    val h = (pg.height * zoom).toInt().coerceIn(1, 4096)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.WHITE)
    pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    pg.close()
    return bmp
}

@Composable
private fun PdfRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var renderer by remember { mutableStateOf<android.graphics.pdf.PdfRenderer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                    context, Uri.parse(containerUri)
                )
                val appDir = root?.findFile("app")
                val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                val target = f ?: appDir?.listFiles()?.firstOrNull {
                    (it.name ?: "").endsWith(".pdf", ignoreCase = true)
                }
                if (target == null) {
                    error = "PDF not found in app/"
                    return@runCatching
                }
                val fd = context.contentResolver.openFileDescriptor(target.uri, "r")
                if (fd == null) {
                    error = "Cannot open PDF"
                    return@runCatching
                }
                val r = android.graphics.pdf.PdfRenderer(fd)
                renderer = r
                pageCount = r.pageCount
                bitmap = renderPdfPage(r, 0, 1f)
            }.onFailure { error = it.message ?: "PDF error" }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            renderer = null
            bitmap = null
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                if (page > 0) {
                    page--
                    renderer?.let { bitmap = renderPdfPage(it, page, zoom) }
                }
            }) { Text(tr("Prev")) }
            Text(
                text = "Page ${page + 1} / $pageCount",
                color = Color.White,
                modifier = Modifier.padding(12.dp)
            )
            Button(onClick = {
                if (page < pageCount - 1) {
                    page++
                    renderer?.let { bitmap = renderPdfPage(it, page, zoom) }
                }
            }) { Text(tr("Next")) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Zoom"), color = Color.White, modifier = Modifier.padding(12.dp))
            Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 0.5f..3f,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { renderer?.let { bitmap = renderPdfPage(it, page, zoom) } }) {
                Text(tr("Apply"))
            }
        }
        error?.let { Text(it, color = Color(0xFFFF6B6B), modifier = Modifier.padding(8.dp)) }
        bitmap?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "PDF page",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}



@Composable
private fun ZipRunner(
    gameName: String,
    mainFile: String,
    containerUri: String,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf<List<com.pcdeck.data.ZipEntryInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                    context, Uri.parse(containerUri)
                )
                val appDir = root?.findFile("app")
                val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                val target = f ?: appDir?.listFiles()?.firstOrNull {
                    (it.name ?: "").endsWith(".zip", ignoreCase = true)
                }
                if (target != null) {
                    entries = com.pcdeck.data.ZipBrowser.list(context, target.uri)
                }
            }
            withContext(Dispatchers.Main) { loading = false }
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text(gameName, color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text(
            tr("Archive without index.html — browse the contents or unpack it in File Hub."),
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodySmall
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
        if (loading) {
            CircularProgressIndicator(color = Color(0xFF22D3EE))
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(entries) { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(
                            e.name,
                            color = Color.White.copy(alpha = if (e.isDirectory) 0.55f else 0.9f),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (e.isDirectory) "" else com.pcdeck.data.formatBytes(e.sizeBytes),
                            color = Color.White.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text(tr("Exit")) }
    }
}

@Composable
private fun DocxRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var paragraphs by remember { mutableStateOf<List<String>>(emptyList()) }
    var tables by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                    context, Uri.parse(containerUri)
                )
                val appDir = root?.findFile("app")
                val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                val target = f ?: appDir?.listFiles()?.firstOrNull {
                    (it.name ?: "").endsWith(".docx", ignoreCase = true)
                }
                if (target == null) {
                    error = "DOCX not found in app/"
                } else {
                    val info = DocxParser.parse(context, target.uri)
                    paragraphs = info.paragraphs
                    tables = info.tables
                }
            }.onFailure { error = it.message ?: "DOCX error" }
            withContext(Dispatchers.Main) { loading = false }
        }
    }

    Box(Modifier.fillMaxSize().padding(16.dp)) {
        if (loading) {
            CircularProgressIndicator(color = Color(0xFF22D3EE), modifier = Modifier.align(Alignment.Center))
        } else if (error != null) {
            Text(error ?: "", color = Color(0xFFFF6B6B), modifier = Modifier.align(Alignment.Center))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Text(
                        "DOCX · " + paragraphs.size + " " + tr("paragraphs") +
                            (if (tables > 0) " · " + tables + " " + tr("tables") else ""),
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                items(paragraphs) { line ->
                    if (line.isNotBlank()) {
                        Text(line, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.foundation.layout.Spacer(Modifier.padding(3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalRunner(
    gameName: String,
    mainFile: String,
    containerUri: String,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val backends = remember { BackendDetector(context).backends() }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var mime by remember { mutableStateOf("application/octet-stream") }

    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                context, Uri.parse(containerUri)
            )
            val appDir = root?.findFile("app")
            val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
            val target = f ?: appDir?.listFiles()?.firstOrNull { it.isFile }
            if (target != null) {
                fileUri = target.uri
                mime = context.contentResolver.getType(target.uri) ?: "application/octet-stream"
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(20.dp)) {
        item {
            Text(
                gameName,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                tr("PC binary — launched through a real backend on this device. No fake x86_64 execution."),
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        }
        val installed = backends.filter { it.installed }
        if (installed.isEmpty()) {
            item {
                Text(
                    tr("No PC backend installed. Install Winlator / GameHub / RetroArch and try again."),
                    color = Color(0xFFF59E0B)
                )
            }
        } else {
            items(installed) { b ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(b.label, color = Color.White, style = MaterialTheme.typography.titleSmall)
                        Text(b.packageName, color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall)
                    }
                    Button(onClick = {
                        val uri = fileUri
                        if (uri != null) {
                            BackendDetector(context).launchBackend(b.packageName, uri, mime)
                        } else {
                            BackendDetector(context).launchBackend(b.packageName, null, null)
                        }
                    }) { Text(tr("Launch")) }
                }
            }
        }
        item {
            androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
            Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text(tr("Exit")) }
        }
    }
}

@Composable
private fun MediaRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    var isVideo by remember { mutableStateOf(false) }
    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                context, Uri.parse(containerUri)
            )
            val appDir = root?.findFile("app")
            val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
            val target = f ?: appDir?.listFiles()?.firstOrNull { it.isFile }
            if (target != null) {
                uri = target.uri
                val n = (target.name ?: "").lowercase()
                isVideo = n.endsWith(".mp4") || n.endsWith(".webm") || n.endsWith(".mkv")
            }
        }
    }
    if (isVideo && uri != null) {
        AndroidView(factory = { ctx ->
            android.widget.VideoView(ctx).apply {
                setVideoURI(uri)
                android.widget.MediaController(ctx).also { setMediaController(it) }
                start()
            }
        }, modifier = Modifier.fillMaxSize())
    } else if (uri != null) {
        var bmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(uri) {
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri!!)?.use { input ->
                    bmp = android.graphics.BitmapFactory.decodeStream(input)
                }
            }
        }
        bmp?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Image",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun GameBarPanel(
    renderScale: Int,
    fpsLimit: Int,
    gyroOn: Boolean,
    onScale: (Int) -> Unit,
    onFps: (Int) -> Unit,
    onGyro: (Boolean) -> Unit,
    onBackup: () -> Unit,
    onCleanCache: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF141821), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(tr("Game Bar"), color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Resolution: $renderScale%", color = Color.White)
        Slider(value = renderScale.toFloat(), onValueChange = { onScale(it.toInt()) }, valueRange = 50f..100f)
        Text("FPS limit: ${if (fpsLimit == 0) "Unlimited" else fpsLimit}", color = Color.White)
        Row {
            GameBoost.FPS_PRESETS.forEach { fps ->
                Button(onClick = { onFps(fps) }, modifier = Modifier.padding(2.dp)) {
                    Text(if (fps == 0) "∞" else fps.toString())
                }
            }
        }
        Row {
            Button(onClick = { onGyro(!gyroOn) }) { Text(if (gyroOn) "Gyro ON" else "Gyro OFF") }
            Button(onClick = onBackup) { Text(tr("Backup saves")) }
        }
        Row {
            Button(onClick = onCleanCache) { Text(tr("Clean cache")) }
            Button(onClick = onExit) { Text(tr("Exit game")) }
        }
    }
}
