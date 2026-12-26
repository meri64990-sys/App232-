package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ContainerManager(private val context: Context, private val store: SettingsStore) {

    private fun root(): DocumentFile? {
        val uriStr = store.rootUri ?: return null
        val uri = Uri.parse(uriStr)
        return DocumentFile.fromTreeUri(context, uri)
    }

    fun hasStorage(): Boolean = store.rootUri != null && root() != null

    suspend fun ensureStructure(): Boolean = withContext(Dispatchers.IO) {
        val r = root() ?: return@withContext false
        for (top in listOf("Games", "Apps", "Backups", "Profiles")) {
            if (r.findFile(top) == null) r.createDirectory(top)
        }
        val games = r.findFile("Games") ?: return@withContext false
        for (sub in listOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")) {
            if (games.findFile(sub) == null) { /* per-container below */ }
        }
        true
    }

    private fun gamesDir(): DocumentFile? = root()?.findFile("Games")
    private fun backupsDir(): DocumentFile? = root()?.findFile("Backups")
    private fun profilesDir(): DocumentFile? = root()?.findFile("Profiles")

    suspend fun createContainer(name: String, type: String, launchType: String): Boolean =
        withContext(Dispatchers.IO) {
            val games = gamesDir() ?: return@withContext false
            if (games.findFile(name) != null) return@withContext false
            val dir = games.createDirectory(name) ?: return@withContext false
            for (sub in listOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")) {
                dir.createDirectory(sub)
            }
            dir.findFile("configs")?.createDirectory("auto-backups")
            val manifest = ContainerManifest(name = name, type = type, launchType = launchType)
            writeManifest(dir, manifest)
            true
        }

    suspend fun listContainers(): List<ContainerInfo> = withContext(Dispatchers.IO) {
        val games = gamesDir() ?: return@withContext emptyList()
        val out = mutableListOf<ContainerInfo>()
        for (child in games.listFiles()) {
            if (!child.isDirectory) continue
            val manifest = readManifest(child) ?: ContainerManifest(name = child.name ?: "?")
            val size = folderSize(child)
            val dlc = child.findFile("dlc")?.listFiles()?.count { it.isFile } ?: 0
            val modsFiles = child.findFile("mods")?.listFiles()?.filter { it.isFile } ?: emptyList()
            val enabled = modsFiles.count { !(it.name ?: "").endsWith(".disabled") }
            out.add(
                ContainerInfo(
                    name = child.name ?: manifest.name,
                    manifest = manifest,
                    uriString = child.uri.toString(),
                    sizeBytes = size,
                    dlcCount = dlc,
                    modsCount = modsFiles.size,
                    modsEnabled = enabled
                )
            )
        }
        out.sortedByDescending { it.manifest.lastPlayedMs }
    }

    suspend fun readManifest(containerDir: DocumentFile): ContainerManifest? =
        withContext(Dispatchers.IO) {
            val f = containerDir.findFile("manifest.json") ?: return@withContext null
            try {
                val bytes = readAll(context.contentResolver.openInputStream(f.uri))
                val o = JSONObject(String(bytes, Charsets.UTF_8))
                ContainerManifest(
                    name = o.optString("name", containerDir.name ?: "?"),
                    version = o.optString("version", "1.0.0"),
                    type = o.optString("type", "game"),
                    launchType = o.optString("launchType", "html"),
                    mainFile = o.optString("mainFile", ""),
                    exePath = o.optString("exePath", ""),
                    backendPackage = o.optString("backendPackage", ""),
                    poster = o.optString("poster", ""),
                    dlc = toList(o.optJSONArray("dlc")),
                    mods = toList(o.optJSONArray("mods")),
                    controlProfile = o.optString("controlProfile", ""),
                    boostProfile = o.optString("boostProfile", "balance"),
                    renderScale = o.optInt("renderScale", 100),
                    fpsLimit = o.optInt("fpsLimit", 0),
                    upscaleFilter = o.optString("upscaleFilter", "bilinear"),
                    totalPlayMs = o.optLong("totalPlayMs", 0L),
                    lastPlayedMs = o.optLong("lastPlayedMs", 0L),
                    createdMs = o.optLong("createdMs", System.currentTimeMillis())
                )
            } catch (_: Exception) { null }
        }

    suspend fun writeManifest(containerDir: DocumentFile, m: ContainerManifest) =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("name", m.name)
            o.put("version", m.version)
            o.put("type", m.type)
            o.put("launchType", m.launchType)
            o.put("mainFile", m.mainFile)
            o.put("exePath", m.exePath)
            o.put("backendPackage", m.backendPackage)
            o.put("poster", m.poster)
            o.put("dlc", JSONArray(m.dlc))
            o.put("mods", JSONArray(m.mods))
            o.put("controlProfile", m.controlProfile)
            o.put("boostProfile", m.boostProfile)
            o.put("renderScale", m.renderScale)
            o.put("fpsLimit", m.fpsLimit)
            o.put("upscaleFilter", m.upscaleFilter)
            o.put("totalPlayMs", m.totalPlayMs)
            o.put("lastPlayedMs", m.lastPlayedMs)
            o.put("createdMs", m.createdMs)
            var f = containerDir.findFile("manifest.json")
            if (f == null) f = containerDir.createFile("application/json", "manifest.json")
            if (f != null) {
                context.contentResolver.openOutputStream(f.uri, "wt")?.use { out ->
                    out.write(o.toString(2).toByteArray(Charsets.UTF_8))
                }
            }
        }

    suspend fun updateManifestByName(name: String, transform: (ContainerManifest) -> ContainerManifest) {
        val games = gamesDir() ?: return
        val dir = games.findFile(name) ?: return
        val cur = readManifest(dir) ?: ContainerManifest(name = name)
        writeManifest(dir, transform(cur))
    }

    suspend fun folderSize(dir: DocumentFile): Long = withContext(Dispatchers.IO) {
        var total = 0L
        fun walk(d: DocumentFile) {
            for (c in d.listFiles()) {
                if (c.isDirectory) walk(c) else total += c.length()
            }
        }
        walk(dir)
        total
    }

    suspend fun breakdown(containerDir: DocumentFile): StorageBreakdown =
        withContext(Dispatchers.IO) {
            fun sizeOf(sub: String): Long {
                val d = containerDir.findFile(sub) ?: return 0L
                var t = 0L
                fun walk(x: DocumentFile) {
                    for (c in x.listFiles()) {
                        if (c.isDirectory) walk(c) else t += c.length()
                    }
                }
                walk(d)
                return t
            }
            val known = setOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")
            var other = 0L
            for (c in containerDir.listFiles()) {
                if (c.name !in known) {
                    if (c.isDirectory) {
                        var t = 0L
                        fun walk(x: DocumentFile) {
                            for (cc in x.listFiles()) {
                                if (cc.isDirectory) walk(cc) else t += cc.length()
                            }
                        }
                        walk(c); other += t
                    } else other += c.length()
                }
            }
            StorageBreakdown(
                app = sizeOf("app"), dlc = sizeOf("dlc"), mods = sizeOf("mods"),
                configs = sizeOf("configs"), saves = sizeOf("saves"),
                logs = sizeOf("logs"), temp = sizeOf("temp"), other = other
            )
        }

    suspend fun listSubFiles(containerName: String, sub: String): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val dir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext emptyList()
            dir.listFiles().map {
                FileEntry(it.name ?: "?", it.uri.toString(), it.isDirectory, it.length(), it.lastModified(), it.type)
            }
        }

    suspend fun toggleMod(containerName: String, modName: String): Boolean =
        withContext(Dispatchers.IO) {
            val modsDir = gamesDir()?.findFile(containerName)?.findFile("mods") ?: return@withContext false
            val file = modsDir.findFile(modName) ?: return@withContext false
            val disabled = modName.endsWith(".disabled")
            val newName = if (disabled) modName.removeSuffix(".disabled") else "$modName.disabled"
            if (modsDir.findFile(newName) != null) return@withContext false
            val ok = file.renameTo(newName)
            if (ok) {
                updateManifestByName(containerName) { m ->
                    val mods = m.mods.toMutableList()
                    val idx = mods.indexOf(modName)
                    if (idx >= 0) mods[idx] = newName
                    m.copy(mods = mods)
                }
            }
            ok
        }

    suspend fun registerDlcMod(containerName: String, sub: String, fileName: String) {
        updateManifestByName(containerName) { m ->
            if (sub == "dlc" && fileName !in m.dlc) m.copy(dlc = m.dlc + fileName)
            else if (sub == "mods" && fileName !in m.mods) m.copy(mods = m.mods + fileName)
            else m
        }
    }

    suspend fun deleteContainer(name: String): Boolean = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(name) ?: return@withContext false
        deleteRecursively(dir)
    }

    suspend fun cloneContainer(name: String, newName: String): Boolean =
        withContext(Dispatchers.IO) {
            val games = gamesDir() ?: return@withContext false
            val src = games.findFile(name) ?: return@withContext false
            if (games.findFile(newName) != null) return@withContext false
            val dst = games.createDirectory(newName) ?: return@withContext false
            copyRecursively(src, dst)
            val m = readManifest(src)?.copy(name = newName) ?: ContainerManifest(name = newName)
            writeManifest(dst, m)
            true
        }

    suspend fun cleanLogsTemp(containerName: String): Long = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(containerName) ?: return@withContext 0L
        var freed = 0L
        for (sub in listOf("logs", "temp")) {
            val d = dir.findFile(sub) ?: continue
            for (c in d.listFiles()) {
                freed += c.length()
                if (c.isDirectory) deleteRecursively(c) else c.delete()
            }
        }
        freed
    }

    suspend fun exportBackup(containerName: String): String? = withContext(Dispatchers.IO) {
        val games = gamesDir() ?: return@withContext null
        val src = games.findFile(containerName) ?: return@withContext null
        val backups = backupsDir() ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val zipName = "${containerName}_$stamp.zip"
        val zipFile = backups.createFile("application/zip", zipName) ?: return@withContext null
        context.contentResolver.openOutputStream(zipFile.uri)?.use { raw ->
            ZipOutputStream(raw).use { zos ->
                fun walk(d: DocumentFile, prefix: String) {
                    for (c in d.listFiles()) {
                        val path = if (prefix.isEmpty()) (c.name ?: "") else "$prefix/${c.name}"
                        if (c.isDirectory) walk(c, path) else {
                            zos.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(c.uri)?.use { input ->
                                input.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    }
                }
                walk(src, containerName)
            }
        }
        zipFile.uri.toString()
    }

    suspend fun importFileToContainer(
        containerName: String, sub: String, sourceUri: Uri, displayName: String
    ): String? = withContext(Dispatchers.IO) {
        val targetDir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext null
        val mime = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"
        val dest = targetDir.createFile(mime, displayName) ?: return@withContext null
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            context.contentResolver.openOutputStream(dest.uri)?.use { output ->
                input.copyTo(output)
            }
        }
        registerDlcMod(containerName, sub, displayName)
        dest.uri.toString()
    }

    /**
     * Copies [sourceUri] into [containerName]/[sub] and returns the real stored file name
     * (SAF may adjust the name), so the manifest always points at an existing file.
     */
    suspend fun importFileNamed(
        containerName: String, sub: String, sourceUri: Uri, displayName: String
    ): String? = withContext(Dispatchers.IO) {
        val targetDir = gamesDir()?.findFile(containerName)?.findFile(sub)
            ?: return@withContext null
        val mime = context.contentResolver.getType(sourceUri) ?: guessMime(displayName)
        val dest = targetDir.createFile(mime, displayName) ?: return@withContext null
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            context.contentResolver.openOutputStream(dest.uri)?.use { output ->
                input.copyTo(output)
            }
        }
        registerDlcMod(containerName, sub, dest.name ?: displayName)
        dest.name ?: displayName
    }

    private fun guessMime(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> "text/html"
            "zip" -> "application/zip"
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "txt", "md", "ini", "cfg", "log" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "text/xml"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "exe", "dll", "msi", "bin", "iso" -> "application/octet-stream"
            else -> "application/octet-stream"
        }
    }

    suspend fun importFolderToContainer(
        containerName: String, sub: String, sourceTreeUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromTreeUri(context, sourceTreeUri) ?: return@withContext false
        val targetDir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext false
        copyRecursively(src, targetDir)
        true
    }

    /**
     * Unpacks a zip that already sits in `<container>/app` into the same folder, preserving the
     * inner directory tree. This is what turns "I dropped a game archive" into a real game folder.
     */
    suspend fun extractZipIntoApp(containerName: String, zipFileName: String): Boolean =
        withContext(Dispatchers.IO) {
            val appDir = gamesDir()?.findFile(containerName)?.findFile("app")
                ?: return@withContext false
            val zipDoc = appDir.findFile(zipFileName) ?: return@withContext false
            val stream = context.contentResolver.openInputStream(zipDoc.uri)
                ?: return@withContext false
            try {
                stream.use { input ->
                    java.util.zip.ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        var guard = 0
                        while (entry != null && guard < 20000) {
                            guard++
                            val raw = entry.name.replace('\\', '/')
                            if (raw.isNotBlank() && !raw.startsWith("__MACOSX") && !raw.contains("../")) {
                                val parts = raw.split('/').filter { it.isNotBlank() && it != "." }
                                if (parts.isNotEmpty()) {
                                    var dir = appDir
                                    var failed = false
                                    for (i in 0 until parts.size - 1) {
                                        val next = dir.findFile(parts[i]) ?: dir.createDirectory(parts[i])
                                        if (next == null) { failed = true; break }
                                        dir = next
                                    }
                                    if (!failed && !entry.isDirectory) {
                                        val fileName = parts.last()
                                        val created = dir.createFile(guessMime(fileName), fileName)
                                        if (created != null) {
                                            context.contentResolver.openOutputStream(created.uri)?.use { out ->
                                                zip.copyTo(out)
                                            }
                                        }
                                    }
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                }
                zipDoc.delete()
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun appFolderUri(containerName: String): Uri? = withContext(Dispatchers.IO) {
        gamesDir()?.findFile(containerName)?.findFile("app")?.uri
    }

    suspend fun setPoster(containerName: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val dir = gamesDir()?.findFile(containerName) ?: return@withContext false
            val dest = dir.createFile("image/*", "poster.jpg") ?: return@withContext false
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                context.contentResolver.openOutputStream(dest.uri)?.use { output -> input.copyTo(output) }
            }
            updateManifestByName(containerName) { it.copy(poster = "poster.jpg") }
            true
        }

    suspend fun exportProfile(json: String, fileName: String): String? =
        withContext(Dispatchers.IO) {
            val dir = profilesDir() ?: return@withContext null
            val f = dir.createFile("application/json", fileName) ?: return@withContext null
            context.contentResolver.openOutputStream(f.uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            f.uri.toString()
        }

    suspend fun importProfile(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = readAll(context.contentResolver.openInputStream(sourceUri))
            String(bytes, Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    suspend fun appendLog(containerName: String, line: String) = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(containerName)?.findFile("logs") ?: return@withContext
        var f = dir.findFile("pcdeck.log")
        if (f == null) f = dir.createFile("text/plain", "pcdeck.log")
        if (f != null) {
            val existing = try {
                String(readAll(context.contentResolver.openInputStream(f.uri)), Charsets.UTF_8)
            } catch (_: Exception) { "" }
            context.contentResolver.openOutputStream(f.uri, "wt")?.use {
                it.write((existing + line + "\n").toByteArray(Charsets.UTF_8))
            }
        }
    }

    suspend fun readLogs(containerName: String): String = withContext(Dispatchers.IO) {
        val f = gamesDir()?.findFile(containerName)?.findFile("logs")?.findFile("pcdeck.log")
            ?: return@withContext ""
        try { String(readAll(context.contentResolver.openInputStream(f.uri)), Charsets.UTF_8) }
        catch (_: Exception) { "" }
    }

    private fun deleteRecursively(d: DocumentFile): Boolean {
        for (c in d.listFiles()) {
            if (c.isDirectory) deleteRecursively(c) else c.delete()
        }
        return d.delete()
    }

    private fun copyRecursively(src: DocumentFile, dst: DocumentFile) {
        for (c in src.listFiles()) {
            if (c.isDirectory) {
                val nd = dst.createDirectory(c.name ?: "dir")
                if (nd != null) copyRecursively(c, nd)
            } else {
                val nf = dst.createFile(c.type ?: "application/octet-stream", c.name ?: "file")
                if (nf != null) {
                    context.contentResolver.openInputStream(c.uri)?.use { input ->
                        context.contentResolver.openOutputStream(nf.uri)?.use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }

    private fun readAll(input: InputStream?): ByteArray {
        if (input == null) return ByteArray(0)
        val bos = ByteArrayOutputStream()
        input.use { it.copyTo(bos) }
        return bos.toByteArray()
    }

    private fun toList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { arr.optString(it) }
    }
}
