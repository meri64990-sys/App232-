package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(private val context: Context, private val store: SettingsStore) {

    suspend fun backupSaves(containerName: String): String? = withContext(Dispatchers.IO) {
        val rootUri = store.rootUri ?: return@withContext null
        val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext null
        val savesDir = root.findFile("Games")?.findFile(containerName)?.findFile("saves")
            ?: return@withContext null
        val backupsDir = root.findFile("Backups") ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val zipFile = backupsDir.createFile("application/zip", "${containerName}_saves_$stamp.zip")
            ?: return@withContext null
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
                walk(savesDir, "")
            }
        }
        pruneBackups(containerName)
        zipFile.uri.toString()
    }

    suspend fun listSaveBackups(containerName: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val rootUri = store.rootUri ?: return@withContext emptyList()
        val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
        val backupsDir = root.findFile("Backups") ?: return@withContext emptyList()
        backupsDir.listFiles()
            .filter { (it.name ?: "").startsWith("${containerName}_saves_") }
            .map { FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type) }
            .sortedByDescending { it.lastModified }
    }

    suspend fun restoreBackup(containerName: String, backupUri: String): Boolean =
        withContext(Dispatchers.IO) {
            val rootUri = store.rootUri ?: return@withContext false
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext false
            val savesDir = root.findFile("Games")?.findFile(containerName)?.findFile("saves")
                ?: return@withContext false
            clearDir(savesDir)
            context.contentResolver.openInputStream(Uri.parse(backupUri))?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) {
                            val parts = e.name.split("/")
                            var dir = savesDir
                            for (p in parts.dropLast(1)) {
                                dir = dir.findFile(p) ?: dir.createDirectory(p) ?: break
                            }
                            val f = dir.createFile("application/octet-stream", parts.last())
                            if (f != null) {
                                context.contentResolver.openOutputStream(f.uri)?.use { out -> zip.copyTo(out) }
                            }
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            true
        }

    private fun clearDir(d: DocumentFile) {
        for (c in d.listFiles()) {
            if (c.isDirectory) {
                clearDir(c)
                c.delete()
            } else c.delete()
        }
    }

    private suspend fun pruneBackups(containerName: String) {
        val list = listSaveBackups(containerName)
        val limit = store.backupLimit
        if (list.size > limit) {
            for (extra in list.drop(limit)) {
                DocumentFile.fromSingleUri(context, Uri.parse(extra.uriString))?.delete()
            }
        }
    }
}
