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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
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
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF141129),
            MaterialTheme.colorScheme.background,
            Color(0xFF0A141D)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))

        // Radiant brand emblem
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(listOf(LumoraViolet, LumoraCyan))
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = "Lumora Logo",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Welcome to Lumora",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "One premium offline studio for videos, lossless music, PDF editing, and all your internal files.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        // Privacy reassurance pill
        Surface(
            shape = RoundedCornerShape(50),
            color = LumoraEmerald.copy(alpha = 0.12f),
            modifier = Modifier.border(1.dp, LumoraEmerald.copy(alpha = 0.35f), RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = LumoraEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "100% Offline • No account • Files never leave your phone",
                    style = MaterialTheme.typography.labelMedium,
                    color = LumoraEmerald
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Permission checklist cards
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PermissionRowCard(
                icon = Icons.Rounded.Movie,
                accent = LumoraCyan,
                title = "Videos & Photos",
                subtitle = if (permissionState.hasPartialVisualAccess && !permissionState.hasVideoAccess)
                    "Partial access granted — tap Allow to include all videos."
                else "Scan local MKV, MP4, WebM videos with resume & subtitles.",
                granted = permissionState.hasVideoAccess
            )
            PermissionRowCard(
                icon = Icons.Rounded.MusicNote,
                accent = LumoraViolet,
                title = "Music & Audio",
                subtitle = "Play FLAC, MP3, WAV, Opus with background controls & equalizer.",
                granted = permissionState.hasAudioAccess
            )
            PermissionRowCard(
                icon = Icons.Rounded.PictureAsPdf,
                accent = LumoraCoral,
                title = "All Internal Storage Files",
                subtitle = "Browse, annotate PDFs, edit text/code/JSON/CSV, and save edits directly.",
                granted = permissionState.hasAllFilesAccess
            )
            PermissionRowCard(
                icon = Icons.Rounded.Notifications,
                accent = LumoraAmber,
                title = "Playback Controls",
                subtitle = "Show lock-screen & notification media controls while playing.",
                granted = permissionState.hasNotificationPermission
            )
        }

        Spacer(Modifier.height(28.dp))

        if (!permissionState.hasVideoAccess || !permissionState.hasAudioAccess) {
            Button(
                onClick = onRequestMediaPermissions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LumoraViolet)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Allow Media & Storage Access",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (!permissionState.hasAllFilesAccess) {
            OutlinedButton(
                onClick = onRequestAllFilesAccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Grant All Files Access (PDF & Editor)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (permissionState.hasAnyMediaAccess) {
            Button(
                onClick = onContinueWithAccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (permissionState.hasAllFilesAccess) LumoraEmerald else LumoraCyan
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF061614))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (permissionState.hasAllFilesAccess) "Enter Lumora Studio" else "Continue to Library",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF061614)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(onClick = onContinueWithFilePicker) {
                Text(
                    text = "Use File Picker Instead",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenSystemSettings) {
                Text(
                    text = "App Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    granted: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) LumoraEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                contentDescription = if (granted) "Granted" else "Needed",
                tint = if (granted) LumoraEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
