package com.lumora.media.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumora.media.data.model.ThemeMode
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.ui.components.StatBadge
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.StoragePermissionState

@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissionState: StoragePermissionState,
    videoCount: Int,
    audioCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onRequestMediaPermissions: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenPlaylists: () -> Unit = {},
    onClearHistory: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(14.dp))

                // Sleek X-style monochrome profile/studio header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayCircle, null, tint = Color.Black, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Lumora Studio", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            Spacer(Modifier.width(5.dp))
                            Icon(Icons.Rounded.Verified, null, tint = XBlue, modifier = Modifier.size(18.dp))
                        }
                        Text("v3.0.0 · 100% offline · zero tracking", style = MaterialTheme.typography.bodySmall, color = XMuted)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBadge("Videos", videoCount.toString(), MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                    StatBadge("Music", audioCount.toString(), MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                    StatBadge(
                        "Storage",
                        if (permissionState.hasAllFilesAccess) "Full" else "Partial",
                        if (permissionState.hasAllFilesAccess) XGreen else XBlue,
                        Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            XHairline()
        }

        item { SettingsSectionTitle("Permissions & Privacy") }
        item {
            SettingsActionRow(
                icon = Icons.Rounded.Security,
                title = "Media permissions",
                subtitle = if (permissionState.hasVideoAccess && permissionState.hasAudioAccess) "Granted for videos & audio" else "Tap to allow full media scan",
                trailingColor = if (permissionState.hasVideoAccess && permissionState.hasAudioAccess) XGreen else XMuted,
                onClick = onRequestMediaPermissions
            )
            XHairline()
            SettingsActionRow(
                icon = Icons.Rounded.FolderOpen,
                title = "All internal storage access",
                subtitle = if (permissionState.hasAllFilesAccess) "Full PDF & file editing enabled" else "Required to browse & overwrite files",
                trailingColor = if (permissionState.hasAllFilesAccess) XGreen else XHeart,
                onClick = onRequestAllFilesAccess
            )
            XHairline()
            SettingsActionRow(
                icon = Icons.Rounded.Lock,
                title = "Private vault",
                subtitle = "AES-256-GCM lock with biometrics or PIN",
                onClick = onOpenVault
            )
            XHairline()
        }

        item { SettingsSectionTitle("Display & Theme") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else Color(0xFF16181C))
                                    .border(0.6.dp, if (selected) Color.White else Color(0xFF2F3336), CircleShape)
                                    .clickable { onUpdateSettings { it.copy(themeMode = mode) } }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    mode.label.substringBefore(' '),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.Black else Color.White
                                )
                            }
                        }
                    }
                }
            }
            XHairline()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Dynamic wallpaper colors",
                    subtitle = "Use Material You colors on Android 12+",
                    checked = settings.dynamicColor,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(dynamicColor = enabled) } }
                )
                XHairline()
            }
        }

        item { SettingsSectionTitle("Playback & Audio") }
        item {
            SettingsActionRow(
                icon = Icons.Rounded.PlayCircle,
                title = "Playlists & favorites",
                subtitle = "Manage custom video & music playlists",
                onClick = onOpenPlaylists
            )
            XHairline()
            SettingsActionRow(
                icon = Icons.Rounded.GraphicEq,
                title = "10-band equalizer & bass boost",
                subtitle = "Configure audio presets & hardware EQ",
                onClick = onOpenEqualizer
            )
            XHairline()
            SettingsSwitchRow(
                icon = Icons.Rounded.PlayCircle,
                title = "Resume playback position",
                subtitle = "Continue videos right where you paused",
                checked = settings.resumePlayback,
                onCheckedChange = { v -> onUpdateSettings { it.copy(resumePlayback = v) } }
            )
            XHairline()
            SettingsSwitchRow(
                icon = Icons.Rounded.TouchApp,
                title = "Player gestures",
                subtitle = "Swipe for seek, brightness, and volume",
                checked = settings.gesturesEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(gesturesEnabled = v) } }
            )
            XHairline()
            SettingsSwitchRow(
                icon = Icons.Rounded.PictureInPictureAlt,
                title = "Auto Picture-in-Picture",
                subtitle = "Minimize video when leaving the player",
                checked = settings.autoPip,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoPip = v) } }
            )
            XHairline()
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Subtitles, null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Subtitle size · ${settings.subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Slider(
                    value = settings.subtitleSizeSp,
                    onValueChange = { v -> onUpdateSettings { it.copy(subtitleSizeSp = v) } },
                    valueRange = 12f..30f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = XBlue)
                )
            }
            XHairline()
        }

        item { SettingsSectionTitle("PDF & File Editor") }
        item {
            SettingsSwitchRow(
                icon = Icons.Rounded.Contrast,
                title = "PDF dark reading default",
                subtitle = "Invert white pages for night reading",
                checked = settings.pdfDarkInvert,
                onCheckedChange = { v -> onUpdateSettings { it.copy(pdfDarkInvert = v) } }
            )
            XHairline()
            SettingsSwitchRow(
                icon = Icons.Rounded.Subtitles,
                title = "Line numbers in editor",
                subtitle = "Display code line gutter by default",
                checked = settings.editorShowLineNumbers,
                onCheckedChange = { v -> onUpdateSettings { it.copy(editorShowLineNumbers = v) } }
            )
            XHairline()
            SettingsActionRow(
                icon = Icons.Rounded.DeleteSweep,
                title = "Clear playback history",
                subtitle = "Reset all resume positions & recent counts",
                trailingColor = XHeart,
                onClick = onClearHistory
            )
            XHairline()
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = XMuted,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingColor: Color = XMuted,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = XMuted)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = trailingColor, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = XMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = XBlue)
        )
    }
}
