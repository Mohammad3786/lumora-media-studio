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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumora.media.data.model.ThemeMode
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.ui.components.StatBadge
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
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
    onClearHistory: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(10.dp))

            // Brand hero card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, LumoraViolet.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFF261A50), Color(0xFF0E2936))))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LumoraAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Lumora Studio v1.0.0", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Offline-first video, lossless music, PDF editor & file suite. Zero tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBadge("Videos", videoCount.toString(), LumoraCyan, Modifier.weight(1f))
                        StatBadge("Music", audioCount.toString(), LumoraViolet, Modifier.weight(1f))
                        StatBadge(
                            "Storage",
                            if (permissionState.hasAllFilesAccess) "Full" else "Partial",
                            if (permissionState.hasAllFilesAccess) LumoraEmerald else LumoraAmber,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item { SettingsGroupTitle("Permissions & Privacy") }

        item {
            SettingsCard {
                SettingsActionRow(
                    icon = Icons.Rounded.Security,
                    accent = if (permissionState.hasVideoAccess && permissionState.hasAudioAccess) LumoraEmerald else LumoraAmber,
                    title = "Media Permissions",
                    subtitle = if (permissionState.hasVideoAccess && permissionState.hasAudioAccess) "Granted for videos & audio" else "Tap to allow full media scanning",
                    onClick = onRequestMediaPermissions
                )
                SettingsActionRow(
                    icon = Icons.Rounded.FolderOpen,
                    accent = if (permissionState.hasAllFilesAccess) LumoraEmerald else LumoraCoral,
                    title = "All Internal Storage Access",
                    subtitle = if (permissionState.hasAllFilesAccess) "Full PDF & file editing enabled" else "Required to browse & overwrite files",
                    onClick = onRequestAllFilesAccess
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Lock,
                    accent = LumoraViolet,
                    title = "Private Encrypted Vault",
                    subtitle = "AES-256-GCM lock with biometrics / PIN",
                    onClick = onOpenVault
                )
            }
        }

        item { SettingsGroupTitle("Appearance") }

        item {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = LumoraViolet)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                    label = { Text(mode.label.substringBefore(' ')) }
                                )
                            }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        accent = LumoraCyan,
                        title = "Wallpaper Dynamic Colors",
                        subtitle = "Adapt Material You accents to your wallpaper",
                        checked = settings.dynamicColor,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(dynamicColor = enabled) } }
                    )
                }
            }
        }

        item { SettingsGroupTitle("Playback & Audio") }

        item {
            SettingsCard {
                SettingsActionRow(
                    icon = Icons.Rounded.GraphicEq,
                    accent = LumoraAmber,
                    title = "10-Band Equalizer & Bass Boost",
                    subtitle = "Tune presets for headphones and speakers",
                    onClick = onOpenEqualizer
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.PlayCircle,
                    accent = LumoraCyan,
                    title = "Resume Playback Position",
                    subtitle = "Pick up videos right where you left off",
                    checked = settings.resumePlayback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(resumePlayback = v) } }
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.TouchApp,
                    accent = LumoraViolet,
                    title = "Player Gestures",
                    subtitle = "Swipe for seek, brightness, and volume",
                    checked = settings.gesturesEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(gesturesEnabled = v) } }
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    accent = LumoraEmerald,
                    title = "Auto Picture-in-Picture",
                    subtitle = "Shrink video when leaving the player",
                    checked = settings.autoPip,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoPip = v) } }
                )
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = LumoraCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Subtitle Size: ${settings.subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.titleSmall)
                    }
                    Slider(
                        value = settings.subtitleSizeSp,
                        onValueChange = { v -> onUpdateSettings { it.copy(subtitleSizeSp = v) } },
                        valueRange = 12f..30f
                    )
                }
            }
        }

        item { SettingsGroupTitle("PDF & File Editor") }

        item {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Contrast,
                    accent = LumoraAmber,
                    title = "PDF Dark Reading Default",
                    subtitle = "Invert white PDF pages for night reading",
                    checked = settings.pdfDarkInvert,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pdfDarkInvert = v) } }
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.Subtitles,
                    accent = LumoraCyan,
                    title = "Show Line Numbers in Editor",
                    subtitle = "Display code line gutter by default",
                    checked = settings.editorShowLineNumbers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(editorShowLineNumbers = v) } }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    accent = LumoraCoral,
                    title = "Clear Playback History",
                    subtitle = "Reset all resume positions & recent counts",
                    onClick = onClearHistory
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = LumoraCyan,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
