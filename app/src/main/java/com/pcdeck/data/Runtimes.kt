package com.pcdeck.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager

/**
 * Catalog of PC runtimes PC Deck hands games to.
 *
 * Android itself cannot execute Windows binaries, so a real runtime has to be installed on the
 * device. PC Deck detects what is present, offers one-tap install for what is missing, and never
 * fakes a launch it cannot perform.
 */
data class RuntimeApp(
    val id: String,
    val title: String,
    val tagline: String,
    val handles: String,
    val packages: List<String>,
    val installQuery: String
)

data class RuntimeStatus(
    val runtime: RuntimeApp,
    val installedPackage: String?
) {
    val installed: Boolean get() = !installedPackage.isNullOrEmpty()
}

object Runtimes {

    val all: List<RuntimeApp> = listOf(
        RuntimeApp(
            id = "winlator",
            title = "Winlator",
            tagline = "Windows-игры через Wine + Box64",
            handles = ".exe · .msi · .dll · .bat",
            packages = listOf("com.winlator", "com.winlator.cmod"),
            installQuery = "Winlator"
        ),
        RuntimeApp(
            id = "gamehub",
            title = "GameHub",
            tagline = "Второй Windows-контейнер (Wine)",
            handles = ".exe · .msi · .bat",
            packages = listOf("com.gamehub"),
            installQuery = "GameHub Android"
        ),
        RuntimeApp(
            id = "termux_x11",
            title = "Termux:X11 + Wine",
            tagline = "Ручной Wine-стек для продвинутых",
            handles = "shell · wine",
            packages = listOf("com.termux.x11", "com.termux"),
            installQuery = "Termux X11"
        ),
        RuntimeApp(
            id = "retroarch",
            title = "RetroArch",
            tagline = "Ретро-консоли и образы дисков",
            handles = ".iso · .cue · .chd · ROM",
            packages = listOf("com.retroarch", "com.retroarch.aarch64"),
            installQuery = "RetroArch"
        ),
        RuntimeApp(
            id = "ppsspp",
            title = "PPSSPP",
            tagline = "PSP ISO/CSO",
            handles = ".iso · .cso",
            packages = listOf("org.ppsspp.ppsspp"),
            installQuery = "PPSSPP"
        ),
        RuntimeApp(
            id = "dolphin",
            title = "Dolphin",
            tagline = "GameCube / Wii",
            handles = ".iso · .gcm · .wbfs",
            packages = listOf("org.dolphinemu.dolphinemu"),
            installQuery = "Dolphin Emulator"
        ),
        RuntimeApp(
            id = "moonlight",
            title = "Moonlight",
            tagline = "Стрим ПК-игр с компьютера",
            handles = "remote PC",
            packages = listOf("com.limelight"),
            installQuery = "Moonlight Game Streaming"
        )
    )

    fun detect(context: Context): List<RuntimeStatus> {
        val pm = context.packageManager
        return all.map { rt ->
            val found = rt.packages.firstOrNull { pkg ->
                try {
                    pm.getPackageInfo(pkg, 0)
                    true
                } catch (_: PackageManager.NameNotFoundException) {
                    false
                }
            }
            RuntimeStatus(rt, found)
        }
    }

    /** Opens the Play Store search for the runtime (falls back to the browser). */
    fun install(context: Context, runtime: RuntimeApp) {
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://search?q=" + Uri.encode(runtime.installQuery))
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
            return
        } catch (_: Exception) {
        }
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        "https://play.google.com/store/search?q=" +
                            Uri.encode(runtime.installQuery) + "&c=apps"
                    )
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }

    fun open(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
