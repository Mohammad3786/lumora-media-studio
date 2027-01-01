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
    private val sharedDownloadUrl = mutableStateOf<String?>(null)
    private var isVideoScreenActive = false
    private var autoPipEnabled = true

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
        handleIncomingIntent(intent)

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
            autoPipEnabled = settings.autoPip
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
                    sharedDownloadUrl = sharedDownloadUrl.value,
                    onConsumeExternalRequest = { externalRequest.value = null },
                    onConsumeSharedUrl = { sharedDownloadUrl.value = null },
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
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (autoPipEnabled && isVideoScreenActive && appContainer.playbackController.snapshot.value.isPlaying) {
            enterVideoPip()
        }
    }

    private fun enterVideoPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val snap = appContainer.playbackController.snapshot.value
                val ratio = if (snap.videoWidth > 0 && snap.videoHeight > 0) {
                    val raw = snap.videoWidth.toFloat() / snap.videoHeight.toFloat()
                    when {
                        raw > 2.3f -> Rational(23, 10)
                        raw < 0.45f -> Rational(9, 20)
                        else -> Rational(snap.videoWidth, snap.videoHeight)
                    }
                } else {
                    Rational(16, 9)
                }
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(ratio)
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun refreshPermissionState() {
        permissionState.value = PermissionHelper.checkState(this)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        // Handle shared URLs sent from browser/other apps directly into Link Downloader
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim() ?: return
            val urlRegex = Regex("https?://\\S+")
            val found = urlRegex.find(sharedText)?.value
            if (found != null) {
                sharedDownloadUrl.value = found
            }
            return
        }
        if (intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val name = runCatching { appContainer.fileRepository.resolveDisplayName(uri) }.getOrDefault("File")
        val mime = intent.type ?: runCatching { contentResolver.getType(uri) }.getOrNull() ?: FileUtils.guessMimeType(name)
        externalRequest.value = ExternalOpenRequest(uri = uri, name = name, mimeType = mime)
    }
}
