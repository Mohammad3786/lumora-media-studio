package com.lumora.media

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import com.lumora.media.files.FileUtils
import com.lumora.media.ui.navigation.ExternalOpenRequest
import com.lumora.media.ui.navigation.LumoraAppRoot
import com.lumora.media.ui.theme.LumoraTheme
import com.lumora.media.ui.viewmodel.FilesViewModel
import com.lumora.media.ui.viewmodel.LibraryViewModel
import com.lumora.media.ui.viewmodel.SettingsViewModel
import com.lumora.media.util.PermissionHelper

class MainActivity : FragmentActivity() {

    private lateinit var appContainer: com.lumora.media.di.AppContainer
    private val permissionState = mutableStateOf(
        com.lumora.media.util.StoragePermissionState(
            hasVideoAccess = false,
            hasPartialVisualAccess = false,
            hasAudioAccess = false,
            hasImageAccess = false,
            hasAllFilesAccess = false,
            hasNotificationPermission = true
        )
    )
    private val externalRequest = mutableStateOf<ExternalOpenRequest?>(null)
    private var isVideoScreenActive = false

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appContainer = (application as LumoraApp).container
        refreshPermissionState()
        handleViewIntent(intent)

        val libraryVm = ViewModelProvider(
            this,
            LibraryViewModel.Factory(appContainer.mediaRepository)
        )[LibraryViewModel::class.java]
        val filesVm = ViewModelProvider(
            this,
            FilesViewModel.Factory(appContainer.fileRepository)
        )[FilesViewModel::class.java]
        val settingsVm = ViewModelProvider(
            this,
            SettingsViewModel.Factory(appContainer.settingsStore)
        )[SettingsViewModel::class.java]

        setContent {
            val settings by settingsVm.settings.collectAsState()
            LumoraTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                LumoraAppRoot(
                    container = appContainer,
                    libraryVm = libraryVm,
                    filesVm = filesVm,
                    settingsVm = settingsVm,
                    permissionState = permissionState.value,
                    externalRequest = externalRequest.value,
                    onConsumeExternalRequest = { externalRequest.value = null },
                    onRequestMediaPermissions = {
                        mediaPermissionLauncher.launch(PermissionHelper.requiredMediaPermissions())
                    },
                    onRequestAllFilesAccess = {
                        runCatching {
                            startActivity(PermissionHelper.allFilesAccessIntent(this))
                        }.onFailure {
                            startActivity(PermissionHelper.appSettingsIntent(this))
                        }
                    },
                    onOpenSystemSettings = {
                        startActivity(PermissionHelper.appSettingsIntent(this))
                    },
                    onEnterPip = { enterVideoPip() },
                    onVideoScreenActiveChanged = { isVideoScreenActive = it }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionState()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoScreenActive && appContainer.playbackController.snapshot.value.isPlaying) {
            enterVideoPip()
        }
    }

    private fun enterVideoPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun refreshPermissionState() {
        permissionState.value = PermissionHelper.checkState(this)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val name = appContainer.fileRepository.resolveDisplayName(uri)
        val mime = intent.type ?: contentResolver.getType(uri) ?: FileUtils.guessMimeType(name)
        externalRequest.value = ExternalOpenRequest(uri = uri, name = name, mimeType = mime)
    }
}
