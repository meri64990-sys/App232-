package com.pcdeck.data

data class ContainerManifest(
    val name: String,
    val version: String = "1.0.0",
    val type: String = "game",
    val launchType: String = "html",
    val mainFile: String = "",
    val exePath: String = "",
    val backendPackage: String = "",
    val poster: String = "",
    val dlc: List<String> = emptyList(),
    val mods: List<String> = emptyList(),
    val controlProfile: String = "",
    val boostProfile: String = "balance",
    val renderScale: Int = 100,
    val fpsLimit: Int = 0,
    val upscaleFilter: String = "bilinear",
    val totalPlayMs: Long = 0L,
    val lastPlayedMs: Long = 0L,
    val createdMs: Long = System.currentTimeMillis()
)

data class ContainerInfo(
    val name: String,
    val manifest: ContainerManifest,
    val uriString: String,
    val sizeBytes: Long,
    val dlcCount: Int,
    val modsCount: Int,
    val modsEnabled: Int
)

data class StorageBreakdown(
    val app: Long = 0,
    val dlc: Long = 0,
    val mods: Long = 0,
    val configs: Long = 0,
    val saves: Long = 0,
    val logs: Long = 0,
    val temp: Long = 0,
    val other: Long = 0
) {
    val total: Long get() = app + dlc + mods + configs + saves + logs + temp + other
    fun asMap(): Map<String, Long> = mapOf(
        "app" to app, "dlc" to dlc, "mods" to mods, "configs" to configs,
        "saves" to saves, "logs" to logs, "temp" to temp, "other" to other
    )
}

data class FileEntry(
    val name: String,
    val uriString: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String?
)

data class SessionRecord(
    val gameName: String,
    val startedMs: Long,
    val durationMs: Long,
    val avgFps: Double,
    val minFps: Double,
    val peakTempC: Double
)

data class BackendInfo(
    val id: String,
    val label: String,
    val packageName: String,
    val installed: Boolean,
    val launchAction: String
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val paths: List<String>
)

data class PeInfo(
    val magic: String,
    val isMz: Boolean,
    val isPe: Boolean,
    val machine: String,
    val isPe32Plus: Boolean,
    val sections: List<String>,
    val strings: List<String>,
    val sizeBytes: Long
)

data class DocxInfo(
    val paragraphs: List<String>,
    val tables: Int
)

data class ZipEntryInfo(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
