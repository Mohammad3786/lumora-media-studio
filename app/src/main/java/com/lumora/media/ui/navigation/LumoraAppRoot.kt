package com.lumora.media.ui.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.di.AppContainer
import com.lumora.media.files.FileUtils
import com.lumora.media.ui.components.MiniPlayerBar
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.screens.downloads.DownloaderScreen
import com.lumora.media.ui.screens.files.FilesScreen
import com.lumora.media.ui.screens.files.OtherFileViewerScreen
import com.lumora.media.ui.screens.files.PdfEditorScreen
import com.lumora.media.ui.screens.files.TextEditorScreen
import com.lumora.media.ui.screens.music.MusicScreen
import com.lumora.media.ui.screens.musicplayer.NowPlayingScreen
import com.lumora.media.ui.screens.onboarding.PermissionGateScreen
import com.lumora.media.ui.screens.playlists.PlaylistsScreen
import com.lumora.media.ui.screens.search.SearchScreen
import com.lumora.media.ui.screens.settings.EqualizerSheet
import com.lumora.media.ui.screens.settings.SettingsScreen
import com.lumora.media.ui.screens.vault.PrivateVaultScreen
import com.lumora.media.ui.screens.videoplayer.VideoPlayerScreen
import com.lumora.media.ui.screens.videos.VideosScreen
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.ui.viewmodel.FilesViewModel
import com.lumora.media.ui.viewmodel.LibraryViewModel
import com.lumora.media.ui.viewmodel.SettingsViewModel
import com.lumora.media.util.StoragePermissionState
import kotlinx.coroutines.launch

enum class HomeTab(val label: String, val icon: ImageVector) {
    VIDEOS("Videos", Icons.Rounded.Movie),
    MUSIC("Music", Icons.Rounded.MusicNote),
    FILES("Files", Icons.Rounded.FolderOpen),
    DOWNLOADS("Links", Icons.Rounded.Download),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

sealed class OverlayRoute {
    data object None : OverlayRoute()
    data object VideoPlayer : OverlayRoute()
    data object NowPlaying : OverlayRoute()
    data object Search : OverlayRoute()
    data object PrivateVault : OverlayRoute()
    data object Playlists : OverlayRoute()
    data class Downloader(val initialUrl: String = "") : OverlayRoute()
    data class PdfEditor(val uri: Uri, val name: String) : OverlayRoute()
    data class TextEditor(val uri: Uri, val name: String) : OverlayRoute()
    data class OtherFileViewer(val uri: Uri, val name: String, val mimeType: String) : OverlayRoute()
}

data class ExternalOpenRequest(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val token: Long = System.currentTimeMillis()
)

@Composable
fun LumoraAppRoot(
    container: AppContainer,
    libraryVm: LibraryViewModel,
    filesVm: FilesViewModel,
    settingsVm: SettingsViewModel,
    permissionState: StoragePermissionState,
    externalRequest: ExternalOpenRequest?,
    sharedDownloadUrl: String? = null,
    onConsumeExternalRequest: () -> Unit,
    onConsumeSharedUrl: () -> Unit = {},
    onRequestMediaPermissions: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onEnterPip: () -> Unit,
    onVideoScreenActiveChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsVm.settings.collectAsState()
    val videos by libraryVm.videos.collectAsState()
    val audio by libraryVm.audio.collectAsState()
    val favorites by libraryVm.favorites.collectAsState()
    val allMedia by libraryVm.allMedia.collectAsState()
    val playbackStates by libraryVm.playbackStates.collectAsState()
    val playlists by libraryVm.playlists.collectAsState()
    val playlistEntries by libraryVm.playlistEntries.collectAsState()
    val isScanning by libraryVm.isScanning.collectAsState()
    val videoSort by libraryVm.videoSort.collectAsState()
    val videoGridMode by libraryVm.videoGridMode.collectAsState()
    val selectedVideoFolder by libraryVm.selectedVideoFolder.collectAsState()
    val scanMessage by libraryVm.scanMessage.collectAsState()

    val scannedFiles by filesVm.scannedFiles.collectAsState()
    val directoryItems by filesVm.directoryItems.collectAsState()
    val recentFiles by filesVm.recentFiles.collectAsState()
    val selectedCategory by filesVm.selectedCategory.collectAsState()
    val browseMode by filesVm.browseMode.collectAsState()
    val currentDir by filesVm.currentDir.collectAsState()
    val filesLoading by filesVm.isLoading.collectAsState()
    val filesToast by filesVm.toastMessage.collectAsState()

    val playbackSnapshot by container.playbackController.snapshot.collectAsState()

    var activeTab by remember { mutableStateOf(HomeTab.VIDEOS) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var showEqualizer by remember { mutableStateOf(false) }
    var playlistPickerTarget by remember { mutableStateOf<MediaItemEntity?>(null) }

    val openAnyFile: (Uri, String, String) -> Unit = { uri, name, mime ->
        val ext = name.substringAfterLast('.', "").lowercase()
        val effectiveMime = mime.ifBlank { FileUtils.guessMimeType(name) }
        when {
            effectiveMime.startsWith("video/") || (FileUtils.isVideo(ext) && !effectiveMime.startsWith("text/")) -> {
                container.playbackController.playExternalUri(uri, name, isVideo = true)
                overlay = OverlayRoute.VideoPlayer
            }
            effectiveMime.startsWith("audio/") || FileUtils.isAudio(ext) -> {
                container.playbackController.playExternalUri(uri, name, isVideo = false)
                overlay = OverlayRoute.NowPlaying
            }
            effectiveMime == "application/pdf" || ext == "pdf" -> {
                filesVm.recordOpened(uri, name, uri.path, mime = "application/pdf")
                overlay = OverlayRoute.PdfEditor(uri, name)
            }
            FileUtils.isEditableText(ext) || effectiveMime.startsWith("text/") ||
                effectiveMime == "application/json" || effectiveMime == "application/xml" -> {
                filesVm.recordOpened(uri, name, uri.path, mime = effectiveMime)
                overlay = OverlayRoute.TextEditor(uri, name)
            }
            else -> {
                filesVm.recordOpened(uri, name, uri.path, mime = effectiveMime)
                overlay = OverlayRoute.OtherFileViewer(uri, name, effectiveMime)
            }
        }
    }

    val systemFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = container.fileRepository.resolveDisplayName(uri)
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: FileUtils.guessMimeType(name)
            openAnyFile(uri, name, mime)
            if (!settings.onboardingCompleted) settingsVm.completeOnboarding()
        }
    }

    val systemVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = container.fileRepository.resolveDisplayName(uri)
            openAnyFile(uri, name, "video/*")
        }
    }

    val systemAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = container.fileRepository.resolveDisplayName(uri)
            openAnyFile(uri, name, "audio/*")
        }
    }

    LaunchedEffect(overlay) {
        onVideoScreenActiveChanged(overlay is OverlayRoute.VideoPlayer)
    }

    LaunchedEffect(externalRequest?.token) {
        if (externalRequest != null) {
            if (!settings.onboardingCompleted) settingsVm.completeOnboarding()
            openAnyFile(externalRequest.uri, externalRequest.name, externalRequest.mimeType)
            onConsumeExternalRequest()
        }
    }

    // Handle shared URLs from browser/apps -> open Link Downloader pre-filled!
    LaunchedEffect(sharedDownloadUrl) {
        if (!sharedDownloadUrl.isNullOrBlank()) {
            if (!settings.onboardingCompleted) settingsVm.completeOnboarding()
            overlay = OverlayRoute.Downloader(sharedDownloadUrl)
            onConsumeSharedUrl()
        }
    }

    // Fixed: include Android 14+ hasPartialVisualAccess so videos scan reliably on first open!
    LaunchedEffect(
        permissionState.hasVideoAccess,
        permissionState.hasPartialVisualAccess,
        permissionState.hasAudioAccess,
        permissionState.hasAllFilesAccess,
        settings.onboardingCompleted
    ) {
        if (permissionState.hasAnyMediaAccess) {
            libraryVm.scanLibrary(
                includeVideos = permissionState.hasVideoAccess || permissionState.hasPartialVisualAccess || permissionState.hasAllFilesAccess,
                includeAudio = permissionState.hasAudioAccess || permissionState.hasAllFilesAccess
            )
            filesVm.refreshDocuments()
        }
    }

    LaunchedEffect(scanMessage) {
        scanMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            libraryVm.clearScanMessage()
        }
    }
    LaunchedEffect(filesToast) {
        filesToast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            filesVm.clearMessage()
        }
    }

    if (!settings.onboardingCompleted && overlay == OverlayRoute.None) {
        PermissionGateScreen(
            permissionState = permissionState,
            onRequestMediaPermissions = onRequestMediaPermissions,
            onRequestAllFilesAccess = onRequestAllFilesAccess,
            onOpenSystemSettings = onOpenSystemSettings,
            onContinueWithAccess = {
                settingsVm.completeOnboarding()
                libraryVm.scanLibrary()
                filesVm.refreshDocuments()
            },
            onContinueWithFilePicker = {
                settingsVm.completeOnboarding()
                activeTab = HomeTab.FILES
                systemFilePicker.launch(arrayOf("*/*"))
            }
        )
        return
    }

    val canNavigateBack = overlay != OverlayRoute.None ||
        (activeTab == HomeTab.FILES && browseMode && currentDir.parentFile != null && currentDir.absolutePath != container.fileRepository.rootDirectory().absolutePath)
    BackHandler(enabled = canNavigateBack) {
        if (overlay != OverlayRoute.None) {
            overlay = OverlayRoute.None
        } else if (activeTab == HomeTab.FILES && browseMode) {
            filesVm.navigateUp()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    HomeTab.VIDEOS -> VideosScreen(
                        videos = videos,
                        playbackStates = playbackStates,
                        selectedFolder = selectedVideoFolder,
                        sortOption = videoSort,
                        gridMode = videoGridMode,
                        isScanning = isScanning,
                        hasPermission = permissionState.hasVideoAccess || permissionState.hasPartialVisualAccess || permissionState.hasAllFilesAccess,
                        onSelectFolder = libraryVm::selectVideoFolder,
                        onChangeSort = libraryVm::setVideoSort,
                        onToggleGridMode = libraryVm::toggleVideoGridMode,
                        onRefresh = { libraryVm.scanLibrary(includeVideos = true, includeAudio = false) },
                        onOpenSearch = { overlay = OverlayRoute.Search },
                        onOpenDownloader = { overlay = OverlayRoute.Downloader() },
                        onPickExternalVideo = { systemVideoPicker.launch(arrayOf("video/*")) },
                        onRequestPermission = onRequestMediaPermissions,
                        onPlayVideo = { list, idx ->
                            container.playbackController.playMediaList(
                                list, idx,
                                resumeIfSaved = settings.resumePlayback,
                                speed = settings.defaultPlaybackSpeed
                            )
                            overlay = OverlayRoute.VideoPlayer
                        },
                        onToggleFavorite = libraryVm::toggleFavorite,
                        onAddToPlaylist = { playlistPickerTarget = it },
                        onCreateFolder = libraryVm::createVideoFolder,
                        onMoveVideoToFolder = libraryVm::moveVideoToFolder
                    )

                    HomeTab.MUSIC -> MusicScreen(
                        tracks = audio,
                        currentMediaId = playbackSnapshot.mediaId,
                        isPlaying = playbackSnapshot.isPlaying,
                        isScanning = isScanning,
                        hasPermission = permissionState.hasAudioAccess || permissionState.hasAllFilesAccess,
                        onRefresh = { libraryVm.scanLibrary(includeVideos = false, includeAudio = true) },
                        onOpenSearch = { overlay = OverlayRoute.Search },
                        onOpenEqualizer = { showEqualizer = true },
                        onPickExternalAudio = { systemAudioPicker.launch(arrayOf("audio/*")) },
                        onRequestPermission = onRequestMediaPermissions,
                        onPlayTracks = { list, idx ->
                            container.playbackController.playMediaList(list, idx, resumeIfSaved = false)
                        },
                        onShufflePlay = { list ->
                            container.playbackController.playMediaList(list.shuffled(), 0, resumeIfSaved = false)
                            overlay = OverlayRoute.NowPlaying
                        },
                        onToggleFavorite = libraryVm::toggleFavorite,
                        onAddToPlaylist = { playlistPickerTarget = it }
                    )

                    HomeTab.FILES -> FilesScreen(
                        scannedFiles = scannedFiles,
                        directoryItems = directoryItems,
                        recentFiles = recentFiles,
                        selectedCategory = selectedCategory,
                        browseMode = browseMode,
                        currentDir = currentDir,
                        isLoading = filesLoading,
                        hasAllFilesAccess = permissionState.hasAllFilesAccess,
                        onSetBrowseMode = filesVm::setBrowseMode,
                        onSelectCategory = filesVm::selectCategory,
                        onRefresh = {
                            if (browseMode) filesVm.openDirectory(currentDir) else filesVm.refreshDocuments()
                        },
                        onOpenDirectory = filesVm::openDirectory,
                        onNavigateUp = { filesVm.navigateUp() },
                        onOpenFile = openAnyFile,
                        onPickSystemFile = { systemFilePicker.launch(arrayOf("*/*")) },
                        onRequestAllFilesAccess = onRequestAllFilesAccess,
                        onOpenSearch = { overlay = OverlayRoute.Search },
                        onCreateFile = { name, template ->
                            filesVm.createNewFile(name, template) { created ->
                                openAnyFile(Uri.fromFile(created), created.name, FileUtils.guessMimeType(created.name))
                            }
                        },
                        onCreateFolder = filesVm::createNewFolder,
                        onRenameFile = filesVm::renameFile,
                        onDeleteFile = filesVm::deleteFile
                    )

                    HomeTab.DOWNLOADS -> DownloaderScreen(
                        downloader = container.linkDownloader,
                        onOpenLocalFile = openAnyFile,
                        onStreamUrl = { uri, name, isVideo ->
                            container.playbackController.playExternalUri(uri, name, isVideo)
                            overlay = if (isVideo) OverlayRoute.VideoPlayer else OverlayRoute.NowPlaying
                        },
                        onBack = { activeTab = HomeTab.VIDEOS }
                    )

                    HomeTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        permissionState = permissionState,
                        videoCount = videos.size,
                        audioCount = audio.size,
                        onUpdateSettings = settingsVm::update,
                        onRequestMediaPermissions = onRequestMediaPermissions,
                        onRequestAllFilesAccess = onRequestAllFilesAccess,
                        onOpenEqualizer = { showEqualizer = true },
                        onOpenVault = { overlay = OverlayRoute.PrivateVault },
                        onOpenPlaylists = { overlay = OverlayRoute.Playlists },
                        onClearHistory = {
                            libraryVm.clearHistory()
                            Toast.makeText(context, "Playback history cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        if (overlay == OverlayRoute.None) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                MiniPlayerBar(
                    snapshot = playbackSnapshot,
                    onClick = { overlay = if (playbackSnapshot.isVideo) OverlayRoute.VideoPlayer else OverlayRoute.NowPlaying },
                    onTogglePlay = { container.playbackController.togglePlayPause() },
                    onNext = { container.playbackController.skipNext() },
                    onDismiss = { container.playbackController.clearQueueAndStop() }
                )

                XHairline()

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    HomeTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(23.dp)) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = XMuted,
                                unselectedTextColor = XMuted
                            )
                        )
                    }
                }
            }
        }

        when (val route = overlay) {
            OverlayRoute.None -> Unit
            OverlayRoute.VideoPlayer -> VideoPlayerScreen(
                playbackController = container.playbackController,
                settings = settings,
                sleepTimer = container.sleepTimer,
                onEnterPip = onEnterPip,
                onOpenEqualizer = { showEqualizer = true },
                onBack = { overlay = OverlayRoute.None }
            )
            OverlayRoute.NowPlaying -> NowPlayingScreen(
                playbackController = container.playbackController,
                sleepTimer = container.sleepTimer,
                favorites = favorites,
                onToggleFavorite = libraryVm::toggleFavorite,
                onOpenEqualizer = { showEqualizer = true },
                onBack = { overlay = OverlayRoute.None }
            )
            is OverlayRoute.Downloader -> DownloaderScreen(
                downloader = container.linkDownloader,
                initialUrl = route.initialUrl,
                onOpenLocalFile = openAnyFile,
                onStreamUrl = { uri, name, isVideo ->
                    container.playbackController.playExternalUri(uri, name, isVideo)
                    overlay = if (isVideo) OverlayRoute.VideoPlayer else OverlayRoute.NowPlaying
                },
                onBack = { overlay = OverlayRoute.None }
            )
            OverlayRoute.Playlists -> PlaylistsScreen(
                playlists = playlists,
                entries = playlistEntries,
                allMedia = allMedia,
                favorites = favorites,
                playbackStates = playbackStates,
                onCreatePlaylist = libraryVm::createPlaylist,
                onDeletePlaylist = libraryVm::deletePlaylist,
                onRemoveFromPlaylist = libraryVm::removeFromPlaylist,
                onMoveItem = libraryVm::movePlaylistItem,
                onPlayMedia = { list, idx ->
                    val target = list.getOrNull(idx) ?: return@PlaylistsScreen
                    val isVid = target.type == "VIDEO"
                    container.playbackController.playMediaList(list, idx, resumeIfSaved = isVid && settings.resumePlayback)
                    overlay = if (isVid) OverlayRoute.VideoPlayer else OverlayRoute.NowPlaying
                }
            )
            OverlayRoute.Search -> SearchScreen(
                allMedia = allMedia,
                allFiles = scannedFiles,
                onPlayMedia = { list, idx ->
                    val target = list.getOrNull(idx) ?: return@SearchScreen
                    val isVid = target.type == "VIDEO"
                    container.playbackController.playMediaList(list, idx, resumeIfSaved = isVid && settings.resumePlayback)
                    overlay = if (isVid) OverlayRoute.VideoPlayer else OverlayRoute.NowPlaying
                },
                onOpenFile = openAnyFile,
                onBack = { overlay = OverlayRoute.None }
            )
            OverlayRoute.PrivateVault -> PrivateVaultScreen(
                db = container.database,
                fileRepo = container.fileRepository,
                settings = settings,
                onSavePinHash = { hash -> settingsVm.update { it.copy(vaultPinHash = hash) } },
                onBack = { overlay = OverlayRoute.None }
            )
            is OverlayRoute.PdfEditor -> PdfEditorScreen(
                uri = route.uri,
                fileName = route.name,
                initialDarkInvert = settings.pdfDarkInvert,
                onBack = {
                    filesVm.refreshDocuments()
                    overlay = OverlayRoute.None
                }
            )
            is OverlayRoute.TextEditor -> TextEditorScreen(
                uri = route.uri,
                fileName = route.name,
                fileRepo = container.fileRepository,
                initialFontSize = settings.editorFontSizeSp,
                showLineNumbersDefault = settings.editorShowLineNumbers,
                onBack = {
                    filesVm.refreshDocuments()
                    overlay = OverlayRoute.None
                }
            )
            is OverlayRoute.OtherFileViewer -> OtherFileViewerScreen(
                uri = route.uri,
                fileName = route.name,
                mimeType = route.mimeType,
                onEditAsText = { overlay = OverlayRoute.TextEditor(route.uri, route.name) },
                onBack = { overlay = OverlayRoute.None }
            )
        }
    }

    if (showEqualizer) {
        EqualizerSheet(audioEffects = container.audioEffects, onDismiss = { showEqualizer = false })
    }

    playlistPickerTarget?.let { target ->
        var newPlName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { playlistPickerTarget = null },
            containerColor = ObsidianCard,
            title = { Text("Add to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF202327))
                                .clickable {
                                    libraryVm.addToPlaylist(pl.id, target.id)
                                    Toast.makeText(context, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                                    playlistPickerTarget = null
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = XBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(pl.name, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    OutlinedTextField(
                        value = newPlName,
                        onValueChange = { newPlName = it },
                        label = { Text("Or create new playlist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlName.isNotBlank()) {
                            val name = newPlName.trim()
                            scope.launch {
                                val newId = container.mediaRepository.createPlaylist(name)
                                container.mediaRepository.addToPlaylist(newId, target.id)
                                Toast.makeText(context, "Added to \"$name\"", Toast.LENGTH_SHORT).show()
                            }
                        }
                        playlistPickerTarget = null
                    }
                ) {
                    if (newPlName.isNotBlank()) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = XBlue)
                        Spacer(Modifier.width(4.dp))
                        Text("Create & Add", color = XBlue)
                    } else {
                        Text("Close", color = XBlue)
                    }
                }
            }
        )
    }
}
