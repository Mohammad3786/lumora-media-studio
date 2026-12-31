package com.lumora.media.ui.screens.musicplayer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.model.RepeatModeOption
import com.lumora.media.media.PlaybackController
import com.lumora.media.media.SleepTimerManager
import com.lumora.media.ui.components.EqualizerBarsIndicator
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGold
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils

@Composable
fun NowPlayingScreen(
    playbackController: PlaybackController,
    sleepTimer: SleepTimerManager,
    favorites: List<MediaItemEntity>,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onOpenEqualizer: () -> Unit,
    onBack: () -> Unit
) {
    val snapshot by playbackController.snapshot.collectAsState()
    val queue by playbackController.queue.collectAsState()
    val timerState by sleepTimer.state.collectAsState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPos by remember { mutableLongStateOf(0L) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    val currentItem = queue.getOrNull(snapshot.currentIndex)
    val isFav = currentItem != null && favorites.any { it.id == currentItem.id }
    val artScale by animateFloatAsState(targetValue = if (snapshot.isPlaying) 1.0f else 0.94f, label = "artScale")
    val speedLabel = FormatUtils.formatSpeed(snapshot.playbackSpeed).uppercase().replace(".0X", "X")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal X-style top header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM LIBRARY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = XMuted
                    )
                    if (timerState.active) {
                        val timerLabel = if (timerState.stopAfterCurrentTrack) "Sleep: end of track"
                        else "Sleep: ${FormatUtils.formatDuration(timerState.remainingSeconds * 1000L)}"
                        Text(timerLabel, style = MaterialTheme.typography.labelSmall, color = XGold)
                    }
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = Color.White)
                }
            }

            Spacer(Modifier.weight(0.5f))

            // Pure black studio artwork frame
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
                    .scale(artScale)
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.8.dp, Color(0xFF2F3336), RoundedCornerShape(18.dp))
            ) {
                MediaArtwork(
                    uri = snapshot.artworkUri,
                    isVideo = snapshot.isVideo,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(24.dp))

            // Title + artist + X-Heart favorite
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.title.ifBlank { "No track selected" },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = snapshot.subtitle.ifBlank { "Lumora Audio" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = XMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { currentItem?.let(onToggleFavorite) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) XHeart else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Circular quick-tools row (matches pro Video Player language!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AudioToolCircle(Icons.Rounded.Equalizer, "Equalizer", false, onOpenEqualizer)
                AudioToolCircle(Icons.Rounded.Bedtime, "Sleep", timerState.active, { showSleepDialog = true })
                AudioToolCircle(Icons.Rounded.Repeat, "AB Loop", snapshot.abLoopStartMs != null, { playbackController.cycleAbRepeat() })
                AudioToolCircle(Icons.Rounded.Speed, speedLabel, kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f, { showSpeedDialog = true })
                AudioToolCircle(
                    if (snapshot.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    if (snapshot.isMuted) "Unmute" else "Mute",
                    snapshot.isMuted,
                    { playbackController.toggleMute() }
                )
                AudioToolCircle(Icons.AutoMirrored.Rounded.QueueMusic, "Queue (${queue.size})", false, { showQueue = true })
            }

            Spacer(Modifier.weight(0.5f))

            // Thin crisp white timeline with monospace timestamps
            val displayPos = if (isScrubbing) scrubPos else snapshot.positionMs
            val dur = snapshot.durationMs.coerceAtLeast(1L)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    FormatUtils.formatDuration(displayPos),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White,
                    modifier = Modifier.width(46.dp)
                )
                Slider(
                    value = (displayPos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { isScrubbing = true; scrubPos = (it * dur).toLong() },
                    onValueChangeFinished = { playbackController.seekTo(scrubPos); isScrubbing = false },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color(0xFF2F3336)
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
                Text(
                    FormatUtils.formatDuration(snapshot.durationMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = XMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(46.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Symmetric outlined-circle transport row matching Video Player
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { playbackController.toggleShuffle() }) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (snapshot.shuffleEnabled) XBlue else XMuted
                    )
                }
                IconButton(onClick = { playbackController.skipPrevious() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(36.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { playbackController.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
                    )
                }
                IconButton(onClick = { playbackController.skipNext() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { playbackController.cycleRepeatMode() }) {
                    Icon(
                        imageVector = if (snapshot.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (snapshot.repeatMode != RepeatModeOption.OFF) XBlue else XMuted
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = ObsidianCard) {
            Text(
                text = "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                itemsIndexed(queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                    val current = idx == snapshot.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playbackController.skipToQueueIndex(idx); showQueue = false }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (current) {
                            EqualizerBarsIndicator(isPlaying = snapshot.isPlaying, color = XBlue)
                            Spacer(Modifier.width(12.dp))
                        } else {
                            Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = XMuted, modifier = Modifier.width(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (current) XBlue else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(item.artist, style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1)
                        }
                        Text(FormatUtils.formatDuration(item.duration), style = MaterialTheme.typography.labelSmall, color = XMuted)
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Sleep Timer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 15, 30, 45, 60).forEach { mins ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                sleepTimer.startMinutes(mins); showSleepDialog = false
                            },
                            color = Color(0xFF202327)
                        ) {
                            Text("$mins minutes", modifier = Modifier.padding(14.dp), color = Color.White)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            sleepTimer.setStopAfterCurrentTrack(true); showSleepDialog = false
                        },
                        color = Color(0xFF202327)
                    ) {
                        Text("Stop after current track", modifier = Modifier.padding(14.dp), color = Color.White)
                    }
                }
            },
            confirmButton = {
                if (timerState.active) TextButton(onClick = { sleepTimer.cancel(); showSleepDialog = false }) { Text("Cancel Timer", color = XHeart) }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = XBlue) }
            }
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Playback Speed", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { spd ->
                                val sel = kotlin.math.abs(snapshot.playbackSpeed - spd) < 0.01f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color.White else Color(0xFF202327))
                                        .clickable { playbackController.setSpeed(spd); showSpeedDialog = false }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(FormatUtils.formatSpeed(spd), color = if (sel) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close", color = XBlue) } }
        )
    }
}

@Composable
private fun AudioToolCircle(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(60.dp).clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) XBlue.copy(alpha = 0.22f) else Color(0xFF16181C))
                .border(
                    width = if (active) 1.2.dp else 0.6.dp,
                    color = if (active) XBlue else Color(0xFF2F3336),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (active) XBlue else Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (active) XBlue else XMuted, maxLines = 1)
    }
}
