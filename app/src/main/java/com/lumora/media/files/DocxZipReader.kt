package com.lumora.media.files

import android.content.Context
import android.net.Uri
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ZipEntrySummary(
    val name: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean
)

object DocxZipReader {
    suspend fun readDocxText(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = openInput(context, uri) ?: error("Cannot open DOCX file")
            stream.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (entry.name == "word/document.xml") {
                            return@runCatching extractXmlParagraphs(zip)
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                    error("No readable document body found in DOCX")
                }
            }
        }
    }

    private fun extractXmlParagraphs(input: InputStream): String {
        val sb = StringBuilder()
        val parser = Xml.newPullParser()
        parser.setInput(input, "UTF-8")
        var event = parser.eventType
        var inText = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val local = parser.name.substringAfter(':')
                    if (local == "t") inText = true
                    if (local == "tab") sb.append("\t")
                    if (local == "br") sb.append("\n")
                }
                XmlPullParser.TEXT -> {
                    if (inText) sb.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val local = parser.name.substringAfter(':')
                    if (local == "t") inText = false
                    if (local == "p") sb.append("\n\n")
                }
            }
            event = parser.next()
        }
        return sb.toString().trim().ifEmpty { "(Empty document)" }
    }

    suspend fun listZipEntries(context: Context, uri: Uri, maxEntries: Int = 300): Result<List<ZipEntrySummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val list = mutableListOf<ZipEntrySummary>()
                val stream = openInput(context, uri) ?: error("Cannot open archive")
                stream.use { input ->
                    ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null && list.size < maxEntries) {
                            list += ZipEntrySummary(
                                name = entry.name,
                                sizeBytes = entry.size.coerceAtLeast(0L),
                                compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                                isDirectory = entry.isDirectory
                            )
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                }
                list
            }
        }

    suspend fun extractZip(context: Context, uri: Uri, destDir: File): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            destDir.mkdirs()
            val canonicalDest = destDir.canonicalPath + File.separator
            var count = 0
            val stream = openInput(context, uri) ?: error("Cannot open archive")
            stream.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val outFile = File(destDir, entry.name)
                        // Guard against zip slip path traversal
                        if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                            zip.closeEntry()
                            entry = zip.nextEntry
                            continue
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            outFile.outputStream().use { out -> zip.copyTo(out) }
                            count++
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            count
        }
    }

    private fun openInput(context: Context, uri: Uri): InputStream? {
        return if (uri.scheme == "file" && uri.path != null) {
            File(uri.path!!).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }
}
