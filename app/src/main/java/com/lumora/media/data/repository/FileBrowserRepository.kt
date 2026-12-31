package com.lumora.media.data.repository

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.data.db.RecentFileEntity
import com.lumora.media.data.model.FileCategory
import com.lumora.media.data.model.LocalFileItem
import com.lumora.media.files.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class FileBrowserRepository(
    private val context: Context,
    private val db: LumoraDatabase
) {
    private val recentDao = db.recentFileDao()

    fun observeRecentFiles(): Flow<List<RecentFileEntity>> = recentDao.observeRecentFiles()

    fun rootDirectory(): File = Environment.getExternalStorageDirectory()

    fun lumoraWorkspaceDir(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val dir = File(docs, "Lumora")
        if (!dir.exists()) runCatching { dir.mkdirs() }
        return if (dir.exists() && dir.canWrite()) dir else File(context.filesDir, "Lumora").apply { mkdirs() }
    }

    suspend fun listDirectory(dir: File): List<LocalFileItem> = withContext(Dispatchers.IO) {
        val children = dir.listFiles() ?: return@withContext emptyList()
        children
            .filter { !it.name.startsWith(".") }
            .map { file ->
                val ext = file.extension.lowercase()
                val mime = if (file.isDirectory) "resource/folder" else FileUtils.guessMimeType(file.name)
                LocalFileItem(
                    name = file.name,
                    path = file.absolutePath,
                    uriString = Uri.fromFile(file).toString(),
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModifiedMs = file.lastModified(),
                    extension = ext,
                    mimeType = mime,
                    category = if (file.isDirectory) FileCategory.OTHER else FileUtils.categorize(ext),
                    childCount = if (file.isDirectory) file.listFiles()?.count { !it.name.startsWith(".") } ?: 0 else 0
                )
            }
            .sortedWith(compareByDescending<LocalFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    suspend fun scanDocuments(categoryFilter: FileCategory = FileCategory.ALL, limit: Int = 250): List<LocalFileItem> =
        withContext(Dispatchers.IO) {
            val found = LinkedHashMap<String, LocalFileItem>()

            // 1. Query MediaStore.Files for fast indexing across storage
            runCatching {
                val uri = MediaStore.Files.getContentUri("external")
                val projection = arrayOf(
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DATE_MODIFIED,
                    MediaStore.Files.FileColumns.MIME_TYPE
                )
                context.contentResolver.query(
                    uri,
                    projection,
                    "${MediaStore.Files.FileColumns.SIZE} > 0",
                    null,
                    "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                    val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)

                    while (cursor.moveToNext() && found.size < limit) {
                        val path = cursor.getString(dataCol) ?: continue
                        if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                        val name = cursor.getString(nameCol) ?: File(path).name
                        val ext = name.substringAfterLast('.', "").lowercase()
                        val cat = FileUtils.categorize(ext)
                        if (cat == FileCategory.MEDIA) continue // Videos/Music live in their own tabs
                        if (categoryFilter != FileCategory.ALL && cat != categoryFilter) continue
                        val mime = cursor.getString(mimeCol)?.takeIf { it.isNotBlank() } ?: FileUtils.guessMimeType(name)
                        val file = File(path)
                        found[path] = LocalFileItem(
                            name = name,
                            path = path,
                            uriString = Uri.fromFile(file).toString(),
                            isDirectory = false,
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            lastModifiedMs = cursor.getLong(modCol) * 1000L,
                            extension = ext,
                            mimeType = mime,
                            category = cat
                        )
                    }
                }
            }

            // 2. Also include app's Lumora documents folder so created/saved PDFs & notes appear immediately
            val workspace = lumoraWorkspaceDir()
            workspace.listFiles()?.forEach { file ->
                if (!file.isDirectory && !found.containsKey(file.absolutePath)) {
                    val ext = file.extension.lowercase()
                    val cat = FileUtils.categorize(ext)
                    if (categoryFilter == FileCategory.ALL || cat == categoryFilter) {
                        found[file.absolutePath] = LocalFileItem(
                            name = file.name,
                            path = file.absolutePath,
                            uriString = Uri.fromFile(file).toString(),
                            isDirectory = false,
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            extension = ext,
                            mimeType = FileUtils.guessMimeType(file.name),
                            category = cat
                        )
                    }
                }
            }

            // 3. Scan common top-level folders directly when All Files Access is granted
            if (found.size < limit) {
                val root = rootDirectory()
                listOf("Download", "Downloads", "Documents", "DCIM", "Pictures").forEach { sub ->
                    val folder = File(root, sub)
                    if (folder.exists() && folder.isDirectory && folder.canRead()) {
                        scanShallow(folder, depth = 0, maxDepth = 2, out = found, filter = categoryFilter, limit = limit)
                    }
                }
            }

            found.values.sortedByDescending { it.lastModifiedMs }
        }

    private fun scanShallow(
        dir: File,
        depth: Int,
        maxDepth: Int,
        out: MutableMap<String, LocalFileItem>,
        filter: FileCategory,
        limit: Int
    ) {
        if (depth > maxDepth || out.size >= limit) return
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (out.size >= limit) return
            if (f.name.startsWith(".")) continue
            if (f.isDirectory) {
                if (f.name != "Android") scanShallow(f, depth + 1, maxDepth, out, filter, limit)
            } else if (!out.containsKey(f.absolutePath)) {
                val ext = f.extension.lowercase()
                val cat = FileUtils.categorize(ext)
                if (cat == FileCategory.MEDIA) continue
                if (filter == FileCategory.ALL || cat == filter) {
                    out[f.absolutePath] = LocalFileItem(
                        name = f.name,
                        path = f.absolutePath,
                        uriString = Uri.fromFile(f).toString(),
                        isDirectory = false,
                        sizeBytes = f.length(),
                        lastModifiedMs = f.lastModified(),
                        extension = ext,
                        mimeType = FileUtils.guessMimeType(f.name),
                        category = cat
                    )
                }
            }
        }
    }

    suspend fun recordRecentFile(uri: Uri, name: String? = null, path: String? = null, size: Long = 0L, mime: String? = null) =
        withContext(Dispatchers.IO) {
            val resolvedName = name ?: resolveDisplayName(uri)
            val ext = resolvedName.substringAfterLast('.', "").lowercase()
            val cat = FileUtils.categorize(ext)
            val existing = recentDao.getRecent(uri.toString())
            recentDao.upsert(
                RecentFileEntity(
                    uri = uri.toString(),
                    name = resolvedName,
                    path = path ?: (uri.path ?: ""),
                    category = cat.name,
                    mimeType = mime ?: FileUtils.guessMimeType(resolvedName),
                    size = if (size > 0L) size else resolveSize(uri),
                    lastOpened = System.currentTimeMillis(),
                    lastPage = existing?.lastPage ?: 0
                )
            )
        }

    suspend fun updatePdfPage(uriString: String, page: Int) = withContext(Dispatchers.IO) {
        recentDao.updatePage(uriString, page)
    }

    suspend fun getLastPdfPage(uriString: String): Int = withContext(Dispatchers.IO) {
        recentDao.getRecent(uriString)?.lastPage ?: 0
    }

    suspend fun removeRecent(uriString: String) = withContext(Dispatchers.IO) {
        recentDao.delete(uriString)
    }

    fun resolveDisplayName(uri: Uri): String {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).name } ?: "Document"
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
    }

    fun resolveSize(uri: Uri): Long {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).length() } ?: 0L
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        }.getOrNull() ?: 0L
    }

    suspend fun createNewFile(parentDir: File?, name: String, content: String = ""): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetDir = parentDir?.takeIf { it.isDirectory && it.canWrite() } ?: lumoraWorkspaceDir()
                val file = File(targetDir, name.trim())
                if (!file.exists()) {
                    file.parentFile?.mkdirs()
                    file.writeText(content, Charsets.UTF_8)
                }
                file
            }
        }

    suspend fun createNewFolder(parentDir: File, name: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = File(parentDir, name.trim())
            check(folder.mkdirs() || folder.exists()) { "Unable to create folder" }
            folder
        }
    }

    suspend fun deleteFile(file: File): Boolean = withContext(Dispatchers.IO) {
        runCatching { file.deleteRecursively() }.getOrDefault(false)
    }

    suspend fun renameFile(file: File, newName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(file.parentFile, newName.trim())
            check(file.renameTo(target)) { "Could not rename file" }
            target
        }
    }

    suspend fun readText(uri: Uri, maxBytes: Int = 2_000_000): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < maxBytes) {
                    val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toByteArray()
            } ?: if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).readBytes().take(maxBytes).toByteArray()
            } else {
                error("Cannot open file for reading")
            }
            String(bytes, Charsets.UTF_8)
        }
    }

    suspend fun writeText(uri: Uri, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (uri.scheme == "file" && uri.path != null) {
                val f = File(uri.path!!)
                f.writeText(content, Charsets.UTF_8)
            } else {
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("File is read-only; use Save As instead")
            }
            Unit
        }
    }
}
