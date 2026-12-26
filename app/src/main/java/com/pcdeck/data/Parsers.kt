package com.pcdeck.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

object PeAnalyzer {

    suspend fun analyze(context: Context, uri: Uri): PeInfo = withContext(Dispatchers.IO) {
        val header = ByteArray(4096)
        var totalRead = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            var off = 0
            while (off < header.size) {
                val n = input.read(header, off, header.size - off)
                if (n <= 0) break
                off += n
            }
            totalRead = off.toLong()
        }
        val size = DocumentFile.fromSingleUri(context, uri)?.length() ?: totalRead
        val magic = when {
            header.size >= 2 && header[0] == 'M'.code.toByte() && header[1] == 'Z'.code.toByte() -> "MZ (DOS executable)"
            header.size >= 4 && header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() -> "ELF"
            header.size >= 4 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() -> "ZIP"
            header.size >= 4 && header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() -> "PDF"
            else -> "Unknown / raw binary"
        }
        val isMz = magic.startsWith("MZ")
        var isPe = false
        var machine = "—"
        var isPe32Plus = false
        val sections = mutableListOf<String>()
        if (isMz && header.size > 0x40) {
            val peOffset = readIntLE(header, 0x3C)
            if (peOffset > 0 && peOffset + 24 < header.size) {
                if (header[peOffset] == 'P'.code.toByte() && header[peOffset + 1] == 'E'.code.toByte()) {
                    isPe = true
                    val machineId = readShortLE(header, peOffset + 4).toInt() and 0xFFFF
                    machine = when (machineId) {
                        0x14c -> "x86 (32-bit)"
                        0x8664 -> "x64 (64-bit)"
                        0x1c0 -> "ARM"
                        0xaa64 -> "ARM64"
                        else -> "0x%04X".format(machineId)
                    }
                    val optMagic = readShortLE(header, peOffset + 24).toInt() and 0xFFFF
                    isPe32Plus = optMagic == 0x20b
                    val numSections = readShortLE(header, peOffset + 6).toInt() and 0xFFFF
                    val optSize = readShortLE(header, peOffset + 20).toInt() and 0xFFFF
                    var secOff = peOffset + 24 + optSize
                    for (i in 0 until numSections) {
                        if (secOff + 40 > header.size) break
                        val nameBytes = header.copyOfRange(secOff, secOff + 8)
                        val name = String(nameBytes, Charsets.US_ASCII).trim { it.code == 0 }
                        if (name.isNotEmpty()) sections.add(name)
                        secOff += 40
                    }
                }
            }
        }
        val strings = extractStrings(header, 4)
        PeInfo(magic, isMz, isPe, machine, isPe32Plus, sections, strings, size)
    }

    private fun readIntLE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun readShortLE(b: ByteArray, off: Int): Short =
        ((b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)).toShort()

    private fun extractStrings(b: ByteArray, minLen: Int): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        for (byte in b) {
            val c = byte.toInt() and 0xFF
            if (c in 32..126) cur.append(c.toChar())
            else {
                if (cur.length >= minLen) out.add(cur.toString())
                cur.clear()
            }
        }
        if (cur.length >= minLen) out.add(cur.toString())
        return out.take(40)
    }
}

object DocxParser {

    suspend fun parse(context: Context, uri: Uri): DocxInfo = withContext(Dispatchers.IO) {
        val paragraphs = mutableListOf<String>()
        var tables = 0
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xmlBytes = zip.readBytes()
                        val parser = Xml.newPullParser()
                        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                        var inParagraph = false
                        val current = StringBuilder()
                        var event = parser.next()
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (parser.name) {
                                "w:p" -> {
                                    if (event == XmlPullParser.START_TAG) {
                                        inParagraph = true
                                        current.clear()
                                    } else if (event == XmlPullParser.END_TAG) {
                                        if (inParagraph && current.isNotEmpty()) paragraphs.add(current.toString())
                                        inParagraph = false
                                    }
                                }
                                "w:t" -> if (inParagraph && event == XmlPullParser.END_TAG) {
                                    current.append(parser.text ?: "")
                                }
                                "w:tbl" -> if (event == XmlPullParser.START_TAG) tables++
                            }
                            event = parser.next()
                        }
                        break
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        DocxInfo(paragraphs, tables)
    }
}

object ZipBrowser {

    suspend fun list(context: Context, uri: Uri): List<ZipEntryInfo> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ZipEntryInfo>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    out.add(ZipEntryInfo(e.name, e.size, e.isDirectory))
                    zip.closeEntry()
                    e = zip.nextEntry
                }
            }
        }
        out
    }

    suspend fun previewText(context: Context, uri: Uri, entryName: String, maxChars: Int = 20000): String =
        withContext(Dispatchers.IO) {
            var result = ""
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (e.name == entryName) {
                            val bytes = zip.readBytes()
                            result = String(bytes, Charsets.UTF_8).take(maxChars)
                            break
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            result
        }

    suspend fun extract(context: Context, uri: Uri, entryName: String, destDirUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val destDir = DocumentFile.fromTreeUri(context, destDirUri) ?: return@withContext null
            val fileName = entryName.substringAfterLast("/")
            var written: String? = null
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (e.name == entryName && !e.isDirectory) {
                            val f = destDir.createFile("application/octet-stream", fileName)
                            if (f != null) {
                                context.contentResolver.openOutputStream(f.uri)?.use { out ->
                                    zip.copyTo(out)
                                }
                                written = f.uri.toString()
                            }
                            break
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            written
        }
}

object HexReader {

    suspend fun readChunk(context: Context, uri: Uri, offset: Long, length: Int): ByteArray =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                var skipped = 0L
                while (skipped < offset) {
                    val s = input.skip(offset - skipped)
                    if (s <= 0) break
                    skipped += s
                }
                val buf = ByteArray(length)
                var read = 0
                while (read < length) {
                    val n = input.read(buf, read, length - read)
                    if (n <= 0) break
                    read += n
                }
                buf.copyOf(read)
            } ?: ByteArray(0)
        }

    fun formatHex(bytes: ByteArray, baseOffset: Long): String {
        val sb = StringBuilder()
        for (i in bytes.indices step 16) {
            val chunk = bytes.copyOfRange(i, minOf(i + 16, bytes.size))
            sb.append("%08X  ".format(baseOffset + i))
            for (b in chunk) sb.append("%02X ".format(b))
            for (k in chunk.size until 16) sb.append("   ")
            sb.append(" |")
            for (b in chunk) {
                val c = b.toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            sb.append("|\n")
        }
        return sb.toString()
    }
}
