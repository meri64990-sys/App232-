package com.pcdeck.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream

/**
 * One-tap adding of PC content.
 *
 * The user picks a file (or several) — the container, the folder layout and the manifest are
 * created automatically, and the launch type is detected from the file itself, so nothing has to
 * be chosen by hand:
 *
 *   game.zip with index.html   -> container + app/ + launch html (WebView extracts the archive)
 *   page.html / .htm           -> container + app/ + launch html
 *   page.pdf                   -> launch pdf (built-in PdfRenderer)
 *   doc.docx                   -> launch docx (built-in parser)
 *   notes.txt / .ini / .cfg    -> launch text
 *   movie.mp4 / picture.png    -> launch media
 *   song.mp3                   -> launch media
 *   game.exe / .dll / .iso     -> launch external (honest backend hand-off, no fake x86_64)
 */
object QuickAdd {

    private val HTML = setOf("html", "htm")
    private val TEXT = setOf(
        "txt", "md", "ini", "cfg", "conf", "json", "xml", "log", "csv", "yaml", "yml", "bat", "cmd"
    )
    private val DOCS = setOf("pdf", "docx")
    private val IMAGE = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    private val VIDEO = setOf("mp4", "webm", "mkv", "mov", "avi", "3gp")
    private val AUDIO = setOf("mp3", "ogg", "wav", "flac", "m4a", "opus")
    private val BINARY = setOf("exe", "dll", "msi", "bin", "iso", "img", "apk", "jar", "unity3d")
    private val ARCHIVE = setOf("zip", "7z", "rar", "tar", "gz")

    data class Kind(val type: String, val launchType: String)

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase()

    fun classify(fileName: String): Kind {
        val ext = extensionOf(fileName)
        return when {
            ext in HTML -> Kind("game", "html")
            ext in DOCS -> Kind("document", if (ext == "pdf") "pdf" else "docx")
            ext in TEXT -> Kind("document", "text")
            ext in IMAGE || ext in VIDEO || ext in AUDIO -> Kind("media", "media")
            ext in BINARY -> Kind("app", "external")
            ext in ARCHIVE -> Kind("game", "html")
            else -> Kind("game", "html")
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        var name: String? = null
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) name = cursor.getString(idx)
            }
        } catch (_: Exception) {
        }
        if (name.isNullOrBlank()) name = uri.lastPathSegment?.substringAfterLast('/')
        return name
    }

    /** A zip is a game only when it really contains index.html — otherwise it stays an archive. */
    private fun zipHasIndex(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    var guard = 0
                    while (entry != null && guard < 500) {
                        val n = entry.name.lowercase()
                        if (n.endsWith("index.html") || n.endsWith("index.htm")) return true
                        zip.closeEntry()
                        entry = zip.nextEntry
                        guard++
                    }
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun sanitize(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().trim('.')
        return cleaned.ifBlank { "Game" }.take(48)
    }

    private suspend fun uniqueName(manager: ContainerManager, base: String): String =
        withContext(Dispatchers.IO) {
            val taken = manager.listContainers().map { it.name }.toSet()
            if (!taken.contains(base)) return@withContext base
            var i = 2
            while (taken.contains("$base ($i)")) i++
            "$base ($i)"
        }

    /**
     * Creates a container for a single picked file and puts the file into `app/`.
     * Returns the container name, or null when the SAF folder is not ready.
     */
    suspend fun addFile(
        context: Context,
        manager: ContainerManager,
        uri: Uri,
        overrideName: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val fileName = overrideName ?: queryDisplayName(context, uri) ?: "Game.dat"
        val ext = extensionOf(fileName)
        val baseName = sanitize(fileName.substringBeforeLast('.', fileName))
        val kind = when {
            ext == "zip" && !zipHasIndex(context, uri) -> Kind("archive", "archive")
            else -> classify(fileName)
        }
        val container = uniqueName(manager, baseName)
        if (!manager.createContainer(container, kind.type, kind.launchType)) return@withContext null
        val stored = manager.importFileNamed(container, "app", uri, fileName) ?: return@withContext null

        var launchType = kind.launchType
        var exePath = ""

        // A game archive is unpacked right away, so the launcher can find the real .exe inside.
        if (extensionOf(stored) == "zip" && !zipHasIndex(context, uri)) {
            manager.extractZipIntoApp(container, stored)
            val containerUri = manager.listContainers().firstOrNull { it.name == container }?.uriString
            val entries = if (containerUri != null) PcLaunch.scanExecutables(context, containerUri) else emptyList()
            val exe = entries.firstOrNull()
            if (exe != null) {
                exePath = exe.path
                launchType = "external"
            } else {
                launchType = "archive"
            }
        }

        val backend = pickBackend(context, exePath.ifEmpty { stored })

        manager.updateManifestByName(container) { m ->
            m.copy(
                type = kind.type,
                launchType = launchType,
                mainFile = stored,
                exePath = exePath,
                backendPackage = backend
            )
        }
        container
    }

    /** First installed runtime that can take this kind of file (Winlator, GameHub, …). */
    fun pickBackend(context: Context, fileName: String): String {
        val preferred = PcLaunch.preferredBackends(fileName)
        val installed = BackendDetector(context).backends().filter { it.installed }
        return installed.firstOrNull { b -> preferred.any { it == b.id.lowercase() } }?.packageName
            ?: installed.firstOrNull()?.packageName
            ?: ""
    }

    /** Adds a whole picked folder as a container (`app/` gets the full tree). */
    suspend fun addFolder(
        manager: ContainerManager,
        treeUri: Uri,
        displayName: String?
    ): String? = withContext(Dispatchers.IO) {
        val baseName = sanitize(displayName ?: "Game")
        val container = uniqueName(manager, baseName)
        if (!manager.createContainer(container, "game", "html")) return@withContext null
        manager.importFolderToContainer(container, "app", treeUri)
        manager.updateManifestByName(container) { m -> m.copy(type = "game", launchType = "html") }
        container
    }
}
