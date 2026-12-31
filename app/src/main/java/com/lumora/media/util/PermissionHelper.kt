package com.lumora.media.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

data class StoragePermissionState(
    val hasVideoAccess: Boolean,
    val hasPartialVisualAccess: Boolean,
    val hasAudioAccess: Boolean,
    val hasImageAccess: Boolean,
    val hasAllFilesAccess: Boolean,
    val hasNotificationPermission: Boolean
) {
    val hasAnyMediaAccess: Boolean
        get() = hasVideoAccess || hasPartialVisualAccess || hasAudioAccess || hasAllFilesAccess

    val hasFullAccess: Boolean
        get() = (hasVideoAccess && hasAudioAccess) && hasAllFilesAccess
}

object PermissionHelper {
    fun requiredMediaPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                Manifest.permission.POST_NOTIFICATIONS
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.POST_NOTIFICATIONS
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }

    fun checkState(context: Context): StoragePermissionState {
        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            granted(Manifest.permission.WRITE_EXTERNAL_STORAGE) &&
                granted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> StoragePermissionState(
                hasVideoAccess = granted(Manifest.permission.READ_MEDIA_VIDEO) || hasAllFiles,
                hasPartialVisualAccess = granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED),
                hasAudioAccess = granted(Manifest.permission.READ_MEDIA_AUDIO) || hasAllFiles,
                hasImageAccess = granted(Manifest.permission.READ_MEDIA_IMAGES) || hasAllFiles,
                hasAllFilesAccess = hasAllFiles,
                hasNotificationPermission = hasNotif
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> StoragePermissionState(
                hasVideoAccess = granted(Manifest.permission.READ_MEDIA_VIDEO) || hasAllFiles,
                hasPartialVisualAccess = false,
                hasAudioAccess = granted(Manifest.permission.READ_MEDIA_AUDIO) || hasAllFiles,
                hasImageAccess = granted(Manifest.permission.READ_MEDIA_IMAGES) || hasAllFiles,
                hasAllFilesAccess = hasAllFiles,
                hasNotificationPermission = hasNotif
            )
            else -> {
                val readOk = granted(Manifest.permission.READ_EXTERNAL_STORAGE) || hasAllFiles
                StoragePermissionState(
                    hasVideoAccess = readOk,
                    hasPartialVisualAccess = false,
                    hasAudioAccess = readOk,
                    hasImageAccess = readOk,
                    hasAllFilesAccess = hasAllFiles,
                    hasNotificationPermission = hasNotif
                )
            }
        }
    }

    fun allFilesAccessIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            appSettingsIntent(context)
        }
    }

    fun appSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }
}
