package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FileHub(private val context: Context, private val store: SettingsStore) {

    suspend fun listDir(uriString: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(uriString))
            ?: DocumentFile.fromSingleUri(context, Uri.parse(uriString))
            ?: return@withContext emptyList()
        dir.listFiles().map {
            FileEntry(it.name ?: "?", it.uri.toString(), it.isDirectory, it.length(), it.lastModified(), it.type)
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    suspend fun search(rootUri: String, query: String, category: String): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
            val out = mutableListOf<FileEntry>()
            val analyzer = StorageAnalyzer(context)
            fun walk(d: DocumentFile) {
                for (c in d.listFiles()) {
                    val name = c.name ?: continue
                    val cat = analyzer.detectCategory(name, c.type)
                    val matchQ = query.isBlank() || name.contains(query, ignoreCase = true)
                    val matchC = category == "all" || cat == category
                    if (matchQ && matchC) {
                        out.add(FileEntry(name, c.uri.toString(), c.isDirectory, c.length(), c.lastModified(), c.type))
                    }
                    if (c.isDirectory && out.size < 500) walk(c)
                }
            }
            walk(root)
            out
        }

    suspend fun copyTo(uriString: String, destDirUri: String): Boolean = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext false
        val dst = DocumentFile.fromTreeUri(context, Uri.parse(destDirUri)) ?: return@withContext false
        if (src.isDirectory) {
            val nd = dst.createDirectory(src.name ?: "copy") ?: return@withContext false
            copyRec(src, nd)
        } else {
            val nf = dst.createFile(src.type ?: "application/octet-stream", src.name ?: "file") ?: return@withContext false
            context.contentResolver.openInputStream(src.uri)?.use { input ->
                context.contentResolver.openOutputStream(nf.uri)?.use { output -> input.copyTo(output) }
            }
        }
        true
    }

    suspend fun moveTo(uriString: String, destDirUri: String): Boolean = withContext(Dispatchers.IO) {
        if (!copyTo(uriString, destDirUri)) return@withContext false
        delete(uriString)
    }

    suspend fun delete(uriString: String): Boolean = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext false
        deleteRec(f)
    }

    suspend fun archiveTo(uriString: String, destDirUri: String): String? = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext null
        val dst = DocumentFile.fromTreeUri(context, Uri.parse(destDirUri)) ?: return@withContext null
        val zipName = (src.name ?: "archive") + ".zip"
        val zipFile = dst.createFile("application/zip", zipName) ?: return@withContext null
        context.contentResolver.openOutputStream(zipFile.uri)?.use { raw ->
            ZipOutputStream(raw).use { zos ->
                fun walk(d: DocumentFile, prefix: String) {
                    for (c in d.listFiles()) {
                        val path = if (prefix.isEmpty()) (c.name ?: "") else "$prefix/${c.name}"
                        if (c.isDirectory) walk(c, path) else {
                            zos.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(c.uri)?.use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                if (src.isDirectory) walk(src, src.name ?: "")
                else {
                    zos.putNextEntry(ZipEntry(src.name ?: "file"))
                    context.contentResolver.openInputStream(src.uri)?.use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        zipFile.uri.toString()
    }

    suspend fun readText(uriString: String, maxBytes: Int = 2_000_000): String =
        withContext(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                    val buf = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (total < maxBytes) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        total += n
                    }
                    out.toByteArray()
                } ?: ByteArray(0)
                String(bytes, Charsets.UTF_8)
            } catch (_: Exception) { "" }
        }

    suspend fun writeText(uriString: String, text: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(Uri.parse(uriString), "wt")?.use {
            it.write(text.toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun createBackupBak(uriString: String): String? = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext null
        val parent = f.parentFile ?: return@withContext null
        val backups = parent.findFile("auto-backups") ?: parent.createDirectory("auto-backups") ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val bak = backups.createFile("application/octet-stream", "${f.name}_$stamp.bak") ?: return@withContext null
        context.contentResolver.openInputStream(f.uri)?.use { input ->
            context.contentResolver.openOutputStream(bak.uri)?.use { output -> input.copyTo(output) }
        }
        bak.uri.toString()
    }

    suspend fun listBackups(uriString: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext emptyList()
        val parent = f.parentFile ?: return@withContext emptyList()
        val backups = parent.findFile("auto-backups") ?: return@withContext emptyList()
        backups.listFiles().filter { (it.name ?: "").startsWith(f.name ?: "") }
            .map { FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type) }
    }

    fun pushRecent(uri: String) = store.pushRecent(uri)

    private fun deleteRec(d: DocumentFile): Boolean {
        if (d.isDirectory) for (c in d.listFiles()) deleteRec(c)
        return d.delete()
    }

    private fun copyRec(src: DocumentFile, dst: DocumentFile) {
        for (c in src.listFiles()) {
            if (c.isDirectory) {
                val nd = dst.createDirectory(c.name ?: "dir")
                if (nd != null) copyRec(c, nd)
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
}
