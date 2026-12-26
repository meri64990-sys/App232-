package com.pcdeck.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

class BackendDetector(private val context: Context) {

    fun backends(): List<BackendInfo> {
        val pm = context.packageManager
        val defs = listOf(
            BackendInfo("winlator", "Winlator", "com.winlator", false, Intent.ACTION_MAIN),
            BackendInfo("winlator_cmod", "Winlator (CMod)", "com.winlator.cmod", false, Intent.ACTION_MAIN),
            BackendInfo("gamehub", "GameHub", "com.gamehub", false, Intent.ACTION_MAIN),
            BackendInfo("retroarch", "RetroArch", "com.retroarch", false, Intent.ACTION_MAIN),
            BackendInfo("ppsspp", "PPSSPP", "org.ppsspp.ppsspp", false, Intent.ACTION_MAIN),
            BackendInfo("dolphin", "Dolphin", "org.dolphinemu.dolphinemu", false, Intent.ACTION_MAIN),
            BackendInfo("moonlight", "Moonlight", "com.limelight", false, Intent.ACTION_MAIN),
            BackendInfo("scummvm", "ScummVM", "org.scummvm.scummvm", false, Intent.ACTION_MAIN)
        )
        return defs.map { b ->
            val installed = try {
                pm.getPackageInfo(b.packageName, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) { false }
            b.copy(installed = installed)
        }
    }

    fun isShizukuAvailable(): Boolean {
        return try {
            context.packageManager.getPackageInfo("rikka.shizuku", 0)
            true
        } catch (_: Exception) { false }
    }

    fun launchBackend(packageName: String, fileUri: Uri?, mime: String?): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(packageName)
        if (fileUri != null) {
            intent.action = Intent.ACTION_VIEW
            intent.setDataAndType(fileUri, mime ?: "*/*")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) { false }
    }

    fun openWithSystem(fileUri: Uri, mime: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open with"))
            true
        } catch (_: Exception) { false }
    }
}
