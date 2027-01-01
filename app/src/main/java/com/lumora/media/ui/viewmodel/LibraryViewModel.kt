package com.lumora.media.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.db.PlaybackStateEntity
import com.lumora.media.data.db.PlaylistEntity
import com.lumora.media.data.db.PlaylistEntryEntity
import com.lumora.media.data.model.SortOption
import com.lumora.media.data.repository.MediaLibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val mediaRepo: MediaLibraryRepository
) : ViewModel() {

    val videos: StateFlow<List<MediaItemEntity>> = mediaRepo.observeVideos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audio: StateFlow<List<MediaItemEntity>> = mediaRepo.observeAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<MediaItemEntity>> = mediaRepo.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMedia: StateFlow<List<MediaItemEntity>> = mediaRepo.observeAllMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackStates: StateFlow<Map<String, PlaybackStateEntity>> = mediaRepo.observePlaybackStates()
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.mediaId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<PlaylistEntity>> = mediaRepo.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistEntries: StateFlow<List<PlaylistEntryEntity>> = mediaRepo.observePlaylistEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _videoSort = MutableStateFlow(SortOption.DATE_ADDED)
    val videoSort: StateFlow<SortOption> = _videoSort.asStateFlow()

    private val _videoGridMode = MutableStateFlow(true)
    val videoGridMode: StateFlow<Boolean> = _videoGridMode.asStateFlow()

    private val _selectedVideoFolder = MutableStateFlow("All")
    val selectedVideoFolder: StateFlow<String> = _selectedVideoFolder.asStateFlow()

    private val _scanMessage = MutableStateFlow<String?>(null)
    val scanMessage: StateFlow<String?> = _scanMessage.asStateFlow()

    fun setVideoSort(sort: SortOption) { _videoSort.value = sort }
    fun toggleVideoGridMode() { _videoGridMode.value = !_videoGridMode.value }
    fun selectVideoFolder(folder: String) { _selectedVideoFolder.value = folder }
    fun clearScanMessage() { _scanMessage.value = null }

    fun scanLibrary(includeVideos: Boolean = true, includeAudio: Boolean = true) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val (v, a) = mediaRepo.scanDeviceMedia(includeVideos, includeAudio)
            _scanMessage.value = "Found $v videos & $a audio tracks"
            _isScanning.value = false
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch { mediaRepo.toggleFavorite(item) }
    }

    fun createPlaylist(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch { mediaRepo.createPlaylist(name, description) }
    }

    fun renamePlaylist(id: Long, name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch { mediaRepo.renamePlaylist(id, name, description) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { mediaRepo.deletePlaylist(id) }
    }

    fun addToPlaylist(playlistId: Long, mediaId: String) {
        viewModelScope.launch { mediaRepo.addToPlaylist(playlistId, mediaId) }
    }

    fun removeFromPlaylist(playlistId: Long, mediaId: String) {
        viewModelScope.launch { mediaRepo.removeFromPlaylist(playlistId, mediaId) }
    }

    fun movePlaylistItem(playlistId: Long, currentIds: List<String>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in currentIds.indices || toIndex !in currentIds.indices) return
        val mutable = currentIds.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch { mediaRepo.reorderPlaylist(playlistId, mutable) }
    }

    fun clearHistory() {
        viewModelScope.launch { mediaRepo.clearHistory() }
    }

    fun createVideoFolder(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            mediaRepo.createVideoFolder(name)
                .onSuccess { _scanMessage.value = "Created folder \"${it.name}\"" }
                .onFailure { _scanMessage.value = "Folder error: ${it.message}" }
        }
    }

    fun moveVideoToFolder(video: MediaItemEntity, targetFolder: String) {
        if (targetFolder.isBlank()) return
        viewModelScope.launch {
            mediaRepo.moveVideoToFolder(video, targetFolder)
                .onSuccess {
                    _scanMessage.value = "Moved to \"$targetFolder\""
                    scanLibrary(includeVideos = true, includeAudio = false)
                }
                .onFailure { _scanMessage.value = "Move failed: ${it.message}" }
        }
    }

    class Factory(private val repo: MediaLibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(repo) as T
    }
}
