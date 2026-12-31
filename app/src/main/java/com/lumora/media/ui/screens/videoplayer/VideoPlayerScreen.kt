package com.lumora.media.ui.screens.videoplayer

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.lumora.media.data.model.VideoAspectMode
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.media.PlaybackController
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    playbackController: PlaybackController,
    settings: UserSettings,
    onEnterPip: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current

    val controller by playbackController.controllerFlow.collectAsState()
    val snapshot by playbackController.snapshot.collectAsState()
    val audioTracks by playbackController.audioTracks.collectAsState()
    val subtitleTracks by playbackController.subtitleTracks.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIcon by remember { mutableStateOf(Icons.Rounded.VolumeUp) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableLongStateOf(0L) }
    var brightness by remember { mutableFloatStateOf(0.5f) }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            playbackController.addExternalSubtitle(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Subtitle")
            hudText = "Subtitle loaded"
        }
    }

    // Hide system bars for cinematic fullscreen video experience
    DisposableEffect(Unit) {
        val window = activity?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Auto-hide controls & HUD
    LaunchedEffect(controlsVisible, snapshot.isPlaying, isLocked) {
        if (controlsVisible && snapshot.isPlaying && !isLocked) {
            delay(4000L)
            controlsVisible = false
        }
    }
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1300L)
            hudText = null
        }
    }

    val resizeMode = when (aspectMode) {
        VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Media3 PlayerView surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.resizeMode = resizeMode
                    subtitleView?.apply {
                        setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.subtitleSizeSp)
                        setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.argb((settings.subtitleBgOpacity * 255).toInt(), 0, 0, 0),
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                    }
                }
            },
            update = { playerView ->
                if (playerView.player !== controller) {
                    playerView.player = controller
                }
                playerView.resizeMode = resizeMode
                playerView.subtitleView?.setFixedTextSize(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    settings.subtitleSizeSp
                )
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture layer (tap, double-tap ±10s, horizontal seek, vertical brightness/volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, settings.gesturesEnabled, settings.doubleTapSeekSeconds) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (!isLocked) {
                                val deltaMs = settings.doubleTapSeekSeconds * 1000L
                                if (offset.x < size.width / 2f) {
                                    playbackController.seekBy(-deltaMs)
                                    hudIcon = Icons.Rounded.Replay10
                                    hudText = "-${settings.doubleTapSeekSeconds}s"
                                } else {
                                    playbackController.seekBy(deltaMs)
                                    hudIcon = Icons.Rounded.Forward10
                                    hudText = "+${settings.doubleTapSeekSeconds}s"
                                }
                            }
                        }
                    )
                }
                .pointerInput(isLocked, settings.gesturesEnabled) {
                    if (!isLocked && settings.gesturesEnabled) {
                        var accumSeek = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumSeek = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                accumSeek += dragAmount
                                val deltaSec = (accumSeek / 18f).toInt()
                                if (deltaSec != 0) {
                                    hudIcon = if (deltaSec > 0) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
                                    hudText = "Seek ${if (deltaSec > 0) "+" else ""}${deltaSec}s"
                                }
                            },
                            onDragEnd = {
                                val deltaMs = (accumSeek / 18f).toLong() * 1000L
                                if (deltaMs != 0L) playbackController.seekBy(deltaMs)
                                accumSeek = 0f
                            }
                        )
                    }
                }
                .pointerInput(isLocked, settings.gesturesEnabled) {
                    if (!isLocked && settings.gesturesEnabled) {
                        detectVerticalDragGestures { change, dragAmount ->
                            val isLeft = change.position.x < size.width / 2f
                            if (isLeft) {
                                val nextB = (brightness - dragAmount / 600f).coerceIn(0.05f, 1f)
                                brightness = nextB
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = nextB
                                    win.attributes = lp
                                }
                                hudIcon = Icons.Rounded.BrightnessMedium
                                hudText = "Brightness ${(nextB * 100).toInt()}%"
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (dragAmount < -18f) 1 else if (dragAmount > 18f) -1 else 0
                                if (step != 0) {
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    hudIcon = Icons.Rounded.VolumeUp
                                    hudText = "Volume ${(nextVol * 100 / maxVol)}%"
                                }
                            }
                        }
                    }
                }
        )

        // Error overlay
        if (snapshot.errorMessage != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            ) {
                Text(
                    text = snapshot.errorMessage!!,
                    color = Color(0xFFFF8A9B),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Gesture HUD badge
        AnimatedVisibility(
            visible = hudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(hudIcon, contentDescription = null, tint = LumoraCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = hudText ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clickable { isLocked = false }
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Unlock controls",
                            tint = LumoraCyan,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)))
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = snapshot.title.ifBlank { "Video Player" },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showTracksDialog = true }) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitles and Audio", tint = Color.White)
                        }
                        IconButton(onClick = { showSpeedDialog = true }) {
                            Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", tint = Color.White)
                        }
                        IconButton(onClick = onEnterPip) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                        }
                    }

                    // Center transport controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { playbackController.skipPrevious() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        IconButton(
                            onClick = { playbackController.seekBy(-settings.doubleTapSeekSeconds * 1000L) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(LumoraViolet.copy(alpha = 0.92f))
                                .clickable { playbackController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        IconButton(
                            onClick = { playbackController.seekBy(settings.doubleTapSeekSeconds * 1000L) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        IconButton(
                            onClick = { playbackController.skipNext() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }

                    // Bottom bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val displayPos = if (isScrubbing) scrubPosition else snapshot.positionMs
                        val dur = snapshot.durationMs.coerceAtLeast(1L)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = FormatUtils.formatDuration(displayPos),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            Slider(
                                value = (displayPos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                                onValueChange = {
                                    isScrubbing = true
                                    scrubPosition = (it * dur).toLong()
                                },
                                onValueChangeFinished = {
                                    playbackController.seekTo(scrubPosition)
                                    isScrubbing = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = LumoraCyan,
                                    activeTrackColor = LumoraCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                            )
                            Text(
                                text = FormatUtils.formatDuration(snapshot.durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlayerChipButton(
                                    icon = Icons.Rounded.LockOpen,
                                    label = "Lock",
                                    onClick = { isLocked = true }
                                )
                                PlayerChipButton(
                                    icon = Icons.Rounded.Speed,
                                    label = FormatUtils.formatSpeed(snapshot.playbackSpeed),
                                    onClick = { showSpeedDialog = true }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlayerChipButton(
                                    icon = Icons.Rounded.AspectRatio,
                                    label = aspectMode.label,
                                    onClick = {
                                        aspectMode = when (aspectMode) {
                                            VideoAspectMode.FIT -> VideoAspectMode.FILL
                                            VideoAspectMode.FILL -> VideoAspectMode.ZOOM
                                            VideoAspectMode.ZOOM -> VideoAspectMode.FIT
                                        }
                                        hudText = "Aspect: ${aspectMode.label}"
                                    }
                                )
                                PlayerChipButton(
                                    icon = Icons.Rounded.ScreenRotation,
                                    label = "Rotate",
                                    onClick = {
                                        val isLand = activity?.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        activity?.requestedOrientation = if (isLand) {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    speeds.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { spd ->
                                val selected = kotlin.math.abs(snapshot.playbackSpeed - spd) < 0.01f
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            playbackController.setSpeed(spd)
                                            showSpeedDialog = false
                                        },
                                    color = if (selected) LumoraViolet else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = FormatUtils.formatSpeed(spd),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTracksDialog) {
        AlertDialog(
            onDismissRequest = { showTracksDialog = false },
            title = { Text("Audio & Subtitles") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    item {
                        Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = LumoraCyan)
                    }
                    if (audioTracks.isEmpty()) {
                        item { Text("Default embedded audio", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(audioTracks) { tr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (tr.selected) LumoraViolet.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable { playbackController.selectTrack(tr) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${tr.label} (${tr.language})", modifier = Modifier.weight(1f))
                                if (tr.selected) Text("✓", color = LumoraCyan)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Subtitles", style = MaterialTheme.typography.titleSmall, color = LumoraCyan)
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    playbackController.selectTrack(null)
                                    showTracksDialog = false
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Off / Disable Subtitles")
                        }
                    }
                    items(subtitleTracks) { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (tr.selected) LumoraViolet.copy(alpha = 0.25f) else Color.Transparent)
                                .clickable { playbackController.selectTrack(tr); showTracksDialog = false }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${tr.label} (${tr.language})", modifier = Modifier.weight(1f))
                            if (tr.selected) Text("✓", color = LumoraCyan)
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                showTracksDialog = false
                                subtitlePicker.launch(arrayOf("*/*"))
                            }
                        ) {
                            Text("+ Load External SRT / VTT / ASS")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTracksDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun PlayerChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}
