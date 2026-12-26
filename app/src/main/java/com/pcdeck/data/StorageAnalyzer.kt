package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class StorageAnalyzer(private val context: Context) {

    suspend fun findDuplicates(rootUri: String): List<DuplicateGroup> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
            val byHash = mutableMapOf<String, MutableList<String>>()
            val sizeByHash = mutableMapOf<String, Long>()
            suspend fun walk(d: DocumentFile, path: String) {
                for (c in d.listFiles()) {
                    val p = if (path.isEmpty()) (c.name ?: "") else "$path/${c.name}"
                    if (c.isDirectory) walk(c, p) else {
                        try {
                            val hash = sha256(c.uri)
                            byHash.getOrPut(hash) { mutableListOf() }.add(p)
                            sizeByHash[hash] = c.length()
                        } catch (_: Exception) { /* skip unreadable */ }
                    }
                }
            }
            walk(root, "")
            byHash.entries.filter { it.value.size > 1 }
                .map { DuplicateGroup(it.key, sizeByHash[it.key] ?: 0L, it.value) }
        }

    suspend fun sha256(uri: Uri): String = withContext(Dispatchers.IO) {
        val md = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun sha256OfFile(uri: Uri): String = sha256(uri)

    fun detectCategory(name: String, mime: String?): String {
        val n = name.lowercase()
        return when {
            n.endsWith(".html") || n.endsWith(".htm") || n.endsWith(".zip") && n.contains("game") -> "games"
            n.endsWith(".ini") || n.endsWith(".cfg") || n.endsWith(".xml") || n.endsWith(".json") -> "configs"
            n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z") || n.endsWith(".tar") || n.endsWith(".gz") -> "archives"
            n.endsWith(".pdf") || n.endsWith(".docx") || n.endsWith(".txt") || n.endsWith(".md") -> "docs"
            n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp") ||
                n.endsWith(".mp3") || n.endsWith(".mp4") || n.endsWith(".webm") || n.endsWith(".wav") -> "media"
            n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".msi") || n.endsWith(".bin") ||
                n.endsWith(".log") || n.endsWith(".dat") -> "system"
            mime?.startsWith("image/") == true || mime?.startsWith("video/") == true || mime?.startsWith("audio/") == true -> "media"
            else -> "other"
        }
    }
}
