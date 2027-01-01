package com.lumora.media.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "media_item")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val path: String,
    val type: String, // "VIDEO" or "AUDIO"
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val size: Long,
    val folder: String,
    val mimeType: String,
    val width: Int = 0,
    val height: Int = 0,
    val artworkUri: String? = null,
    @ColumnInfo(name = "date_added") val dateAdded: Long,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false
)

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey @ColumnInfo(name = "media_id") val mediaId: String,
    val position: Long = 0L,
    val duration: Long = 0L,
    @ColumnInfo(name = "last_played") val lastPlayed: Long = 0L,
    @ColumnInfo(name = "play_count") val playCount: Int = 0,
    @ColumnInfo(name = "audio_track") val audioTrack: String? = null,
    @ColumnInfo(name = "subtitle_track") val subtitleTrack: String? = null
)

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_entry",
    primaryKeys = ["playlist_id", "media_id"],
    indices = [Index("playlist_id"), Index("media_id")]
)
data class PlaylistEntryEntity(
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    @ColumnInfo(name = "media_id") val mediaId: String,
    @ColumnInfo(name = "sort_order") val order: Int
)

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val path: String,
    val category: String,
    val mimeType: String,
    val size: Long,
    @ColumnInfo(name = "last_opened") val lastOpened: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_page") val lastPage: Int = 0
)

@Entity(tableName = "vault_item")
data class VaultItemEntity(
    @PrimaryKey val id: String,
    val originalName: String,
    val originalMimeType: String,
    val encryptedFileName: String,
    val size: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "download_item")
data class DownloadItemEntity(
    @PrimaryKey val id: String,
    val url: String,
    val fileName: String,
    val localPath: String,
    val mimeType: String,
    val category: String, // "VIDEO", "AUDIO", "PDF", "OTHER"
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String, // "QUEUED", "DOWNLOADING", "COMPLETED", "FAILED", "CANCELED"
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
