package com.lumora.media.di

import android.content.Context
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.data.prefs.SettingsDataStore
import com.lumora.media.data.repository.FileBrowserRepository
import com.lumora.media.data.repository.MediaLibraryRepository
import com.lumora.media.media.AudioEffectsManager
import com.lumora.media.media.PlaybackController
import com.lumora.media.media.SleepTimerManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: LumoraDatabase = LumoraDatabase.getInstance(appContext)
    val settingsStore: SettingsDataStore = SettingsDataStore(appContext)
    val mediaRepository: MediaLibraryRepository = MediaLibraryRepository(appContext, database)
    val fileRepository: FileBrowserRepository = FileBrowserRepository(appContext, database)
    val audioEffects: AudioEffectsManager = AudioEffectsManager()
    val sleepTimer: SleepTimerManager = SleepTimerManager()
    val playbackController: PlaybackController = PlaybackController(
        context = appContext,
        mediaRepository = mediaRepository,
        audioEffects = audioEffects,
        sleepTimer = sleepTimer
    )
}
