package com.lumora.media.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.StoragePermissionState

@Composable
fun PermissionGateScreen(
    permissionState: StoragePermissionState,
    onRequestMediaPermissions: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onContinueWithAccess: () -> Unit,
    onContinueWithFilePicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        // Minimal X-inspired monochrome mark
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Lumora",
                tint = Color.Black,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = "All your media & files.\nPure, fast, offline.",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Allow internal storage access to play videos, lossless music, annotate PDFs, and edit files directly on your device.",
            style = MaterialTheme.typography.bodyLarge,
            color = XMuted
        )

        Spacer(Modifier.height(26.dp))

        // Crisp hairline-divided X-style permission rows (no heavy boxes!)
        XHairline()
        PermissionFeedRow(
            icon = Icons.Rounded.Movie,
            title = "Videos & Folders",
            subtitle = if (permissionState.hasPartialVisualAccess && !permissionState.hasVideoAccess)
                "Partial access granted — tap Allow to include all videos."
            else "MKV, MP4, WebM with A-B repeat, subtitles & gestures.",
            granted = permissionState.hasVideoAccess
        )
        XHairline()
        PermissionFeedRow(
            icon = Icons.Rounded.MusicNote,
            title = "Music & Audio",
            subtitle = "FLAC, MP3, Opus with background play & 10-band EQ.",
            granted = permissionState.hasAudioAccess
        )
        XHairline()
        PermissionFeedRow(
            icon = Icons.Rounded.PictureAsPdf,
            title = "All Internal Storage Files",
            subtitle = "Browse, annotate PDFs, edit text/code/JSON/CSV directly.",
            granted = permissionState.hasAllFilesAccess
        )
        XHairline()
        PermissionFeedRow(
            icon = Icons.Rounded.Notifications,
            title = "Media Controls",
            subtitle = "Lock-screen & notification playback controls.",
            granted = permissionState.hasNotificationPermission
        )
        XHairline()

        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = XGreen, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "100% offline. No account. Files never leave your phone.",
                style = MaterialTheme.typography.labelMedium,
                color = XMuted
            )
        }

        Spacer(Modifier.height(28.dp))

        if (!permissionState.hasVideoAccess || !permissionState.hasAudioAccess) {
            Button(
                onClick = onRequestMediaPermissions,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Text(
                    text = "Allow storage access",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (!permissionState.hasAllFilesAccess) {
            OutlinedButton(
                onClick = onRequestAllFilesAccess,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2F3336))
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = XBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Grant all files access",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (permissionState.hasAnyMediaAccess) {
            Button(
                onClick = onContinueWithAccess,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = XBlue, contentColor = Color.White)
            ) {
                Text(
                    text = if (permissionState.hasAllFilesAccess) "Open Lumora" else "Continue to library",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(onClick = onContinueWithFilePicker) {
                Text("Use file picker", style = MaterialTheme.typography.labelLarge, color = XBlue)
            }
            TextButton(onClick = onOpenSystemSettings) {
                Text("App settings", style = MaterialTheme.typography.labelLarge, color = XMuted)
            }
        }
    }
}

@Composable
private fun PermissionFeedRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) XGreen else Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = XMuted
            )
        }
        Spacer(Modifier.width(10.dp))
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = XGreen, modifier = Modifier.size(20.dp))
        } else {
            Text("Required", style = MaterialTheme.typography.labelSmall, color = XBlue)
        }
    }
}
