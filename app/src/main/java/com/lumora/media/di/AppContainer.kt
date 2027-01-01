package com.lumora.media.di

import android.content.Context
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.data.prefs.SettingsDataStore
import com.lumora.media.data.repository.FileBrowserRepository
import com.lumora.media.data.repository.MediaLibraryRepository
import com.lumora.media.files.LinkDownloader
import com.lumora.media.media.AudioEffectsManager
import com.lumora.media.media.PlaybackController
import com.lumora.media.media.SleepTimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: LumoraDatabase = LumoraDatabase.getInstance(appContext)
    val settingsStore: SettingsDataStore = SettingsDataStore(appContext)
    val mediaRepository: MediaLibraryRepository = MediaLibraryRepository(appContext, database)
    val fileRepository: FileBrowserRepository = FileBrowserRepository(appContext, database)
    val audioEffects: AudioEffectsManager = AudioEffectsManager()
    val sleepTimer: SleepTimerManager = SleepTimerManager()
    val linkDownloader: LinkDownloader = LinkDownloader(appContext, database).apply {
        onMediaDownloaded = {
            appScope.launch { mediaRepository.scanDeviceMedia(includeVideos = true, includeAudio = true) }
        }
    }
    val playbackController: PlaybackController = PlaybackController(
        context = appContext,
        mediaRepository = mediaRepository,
        audioEffects = audioEffects,
        sleepTimer = sleepTimer
    )
}
