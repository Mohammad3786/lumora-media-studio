package com.lumora.media.files

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import com.lumora.media.data.db.DownloadItemEntity
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ActiveTransferMetrics(
    val bytesPerSecond: Long = 0L,
    val etaSeconds: Long = -1L
)

enum class DownloadFolderTarget(val label: String, val envDir: String, val subFolder: String) {
    AUTO("Auto (Smart)", "", "Lumora"),
    VIDEOS("Videos", Environment.DIRECTORY_MOVIES, "Lumora"),
    MUSIC("Music", Environment.DIRECTORY_MUSIC, "Lumora"),
    DOCUMENTS("Documents / PDF", Environment.DIRECTORY_DOCUMENTS, "Lumora"),
    DOWNLOADS("Downloads", Environment.DIRECTORY_DOWNLOADS, "Lumora")
}

class LinkDownloader(
    private val context: Context,
    db: LumoraDatabase
) {
    private val dao = db.downloadDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _metrics = MutableStateFlow<Map<String, ActiveTransferMetrics>>(emptyMap())
    val metrics: StateFlow<Map<String, ActiveTransferMetrics>> = _metrics.asStateFlow()

    val downloads: Flow<List<DownloadItemEntity>> = dao.observeAll()

    var onMediaDownloaded: (() -> Unit)? = null

    fun enqueue(
        rawUrl: String,
        customFileName: String? = null,
        folderTarget: DownloadFolderTarget = DownloadFolderTarget.AUTO
    ): Result<String> {
        val cleaned = rawUrl.trim()
        if (!cleaned.startsWith("http://", ignoreCase = true) && !cleaned.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Please enter a valid http:// or https:// link"))
        }
        val id = UUID.randomUUID().toString()
        val guessedName = customFileName?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { FormatUtils.sanitizeFileName(it) }
            ?: guessFileNameFromUrl(cleaned)
        val mime = FileUtils.guessMimeType(guessedName)
        val category = classifyCategory(guessedName, mime)
        val destDir = resolveTargetDir(category, folderTarget)
        val destFile = uniqueFile(destDir, guessedName)

        val entity = DownloadItemEntity(
            id = id,
            url = cleaned,
            fileName = destFile.name,
            localPath = destFile.absolutePath,
            mimeType = mime,
            category = category,
            totalBytes = -1L,
            downloadedBytes = 0L,
            status = "QUEUED"
        )

        val job = scope.launch {
            dao.upsert(entity)
            runDownload(id, cleaned, customFileName, folderTarget)
        }
        activeJobs[id] = job
        return Result.success(id)
    }

    fun retry(item: DownloadItemEntity) {
        if (activeJobs[item.id]?.isActive == true) return
        val job = scope.launch {
            runDownload(item.id, item.url, item.fileName, DownloadFolderTarget.AUTO)
        }
        activeJobs[item.id] = job
    }

    fun cancel(id: String) {
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val item = dao.getById(id) ?: return@launch
            dao.updateProgress(
                id = id,
                status = "CANCELED",
                downloaded = item.downloadedBytes,
                total = item.totalBytes,
                fileName = item.fileName,
                localPath = item.localPath,
                mimeType = item.mimeType,
                category = item.category,
                error = "Canceled by user"
            )
            updateMetric(id, null)
        }
    }

    fun delete(item: DownloadItemEntity, deleteLocalFile: Boolean = false) {
        activeJobs.remove(item.id)?.cancel()
        updateMetric(item.id, null)
        scope.launch {
            if (deleteLocalFile) {
                runCatching { File(item.localPath).delete() }
            }
            dao.delete(item.id)
        }
    }

    fun clearFinished() {
        scope.launch { dao.clearFinished() }
    }

    private suspend fun runDownload(
        id: String,
        urlString: String,
        customName: String?,
        folderTarget: DownloadFolderTarget
    ) {
        var conn: HttpURLConnection? = null
        var partialFile: File? = null
        try {
            // Follow redirects manually up to 8 hops so HTTP<->HTTPS transitions always succeed
            var currentUrl = urlString
            var redirects = 0
            while (redirects < 8) {
                val u = URL(currentUrl)
                val c = (u.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) Lumora/3.0")
                    setRequestProperty("Accept", "*/*")
                }
                c.connect()
                val code = c.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = c.getHeaderField("Location") ?: error("Redirect missing Location header")
                    c.disconnect()
                    currentUrl = URL(u, location).toString()
                    redirects++
                } else {
                    conn = c
                    break
                }
            }
            val connection = conn ?: error("Too many redirects")
            val code = connection.responseCode
            if (code !in 200..299) {
                error("Server returned HTTP $code (${connection.responseMessage ?: "Error"})")
            }

            val contentType = connection.contentType?.substringBefore(';')?.trim()?.lowercase() ?: ""
            val contentDisp = connection.getHeaderField("Content-Disposition")
            val totalBytes = connection.contentLengthLong

            val rawName = customName?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { FormatUtils.sanitizeFileName(it) }
                ?: parseFileNameFromDisposition(contentDisp)
                ?: guessFileNameFromUrl(currentUrl, contentType)
            val safeName = ensureExtension(FormatUtils.sanitizeFileName(rawName), contentType)
            val mime = contentType.ifBlank { FileUtils.guessMimeType(safeName) }
            val category = classifyCategory(safeName, mime)
            val destDir = resolveTargetDir(category, folderTarget)
            val finalFile = uniqueFile(destDir, safeName)
            val tmpFile = File(finalFile.parentFile, "${finalFile.name}.part")
            partialFile = tmpFile

            dao.updateProgress(id, "DOWNLOADING", 0L, totalBytes, finalFile.name, finalFile.absolutePath, mime, category, null)

            var downloaded = 0L
            var lastUiMs = System.currentTimeMillis()
            var bytesSinceTick = 0L
            val buf = ByteArray(32 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        bytesSinceTick += read

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastUiMs
                        if (elapsed >= 350L) {
                            val speedBps = (bytesSinceTick * 1000L) / elapsed.coerceAtLeast(1L)
                            val eta = if (totalBytes > 0L && speedBps > 0L) {
                                ((totalBytes - downloaded).coerceAtLeast(0L)) / speedBps
                            } else -1L
                            updateMetric(id, ActiveTransferMetrics(speedBps, eta))
                            dao.updateProgress(id, "DOWNLOADING", downloaded, totalBytes, finalFile.name, finalFile.absolutePath, mime, category, null)
                            lastUiMs = now
                            bytesSinceTick = 0L
                        }
                    }
                    output.flush()
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }
            partialFile = null

            // Trigger MediaScanner so newly downloaded videos/audio/PDFs appear immediately in Lumora library!
            MediaScannerConnection.scanFile(
                context,
                arrayOf(finalFile.absolutePath),
                arrayOf(mime)
            ) { _, _ -> }

            updateMetric(id, null)
            dao.updateProgress(
                id = id,
                status = "COMPLETED",
                downloaded = finalFile.length(),
                total = finalFile.length(),
                fileName = finalFile.name,
                localPath = finalFile.absolutePath,
                mimeType = mime,
                category = category,
                error = null
            )
            onMediaDownloaded?.invoke()
        } catch (ce: CancellationException) {
            partialFile?.delete()
            updateMetric(id, null)
            throw ce
        } catch (t: Throwable) {
            partialFile?.delete()
            updateMetric(id, null)
            val prev = dao.getById(id)
            dao.updateProgress(
                id = id,
                status = "FAILED",
                downloaded = 0L,
                total = prev?.totalBytes ?: -1L,
                fileName = prev?.fileName ?: guessFileNameFromUrl(urlString),
                localPath = prev?.localPath ?: "",
                mimeType = prev?.mimeType ?: "*/*",
                category = prev?.category ?: "OTHER",
                error = t.message ?: "Download failed"
            )
        } finally {
            conn?.disconnect()
            activeJobs.remove(id)
        }
    }

    private fun updateMetric(id: String, metric: ActiveTransferMetrics?) {
        val copy = _metrics.value.toMutableMap()
        if (metric == null) copy.remove(id) else copy[id] = metric
        _metrics.value = copy
    }

    private fun resolveTargetDir(category: String, target: DownloadFolderTarget): File {
        val baseDir = when (target) {
            DownloadFolderTarget.AUTO -> when (category) {
                "VIDEO" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
                "AUDIO" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                "PDF" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                else -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            }
            else -> Environment.getExternalStoragePublicDirectory(target.envDir)
        }
        val preferred = File(baseDir, target.subFolder)
        runCatching { preferred.mkdirs() }
        return if (preferred.exists() && preferred.canWrite()) {
            preferred
        } else {
            File(context.getExternalFilesDir(null) ?: context.filesDir, "Downloads").apply { mkdirs() }
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.')
        val ext = if (name.contains('.')) ".${name.substringAfterLast('.')}" else ""
        var counter = 1
        while (candidate.exists() && counter < 500) {
            candidate = File(dir, "${base}_$counter$ext")
            counter++
        }
        return candidate
    }

    private fun classifyCategory(name: String, mime: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            mime.startsWith("video/") || FileUtils.isVideo(ext) -> "VIDEO"
            mime.startsWith("audio/") || FileUtils.isAudio(ext) -> "AUDIO"
            mime == "application/pdf" || ext == "pdf" -> "PDF"
            else -> "OTHER"
        }
    }

    private fun parseFileNameFromDisposition(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(disposition)
        if (utf8Match != null) {
            return runCatching { URLDecoder.decode(utf8Match.groupValues[1], "UTF-8") }.getOrNull()
        }
        val stdMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(disposition)
        return stdMatch?.groupValues?.get(1)?.trim()
    }

    private fun guessFileNameFromUrl(url: String, contentType: String = ""): String {
        val pathSeg = runCatching {
            URLDecoder.decode(Uri.parse(url).lastPathSegment ?: "", "UTF-8")
        }.getOrNull()?.substringAfterLast('/')?.substringBefore('?')
        val candidate = if (!pathSeg.isNullOrBlank() && pathSeg.length <= 120) pathSeg else "lumora_download_${System.currentTimeMillis()}"
        return ensureExtension(FormatUtils.sanitizeFileName(candidate), contentType)
    }

    private fun ensureExtension(name: String, contentType: String): String {
        if (name.contains('.') && name.substringAfterLast('.').length in 1..6) return name
        val ext = when {
            contentType.contains("mp4") -> "mp4"
            contentType.contains("webm") -> "webm"
            contentType.contains("matroska") || contentType.contains("mkv") -> "mkv"
            contentType.contains("mpeg") -> "mp3"
            contentType.contains("flac") -> "flac"
            contentType.contains("wav") -> "wav"
            contentType.contains("pdf") -> "pdf"
            contentType.contains("json") -> "json"
            contentType.contains("zip") -> "zip"
            contentType.contains("jpeg") -> "jpg"
            contentType.contains("png") -> "png"
            contentType.contains("text/plain") -> "txt"
            else -> ""
        }
        return if (ext.isNotEmpty()) "$name.$ext" else name
    }
}
