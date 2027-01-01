package com.lumora.media.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_item WHERE type = 'VIDEO' ORDER BY date_added DESC")
    fun observeVideos(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_item WHERE type = 'AUDIO' ORDER BY title ASC")
    fun observeAudio(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_item WHERE is_favorite = 1 ORDER BY title ASC")
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_item ORDER BY title ASC")
    fun observeAllMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_item WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_item WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): MediaItemEntity?

    @Query("SELECT * FROM media_item WHERE is_favorite = 1")
    suspend fun getFavoritesSync(): List<MediaItemEntity>

    @Query(
        "SELECT * FROM media_item WHERE title LIKE '%' || :query || '%' " +
            "OR artist LIKE '%' || :query || '%' " +
            "OR album LIKE '%' || :query || '%' " +
            "OR folder LIKE '%' || :query || '%' ORDER BY title ASC"
    )
    fun searchMedia(query: String): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_item WHERE type = :type AND id NOT IN (:activeIds)")
    suspend fun deleteStaleByType(type: String, activeIds: List<String>)

    @Query("DELETE FROM media_item WHERE type = :type")
    suspend fun deleteAllByType(type: String)

    @Query("UPDATE media_item SET is_favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE media_item SET folder = :newFolder, artist = :newFolder, album = :newFolder, path = :newPath, uri = :newUri, artworkUri = :newUri WHERE id = :id")
    suspend fun updateMovedVideo(id: String, newFolder: String, newPath: String, newUri: String)
}

@Dao
interface PlaybackStateDao {
    @Query("SELECT * FROM playback_state ORDER BY last_played DESC")
    fun observeAll(): Flow<List<PlaybackStateEntity>>

    @Query("SELECT * FROM playback_state WHERE media_id = :mediaId LIMIT 1")
    suspend fun getState(mediaId: String): PlaybackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: PlaybackStateEntity)

    @Query("DELETE FROM playback_state")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlist ORDER BY created_at DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_entry ORDER BY playlist_id, sort_order ASC")
    fun observeAllEntries(): Flow<List<PlaylistEntryEntity>>

    @Query(
        "SELECT m.* FROM media_item m " +
            "INNER JOIN playlist_entry e ON m.id = e.media_id " +
            "WHERE e.playlist_id = :playlistId ORDER BY e.sort_order ASC"
    )
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlist SET name = :name, description = :description WHERE id = :id")
    suspend fun updatePlaylist(id: Long, name: String, description: String)

    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_entry WHERE playlist_id = :playlistId")
    suspend fun deleteEntriesForPlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM playlist_entry WHERE playlist_id = :playlistId")
    suspend fun maxOrder(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entry WHERE playlist_id = :playlistId AND media_id = :mediaId")
    suspend fun removeEntry(playlistId: Long, mediaId: String)

    @Transaction
    suspend fun replaceOrder(playlistId: Long, orderedMediaIds: List<String>) {
        deleteEntriesForPlaylist(playlistId)
        orderedMediaIds.forEachIndexed { index, mediaId ->
            insertEntry(PlaylistEntryEntity(playlistId, mediaId, index))
        }
    }
}

@Dao
interface RecentFileDao {
    @Query("SELECT * FROM recent_files ORDER BY last_opened DESC LIMIT 40")
    fun observeRecentFiles(): Flow<List<RecentFileEntity>>

    @Query("SELECT * FROM recent_files WHERE uri = :uri LIMIT 1")
    suspend fun getRecent(uri: String): RecentFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentFileEntity)

    @Query("UPDATE recent_files SET last_page = :page, last_opened = :timestamp WHERE uri = :uri")
    suspend fun updatePage(uri: String, page: Int, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM recent_files WHERE uri = :uri")
    suspend fun delete(uri: String)

    @Query("DELETE FROM recent_files")
    suspend fun clearAll()
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_item ORDER BY addedAt DESC")
    fun observeItems(): Flow<List<VaultItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity)

    @Query("DELETE FROM vault_item WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_item ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM download_item WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadItemEntity)

    @Query("UPDATE download_item SET status = :status, downloadedBytes = :downloaded, totalBytes = :total, fileName = :fileName, localPath = :localPath, mimeType = :mimeType, category = :category, errorMessage = :error WHERE id = :id")
    suspend fun updateProgress(
        id: String,
        status: String,
        downloaded: Long,
        total: Long,
        fileName: String,
        localPath: String,
        mimeType: String,
        category: String,
        error: String?
    )

    @Query("DELETE FROM download_item WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM download_item WHERE status IN ('COMPLETED', 'FAILED', 'CANCELED')")
    suspend fun clearFinished()
}
