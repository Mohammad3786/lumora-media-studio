package com.lumora.media.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.lumora.media.data.model.FileCategory
import java.io.File

object FileUtils {
    val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "m4v", "3gp", "ts", "mts")
    val AUDIO_EXTENSIONS = setOf("mp3", "flac", "wav", "aac", "ogg", "opus", "m4a", "wma", "alac", "amr", "mid")
    val PDF_EXTENSIONS = setOf("pdf")
    val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "svg")
    val TEXT_EXTENSIONS = setOf(
        "txt", "md", "markdown", "json", "xml", "html", "htm", "css", "js", "mjs", "ts", "tsx", "jsx",
        "kt", "kts", "java", "py", "c", "cpp", "h", "hpp", "cs", "go", "rs", "rb", "php", "sh", "bash",
        "sql", "yaml", "yml", "toml", "ini", "cfg", "conf", "properties", "env", "log", "csv", "tsv",
        "srt", "vtt", "ass", "ssa", "gradle", "gitignore", "dockerfile", "makefile"
    )
    val DOC_EXTENSIONS = setOf("doc", "docx", "rtf", "odt", "xls", "xlsx", "ppt", "pptx", "epub")
    val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "jar", "apk")

    fun categorize(extension: String): FileCategory {
        val ext = extension.lowercase().trimStart('.')
        return when {
            ext in PDF_EXTENSIONS -> FileCategory.PDF
            ext in VIDEO_EXTENSIONS && ext != "ts" -> FileCategory.MEDIA
            ext in AUDIO_EXTENSIONS -> FileCategory.MEDIA
            ext in TEXT_EXTENSIONS -> FileCategory.TEXT
            ext in DOC_EXTENSIONS -> FileCategory.DOCS
            ext in IMAGE_EXTENSIONS -> FileCategory.IMAGE
            ext in ARCHIVE_EXTENSIONS -> FileCategory.ARCHIVE
            else -> FileCategory.OTHER
        }
    }

    fun isEditableText(extension: String): Boolean {
        return extension.lowercase().trimStart('.') in TEXT_EXTENSIONS
    }

    fun isVideo(extension: String): Boolean = extension.lowercase().trimStart('.') in VIDEO_EXTENSIONS
    fun isAudio(extension: String): Boolean = extension.lowercase().trimStart('.') in AUDIO_EXTENSIONS

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mapped = when (ext) {
            "pdf" -> "application/pdf"
            "md", "markdown" -> "text/markdown"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "csv" -> "text/csv"
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            "txt", "log", "kt", "java", "py", "js", "ts", "c", "cpp", "sh", "yaml", "yml", "ini", "sql" -> "text/plain"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "zip" -> "application/zip"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "mkv" -> "video/x-matroska"
            "flac" -> "audio/flac"
            "opus" -> "audio/opus"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        }
        return mapped ?: "*/*"
    }

    fun shareUri(context: Context, uri: Uri, mimeType: String, title: String = "Share file") {
        runCatching {
            val safeUri = toContentUri(context, uri)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, safeUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            android.widget.Toast.makeText(context, "Unable to share file: ${it.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun openWithExternalApp(context: Context, uri: Uri, mimeType: String) {
        runCatching {
            val safeUri = toContentUri(context, uri)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(safeUri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            android.widget.Toast.makeText(context, "No compatible app found to open this file", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun toContentUri(context: Context, uri: Uri): Uri {
        return if (uri.scheme == "file" && uri.path != null) {
            val f = File(uri.path!!)
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            }.getOrDefault(uri)
        } else {
            uri
        }
    }
}
