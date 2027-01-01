package com.lumora.media.data.repository

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.db.PlaybackStateEntity
import com.lumora.media.data.db.PlaylistEntity
import com.lumora.media.data.db.PlaylistEntryEntity
import com.lumora.media.data.model.MediaKind
import com.lumora.media.files.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class MediaLibraryRepository(
    private val context: Context,
    private val db: LumoraDatabase
) {
    private val mediaDao = db.mediaDao()
    private val stateDao = db.playbackStateDao()
    private val playlistDao = db.playlistDao()

    fun observeVideos(): Flow<List<MediaItemEntity>> = mediaDao.observeVideos()
    fun observeAudio(): Flow<List<MediaItemEntity>> = mediaDao.observeAudio()
    fun observeFavorites(): Flow<List<MediaItemEntity>> = mediaDao.observeFavorites()
    fun observeAllMedia(): Flow<List<MediaItemEntity>> = mediaDao.observeAllMedia()
    fun observePlaybackStates(): Flow<List<PlaybackStateEntity>> = stateDao.observeAll()
    fun observePlaylists(): Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()
    fun observePlaylistEntries(): Flow<List<PlaylistEntryEntity>> = playlistDao.observeAllEntries()
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaItemEntity>> =
        playlistDao.observePlaylistItems(playlistId)

    fun searchMedia(query: String): Flow<List<MediaItemEntity>> = mediaDao.searchMedia(query)

    suspend fun getMediaById(id: String): MediaItemEntity? = mediaDao.getById(id)
    suspend fun getMediaByUri(uri: String): MediaItemEntity? = mediaDao.getByUri(uri)
    suspend fun getPlaybackState(mediaId: String): PlaybackStateEntity? = stateDao.getState(mediaId)

    suspend fun toggleFavorite(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        mediaDao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun savePlaybackPosition(
        mediaId: String,
        positionMs: Long,
        durationMs: Long,
        incrementPlayCount: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val existing = stateDao.getState(mediaId)
        val nextCount = if (incrementPlayCount) (existing?.playCount ?: 0) + 1 else (existing?.playCount ?: 0)
        // Clear resume position when within last 3 seconds of video/track
        val savedPos = if (durationMs > 10_000L && positionMs >= durationMs - 3_000L) 0L else positionMs.coerceAtLeast(0L)
        stateDao.upsert(
            PlaybackStateEntity(
                mediaId = mediaId,
                position = savedPos,
                duration = durationMs.coerceAtLeast(0L),
                lastPlayed = System.currentTimeMillis(),
                playCount = nextCount,
                audioTrack = existing?.audioTrack,
                subtitleTrack = existing?.subtitleTrack
            )
        )
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long = withContext(Dispatchers.IO) {
        playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(id: Long, name: String, description: String = "") = withContext(Dispatchers.IO) {
        playlistDao.updatePlaylist(id, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(id: Long) = withContext(Dispatchers.IO) {
        playlistDao.deleteEntriesForPlaylist(id)
        playlistDao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: Long, mediaId: String) = withContext(Dispatchers.IO) {
        val nextOrder = playlistDao.maxOrder(playlistId) + 1
        playlistDao.insertEntry(PlaylistEntryEntity(playlistId, mediaId, nextOrder))
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaId: String) = withContext(Dispatchers.IO) {
        playlistDao.removeEntry(playlistId, mediaId)
    }

    suspend fun reorderPlaylist(playlistId: Long, orderedMediaIds: List<String>) = withContext(Dispatchers.IO) {
        playlistDao.replaceOrder(playlistId, orderedMediaIds)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        stateDao.clearAll()
    }

    /**
     * Creates a new custom video folder inside Movies/ so users can organize videos by topic/series.
     */
    suspend fun createVideoFolder(folderName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            val dir = File(base, folderName.trim())
            check(dir.mkdirs() || dir.exists()) { "Could not create folder (grant All Files Access)" }
            dir
        }
    }

    /**
     * Moves a local video file into a chosen folder inside Movies/ and updates Room + MediaStore.
     */
    suspend fun moveVideoToFolder(video: MediaItemEntity, targetFolderName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val srcFile = File(video.path)
                require(video.path.isNotBlank() && srcFile.exists()) { "Video file path is unavailable — enable All Files Access" }
                val destDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), targetFolderName.trim())
                destDir.mkdirs()
                val destFile = File(destDir, srcFile.name)
                if (srcFile.absolutePath == destFile.absolutePath) return@runCatching destFile

                val moved = srcFile.renameTo(destFile) || run {
                    srcFile.copyTo(destFile, overwrite = true)
                    srcFile.delete()
                    true
                }
                check(moved && destFile.exists()) { "Failed to move video" }

                val newUri = Uri.fromFile(destFile).toString()
                mediaDao.updateMovedVideo(video.id, targetFolderName.trim(), destFile.absolutePath, newUri)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(srcFile.absolutePath, destFile.absolutePath),
                    null,
                    null
                )
                destFile
            }
        }

    suspend fun scanDeviceMedia(includeVideos: Boolean = true, includeAudio: Boolean = true): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            val existingFavIds = mediaDao.getFavoritesSync().map { it.id }.toSet()
            var videoCount = 0
            var audioCount = 0

            if (includeVideos) {
                val videosByPath = LinkedHashMap<String, MediaItemEntity>()
                queryVideos(existingFavIds).forEach { v ->
                    val key = v.path.ifBlank { v.uri }
                    videosByPath[key] = v
                }

                // Also scan common internal storage folders directly so videos skipped by MediaStore (WhatsApp, Telegram, Downloads, Lumora) show up with real names & thumbnails!
                scanDirectMediaFolders(
                    isVideo = true,
                    favIds = existingFavIds,
                    existingKeys = videosByPath.keys
                ).forEach { v ->
                    val key = v.path.ifBlank { v.uri }
                    videosByPath.putIfAbsent(key, v)
                }

                val videos = videosByPath.values.toList()
                videoCount = videos.size
                if (videos.isNotEmpty()) {
                    mediaDao.upsertAll(videos)
                    mediaDao.deleteStaleByType(MediaKind.VIDEO.name, videos.map { it.id })
                } else {
                    mediaDao.deleteAllByType(MediaKind.VIDEO.name)
                }
            }

            if (includeAudio) {
                val audioByPath = LinkedHashMap<String, MediaItemEntity>()
                queryAudio(existingFavIds).forEach { a ->
                    val key = a.path.ifBlank { a.uri }
                    audioByPath[key] = a
                }
                scanDirectMediaFolders(
                    isVideo = false,
                    favIds = existingFavIds,
                    existingKeys = audioByPath.keys
                ).forEach { a ->
                    val key = a.path.ifBlank { a.uri }
                    audioByPath.putIfAbsent(key, a)
                }

                val audios = audioByPath.values.toList()
                audioCount = audios.size
                if (audios.isNotEmpty()) {
                    mediaDao.upsertAll(audios)
                    mediaDao.deleteStaleByType(MediaKind.AUDIO.name, audios.map { it.id })
                } else {
                    mediaDao.deleteAllByType(MediaKind.AUDIO.name)
                }
            }

            videoCount to audioCount
        }

    private fun scanDirectMediaFolders(
        isVideo: Boolean,
        favIds: Set<String>,
        existingKeys: Set<String>
    ): List<MediaItemEntity> {
        val root = Environment.getExternalStorageDirectory()
        val results = mutableListOf<MediaItemEntity>()
        val seenPaths = existingKeys.toMutableSet()
        val targetDirs = if (isVideo) {
            listOf(
                "DCIM", "Movies", "Download", "Downloads", "Recordings", "ScreenRecorder",
                "Pictures", "Telegram", "WhatsApp/Media/WhatsApp Video",
                "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
                "Android/media/org.telegram.messenger/Telegram/Telegram Video"
            )
        } else {
            listOf(
                "Music", "Download", "Downloads", "Podcasts", "Audiobooks", "Ringtones",
                "Recordings", "WhatsApp/Media/WhatsApp Audio",
                "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio"
            )
        }

        for (rel in targetDirs) {
            val dir = File(root, rel)
            if (dir.exists() && dir.isDirectory && dir.canRead()) {
                walkMedia(dir, depth = 0, maxDepth = 3, isVideo = isVideo, favIds = favIds, seen = seenPaths, out = results, limit = 400)
            }
        }
        return results
    }

    private fun walkMedia(
        dir: File,
        depth: Int,
        maxDepth: Int,
        isVideo: Boolean,
        favIds: Set<String>,
        seen: MutableSet<String>,
        out: MutableList<MediaItemEntity>,
        limit: Int
    ) {
        if (depth > maxDepth || out.size >= limit) return
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (out.size >= limit) return
            if (f.name.startsWith(".")) continue
            if (f.isDirectory) {
                if (f.name != "thumbnails" && f.name != ".thumbnails") {
                    walkMedia(f, depth + 1, maxDepth, isVideo, favIds, seen, out, limit)
                }
            } else if (f.length() > 1024L && f.absolutePath !in seen) {
                val ext = f.extension.lowercase()
                val matches = if (isVideo) FileUtils.isVideo(ext) else FileUtils.isAudio(ext)
                if (!matches) continue
                seen.add(f.absolutePath)
                val folderName = f.parentFile?.name?.ifBlank { if (isVideo) "Videos" else "Music" } ?: if (isVideo) "Videos" else "Music"
                val idPrefix = if (isVideo) "fvid_" else "faud_"
                val id = "$idPrefix${f.absolutePath.hashCode()}"
                val fileUri = Uri.fromFile(f).toString()
                var dur = 0L
                var w = 0
                var h = 0
                if (isVideo && out.size < 80) {
                    runCatching {
                        val mmr = MediaMetadataRetriever()
                        mmr.setDataSource(f.absolutePath)
                        dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        mmr.release()
                    }
                }
                out += MediaItemEntity(
                    id = id,
                    uri = fileUri,
                    path = f.absolutePath,
                    type = if (isVideo) MediaKind.VIDEO.name else MediaKind.AUDIO.name,
                    title = f.nameWithoutExtension.ifBlank { f.name },
                    artist = folderName,
                    album = folderName,
                    duration = dur,
                    size = f.length(),
                    folder = folderName,
                    mimeType = FileUtils.guessMimeType(f.name),
                    width = w,
                    height = h,
                    artworkUri = if (isVideo) fileUri else null,
                    dateAdded = f.lastModified(),
                    isFavorite = id in favIds
                )
            }
        }
    }

    private fun queryVideos(favIds: Set<String>): List<MediaItemEntity> {
        val list = mutableListOf<MediaItemEntity>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val rawId = cursor.getLong(idCol)
                    val id = "vid_$rawId"
                    val uri = ContentUris.withAppendedId(collection, rawId).toString()
                    val path = cursor.getString(dataCol) ?: ""
                    val folder = cursor.getString(bucketCol)?.takeIf { it.isNotBlank() }
                        ?: path.takeIf { it.isNotBlank() }?.let { File(it).parentFile?.name }
                        ?: "Videos"
                    val displayName = cursor.getString(nameCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')
                        ?: "Video"
                    // Prefer readable file:// URI for thumbnail decoding when file is directly accessible
                    val thumbUri = if (path.isNotBlank() && File(path).canRead()) Uri.fromFile(File(path)).toString() else uri
                    list += MediaItemEntity(
                        id = id,
                        uri = uri,
                        path = path,
                        type = MediaKind.VIDEO.name,
                        title = title,
                        artist = folder,
                        album = folder,
                        duration = cursor.getLong(durCol).coerceAtLeast(0L),
                        size = cursor.getLong(sizeCol).coerceAtLeast(0L),
                        folder = folder,
                        mimeType = cursor.getString(mimeCol) ?: FileUtils.guessMimeType(displayName ?: "video.mp4"),
                        width = cursor.getInt(wCol),
                        height = cursor.getInt(hCol),
                        artworkUri = thumbUri,
                        dateAdded = cursor.getLong(dateCol) * 1000L,
                        isFavorite = id in favIds
                    )
                }
            }
        }
        return list
    }

    private fun queryAudio(favIds: Set<String>): List<MediaItemEntity> {
        val list = mutableListOf<MediaItemEntity>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA
        )
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.SIZE} > 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val rawId = cursor.getLong(idCol)
                    val id = "aud_$rawId"
                    val uri = ContentUris.withAppendedId(collection, rawId).toString()
                    val path = cursor.getString(dataCol) ?: ""
                    val folder = path.takeIf { it.isNotBlank() }?.let { File(it).parentFile?.name } ?: "Music"
                    val albumId = cursor.getLong(albumIdCol)
                    val artworkUri = if (albumId > 0L) ContentUris.withAppendedId(albumArtBase, albumId).toString() else null
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") folder else rawAlbum
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: cursor.getString(nameCol)?.substringBeforeLast('.')
                        ?: "Audio Track"
                    list += MediaItemEntity(
                        id = id,
                        uri = uri,
                        path = path,
                        type = MediaKind.AUDIO.name,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = cursor.getLong(durCol).coerceAtLeast(0L),
                        size = cursor.getLong(sizeCol).coerceAtLeast(0L),
                        folder = folder,
                        mimeType = cursor.getString(mimeCol) ?: "audio/*",
                        artworkUri = artworkUri,
                        dateAdded = cursor.getLong(dateCol) * 1000L,
                        isFavorite = id in favIds
                    )
                }
            }
        }
        return list
    }
}
