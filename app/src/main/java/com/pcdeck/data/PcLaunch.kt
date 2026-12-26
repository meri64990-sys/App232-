package com.pcdeck.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Launching PC content on a phone — honestly.
 *
 * PC Deck does not emulate x86_64 itself. It prepares the game (folder, archive, configs, saves),
 * finds the real executable inside the container and hands it to an installed PC runtime
 * (Winlator, GameHub, …) through a normal Android Intent. If no runtime is installed, the UI says
 * so instead of pretending the game runs.
 */
data class PcEntry(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val kind: String,
    val uriString: String
)

object PcLaunch {

    /** Extensions that Android-side runtimes know how to start. */
    val EXECUTABLE_EXT = setOf("exe", "bat", "cmd", "msi", "iso", "sh", "bin", "unity3d")
    val DISC_EXT = setOf("iso", "img", "cue", "chd", "gcm", "nsp", "xci", "wbfs", "3ds", "nds")
    val ARCHIVE_EXT = setOf("zip", "7z", "rar", "tar", "gz", "xz")

    fun isExecutable(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in EXECUTABLE_EXT

    fun isDisc(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in DISC_EXT

    /** Which installed runtimes can take this file. */
    fun preferredBackends(fileName: String): List<String> {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            ext in DISC_EXT -> listOf("retroarch", "dolphin", "ppsspp", "winlator", "gamehub")
            ext in setOf("exe", "msi", "bat", "cmd", "dll") -> listOf("winlator", "gamehub")
            ext in ARCHIVE_EXT -> listOf("winlator", "gamehub", "retroarch")
            else -> listOf("winlator", "gamehub", "retroarch", "ppsspp", "dolphin")
        }
    }

    /** Walks `app/` and returns every executable, newest largest first. */
    suspend fun scanExecutables(context: Context, containerUriString: String): List<PcEntry> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(containerUriString))
                ?: return@withContext emptyList()
            val appDir = root.findFile("app") ?: return@withContext emptyList()
            val out = mutableListOf<PcEntry>()

            suspend fun walk(dir: DocumentFile, prefix: String, depth: Int) {
                if (depth > 4) return
                dir.listFiles().forEach { f ->
                    val name = f.name ?: return@forEach
                    if (f.isDirectory) {
                        walk(f, "$prefix$name/", depth + 1)
                    } else if (isExecutable(name) || isDisc(name)) {
                        out.add(
                            PcEntry(
                                path = "$prefix$name",
                                name = name,
                                sizeBytes = f.length(),
                                kind = if (isDisc(name)) "disc" else "exe",
                                uriString = f.uri.toString()
                            )
                        )
                    }
                }
            }
            walk(appDir, "", 0)
            out.sortedByDescending { it.sizeBytes }
        }

    /**
     * Hand-off to a real runtime. Tries an explicit ACTION_VIEW with the file inside the package
     * first, then the package's own launcher activity. Returns false when nothing can take it.
     */
    fun launchPc(
        context: Context,
        backendPackage: String,
        fileUri: Uri?,
        exePath: String
    ): Boolean {
        if (backendPackage.isEmpty()) return false
        if (fileUri != null) {
            val direct = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, "application/octet-stream")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra("exe", exePath)
                putExtra("exe_path", exePath)
                putExtra("file_path", exePath)
                putExtra("game_path", exePath)
                setPackage(backendPackage)
            }
            try {
                context.startActivity(direct)
                return true
            } catch (_: Exception) {
            }
        }
        return try {
            val pm = context.packageManager
            val launch = pm.getLaunchIntentForPackage(backendPackage)
            if (launch != null) {
                context.startActivity(launch)
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }

    fun openStore(context: Context, backendId: String) {
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://search?q=" + backendId)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=" + backendId + "+android")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }
}
