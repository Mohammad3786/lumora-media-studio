package com.lumora.media.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumora.media.data.model.EqualizerPresets
import com.lumora.media.media.AudioEffectsManager
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet

@Composable
fun EqualizerSheet(
    audioEffects: AudioEffectsManager,
    onDismiss: () -> Unit
) {
    val eq by audioEffects.state.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("10-Band Equalizer", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        if (eq.hardwareAttached) "Connected to active audio engine" else "Preset ready — starts with playback",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumoraCyan
                    )
                }
                Switch(checked = eq.enabled, onCheckedChange = { audioEffects.setEnabled(it) })
            }

            Spacer(Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(EqualizerPresets.ALL, key = { it.id }) { preset ->
                    val selected = eq.presetId == preset.id
                    FilterChip(
                        selected = selected,
                        onClick = { audioEffects.applyPreset(preset.id) },
                        label = { Text(preset.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LumoraViolet,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text("Bass Boost: ${(eq.bassBoost * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = LumoraAmber)
            Slider(
                value = eq.bassBoost,
                onValueChange = { audioEffects.setBassBoost(it) },
                enabled = eq.enabled,
                colors = SliderDefaults.colors(thumbColor = LumoraAmber, activeTrackColor = LumoraAmber)
            )

            Spacer(Modifier.height(8.dp))

            eq.bandLevelsDb.forEachIndexed { idx, db ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eq.bandFrequencies.getOrElse(idx) { "${idx + 1}" },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(34.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = db,
                        onValueChange = { audioEffects.setBandLevel(idx, it) },
                        valueRange = eq.minDb..eq.maxDb,
                        enabled = eq.enabled,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = LumoraCyan, activeTrackColor = LumoraViolet)
                    )
                    Text(
                        text = "${if (db >= 0) "+" else ""}${db.toInt()}dB",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(42.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
