package com.lumora.media.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumora.media.data.db.RecentFileEntity
import com.lumora.media.data.model.FileCategory
import com.lumora.media.data.model.LocalFileItem
import com.lumora.media.data.repository.FileBrowserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class FilesViewModel(
    private val fileRepo: FileBrowserRepository
) : ViewModel() {

    val recentFiles: StateFlow<List<RecentFileEntity>> = fileRepo.observeRecentFiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCategory = MutableStateFlow(FileCategory.ALL)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _browseMode = MutableStateFlow(false) // false = Smart Library, true = Internal Storage Folders
    val browseMode: StateFlow<Boolean> = _browseMode.asStateFlow()

    private val _currentDir = MutableStateFlow<File>(fileRepo.rootDirectory())
    val currentDir: StateFlow<File> = _currentDir.asStateFlow()

    private val _scannedFiles = MutableStateFlow<List<LocalFileItem>>(emptyList())
    val scannedFiles: StateFlow<List<LocalFileItem>> = _scannedFiles.asStateFlow()

    private val _directoryItems = MutableStateFlow<List<LocalFileItem>>(emptyList())
    val directoryItems: StateFlow<List<LocalFileItem>> = _directoryItems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun setBrowseMode(enabled: Boolean) {
        _browseMode.value = enabled
        if (enabled) openDirectory(_currentDir.value) else refreshDocuments()
    }

    fun selectCategory(category: FileCategory) {
        _selectedCategory.value = category
        refreshDocuments()
    }

    fun refreshDocuments() {
        viewModelScope.launch {
            _isLoading.value = true
            _scannedFiles.value = fileRepo.scanDocuments(_selectedCategory.value)
            _isLoading.value = false
        }
    }

    fun openDirectory(dir: File) {
        viewModelScope.launch {
            _isLoading.value = true
            _currentDir.value = dir
            _directoryItems.value = fileRepo.listDirectory(dir)
            _isLoading.value = false
        }
    }

    fun navigateUp(): Boolean {
        val root = fileRepo.rootDirectory()
        val cur = _currentDir.value
        val parent = cur.parentFile ?: return false
        return if (cur.absolutePath != root.absolutePath && parent.absolutePath.length >= root.absolutePath.length) {
            openDirectory(parent)
            true
        } else {
            false
        }
    }

    fun recordOpened(uri: Uri, name: String? = null, path: String? = null, size: Long = 0L, mime: String? = null) {
        viewModelScope.launch {
            fileRepo.recordRecentFile(uri, name, path, size, mime)
        }
    }

    fun createNewFile(name: String, content: String = "", onCreated: (File) -> Unit) {
        viewModelScope.launch {
            val targetDir = if (_browseMode.value) _currentDir.value else null
            fileRepo.createNewFile(targetDir, name, content)
                .onSuccess { file ->
                    _toastMessage.value = "Created ${file.name}"
                    if (_browseMode.value) openDirectory(_currentDir.value) else refreshDocuments()
                    onCreated(file)
                }
                .onFailure {
                    _toastMessage.value = "Failed: ${it.message}"
                }
        }
    }

    fun createNewFolder(name: String) {
        viewModelScope.launch {
            fileRepo.createNewFolder(_currentDir.value, name)
                .onSuccess {
                    _toastMessage.value = "Created folder $name"
                    openDirectory(_currentDir.value)
                }
                .onFailure {
                    _toastMessage.value = "Folder error: ${it.message}"
                }
        }
    }

    fun renameFile(path: String, newName: String) {
        viewModelScope.launch {
            fileRepo.renameFile(File(path), newName)
                .onSuccess {
                    _toastMessage.value = "Renamed to $newName"
                    if (_browseMode.value) openDirectory(_currentDir.value) else refreshDocuments()
                }
                .onFailure {
                    _toastMessage.value = "Rename failed: ${it.message}"
                }
        }
    }

    fun deleteFile(path: String) {
        viewModelScope.launch {
            val ok = fileRepo.deleteFile(File(path))
            _toastMessage.value = if (ok) "Deleted" else "Could not delete file"
            if (_browseMode.value) openDirectory(_currentDir.value) else refreshDocuments()
        }
    }

    fun clearMessage() { _toastMessage.value = null }

    class Factory(private val repo: FileBrowserRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FilesViewModel(repo) as T
    }
}
