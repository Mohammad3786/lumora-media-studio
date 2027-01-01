package com.lumora.media.ui.screens.videoplayer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.view.LayoutInflater
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.lumora.media.R
import com.lumora.media.data.model.RepeatModeOption
import com.lumora.media.data.model.VideoAspectMode
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.files.FileUtils
import com.lumora.media.media.PlaybackController
import com.lumora.media.media.SleepTimerManager
import com.lumora.media.ui.components.EqualizerBarsIndicator
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGold
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VideoPlayerScreen(
    playbackController: PlaybackController,
    settings: UserSettings,
    sleepTimer: SleepTimerManager? = null,
    onEnterPip: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current

    val controller by playbackController.controllerFlow.collectAsState()
    val snapshot by playbackController.snapshot.collectAsState()
    val queue by playbackController.queue.collectAsState()
    val audioTracks by playbackController.audioTracks.collectAsState()
    val subtitleTracks by playbackController.subtitleTracks.collectAsState()
    val timerState = sleepTimer?.state?.collectAsState()?.value

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var nightMode by remember { mutableStateOf(false) }
    var nightDimAlpha by remember { mutableFloatStateOf(0.4f) }
    var mirrored by remember { mutableStateOf(false) }
    var audioOnlyMode by remember { mutableStateOf(false) }
    var isLandscapeLocked by remember { mutableStateOf(false) }
    var pinchZoomEnabled by remember { mutableStateOf(false) }
    var videoScale by remember { mutableFloatStateOf(1f) }
    var videoPan by remember { mutableStateOf(Offset.Zero) }
    var subSizeSp by remember { mutableFloatStateOf(settings.subtitleSizeSp) }
    var subBgOpacity by remember { mutableFloatStateOf(settings.subtitleBgOpacity) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIcon by remember { mutableStateOf(Icons.AutoMirrored.Rounded.VolumeUp) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableLongStateOf(0L) }
    var brightness by remember { mutableFloatStateOf(0.55f) }

    // Live clock & battery readout matching reference screenshot
    var clockText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableStateOf(100) }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("h:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            val bIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val sc = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (lvl >= 0 && sc > 0) batteryPct = (lvl * 100) / sc
            delay(15_000L)
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            playbackController.addExternalSubtitle(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Subtitle")
            hudIcon = Icons.Rounded.Subtitles
            hudText = "Subtitle loaded"
        }
    }

    fun captureSnapshot() {
        val pv = playerViewRef
        val tex = pv?.videoSurfaceView as? TextureView
        val bmp = runCatching { tex?.bitmap }.getOrNull()
        if (bmp == null) {
            hudIcon = Icons.Rounded.CameraAlt
            hudText = "Wait for video frame to capture"
            return
        }
        runCatching {
            val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lumora").apply { mkdirs() }
            val safeDir = if (outDir.canWrite()) outDir else File(context.cacheDir, "snapshots").apply { mkdirs() }
            val outFile = File(safeDir, "frame_${System.currentTimeMillis()}.png")
            outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            hudIcon = Icons.Rounded.CameraAlt
            hudText = "Snapshot saved to Pictures/Lumora"
        }.onFailure {
            hudIcon = Icons.Rounded.CameraAlt
            hudText = "Snapshot failed: ${it.message}"
        }
    }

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

    LaunchedEffect(controlsVisible, snapshot.isPlaying, isLocked, showMoreMenu) {
        if (controlsVisible && snapshot.isPlaying && !isLocked && !showMoreMenu) {
            delay(4500L)
            controlsVisible = false
        }
    }
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1700L)
            hudText = null
        }
    }

    val resizeMode = when (aspectMode) {
        VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // TextureView-backed PlayerView (fixes black screens, Mirror Flip, Pinch-Zoom & PNG snapshots!)
        if (!audioOnlyMode) {
            AndroidView(
                factory = { ctx ->
                    val pv = LayoutInflater.from(ctx).inflate(R.layout.lumora_player_view, null) as PlayerView
                    pv.useController = false
                    pv.resizeMode = resizeMode
                    pv.subtitleView?.apply {
                        setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, subSizeSp)
                        setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.argb((subBgOpacity * 255).toInt(), 0, 0, 0),
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                    }
                    playerViewRef = pv
                    pv
                },
                update = { pv ->
                    if (pv.player !== controller) pv.player = controller
                    pv.resizeMode = resizeMode
                    pv.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, subSizeSp)
                    pv.subtitleView?.setStyle(
                        CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.argb((subBgOpacity * 255).toInt(), 0, 0, 0),
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            android.graphics.Color.BLACK,
                            null
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = (if (mirrored) -1f else 1f) * videoScale,
                        scaleY = videoScale,
                        translationX = videoPan.x,
                        translationY = videoPan.y
                    )
            )
        } else {
            // Sleek Audio-Only mode overlay
            Column(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                EqualizerBarsIndicator(isPlaying = snapshot.isPlaying, color = XBlue, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(14.dp))
                Text("Audio-Only Mode", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(snapshot.title, style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = { audioOnlyMode = false }) {
                    Text("Show video", color = XBlue, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Adjustable Night Mode warm dimmer overlay
        if (nightMode) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1F1000).copy(alpha = nightDimAlpha)))
        }

        // Gesture Layer: Pinch-Zoom mode OR Seek/Brightness/Volume gestures
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, pinchZoomEnabled) {
                    if (!isLocked && pinchZoomEnabled) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val next = (videoScale * zoom).coerceIn(1f, 4f)
                            videoScale = next
                            videoPan = if (next > 1.02f) videoPan + pan else Offset.Zero
                            hudIcon = Icons.Rounded.ZoomIn
                            hudText = "Zoom ${String.format(Locale.US, "%.1fx", next)}"
                        }
                    }
                }
                .pointerInput(isLocked, settings.gesturesEnabled, settings.doubleTapSeekSeconds, pinchZoomEnabled) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (!isLocked) {
                                if (pinchZoomEnabled && videoScale > 1.05f) {
                                    videoScale = 1f
                                    videoPan = Offset.Zero
                                    hudText = "Zoom reset"
                                } else {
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
                        }
                    )
                }
                .pointerInput(isLocked, settings.gesturesEnabled, pinchZoomEnabled) {
                    if (!isLocked && settings.gesturesEnabled && !pinchZoomEnabled) {
                        var accumSeek = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumSeek = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                accumSeek += dragAmount
                                val deltaSec = (accumSeek / 18f).toInt()
                                if (deltaSec != 0) {
                                    hudIcon = if (deltaSec > 0) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
                                    hudText = "${if (deltaSec > 0) "+" else ""}${deltaSec}s"
                                }
                            },
                            onDragCancel = { accumSeek = 0f },
                            onDragEnd = {
                                val deltaMs = (accumSeek / 18f).toLong() * 1000L
                                if (deltaMs != 0L) playbackController.seekBy(deltaMs)
                                accumSeek = 0f
                            }
                        )
                    }
                }
                .pointerInput(isLocked, settings.gesturesEnabled, pinchZoomEnabled) {
                    if (!isLocked && settings.gesturesEnabled && !pinchZoomEnabled) {
                        var accumVol = 0f
                        detectVerticalDragGestures(
                            onDragStart = { accumVol = 0f },
                            onDragCancel = { accumVol = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                val isLeft = change.position.x < size.width / 2f
                                if (isLeft) {
                                    val nextB = (brightness - dragAmount / (size.height.coerceAtLeast(400) * 0.65f)).coerceIn(0.05f, 1f)
                                    brightness = nextB
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = nextB
                                        win.attributes = lp
                                    }
                                    hudIcon = Icons.Rounded.BrightnessMedium
                                    hudText = "Brightness ${(nextB * 100).toInt()}%"
                                } else {
                                    accumVol += dragAmount
                                    val threshold = 36f
                                    if (kotlin.math.abs(accumVol) >= threshold) {
                                        val steps = (-accumVol / threshold).toInt()
                                        accumVol += steps * threshold
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        val nextVol = (curVol + steps).coerceIn(0, maxVol)
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                        hudIcon = Icons.AutoMirrored.Rounded.VolumeUp
                                        hudText = "Volume ${(nextVol * 100 / maxVol)}%"
                                    }
                                }
                            }
                        )
                    }
                }
        )

        // Actionable Error Card (Retry, Disable Audio, Open With External Player!)
        if (snapshot.errorMessage != null) {
            Surface(
                color = Color(0xF216181C),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .border(0.8.dp, Color(0xFF2F3336), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(snapshot.errorMessage!!, color = Color(0xFFFF8A9B), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { playbackController.retryFromStart() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val u = snapshot.uriString
                                if (u.isNotBlank()) FileUtils.openWithExternalApp(context, Uri.parse(u), "video/*")
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp), tint = XBlue)
                            Spacer(Modifier.width(4.dp))
                            Text("External", color = Color.White)
                        }
                    }
                    TextButton(onClick = {
                        playbackController.setAudioTrackEnabled(false)
                        playbackController.retryFromStart()
                    }) {
                        Text("Retry video without audio track", color = XMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Gesture / Action Feedback HUD Pill
        AnimatedVisibility(
            visible = hudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.8f),
                shape = CircleShape,
                modifier = Modifier.border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            ) {
                Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(hudIcon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(hudText ?: "", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // Pro Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable {
                                isLocked = false
                                hudIcon = Icons.Rounded.LockOpen
                                hudText = "Controls unlocked"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, "Unlock", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            } else {
                val speedLabel = FormatUtils.formatSpeed(snapshot.playbackSpeed).uppercase().replace(".0X", "X")

                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    // ── TOP SECTION ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                            .statusBarsPadding()
                            .padding(bottom = 18.dp)
                    ) {
                        // Mini live status strip (clock & battery just like reference photo!)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(clockText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.8f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (timerState?.active == true) {
                                    Text(
                                        if (timerState.stopAfterCurrentTrack) "Sleep: End · " else "Sleep: ${FormatUtils.formatDuration(timerState.remainingSeconds * 1000L)} · ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = XGold
                                    )
                                }
                                Icon(Icons.Rounded.BatteryChargingFull, null, tint = if (batteryPct <= 20) XHeart else XGreen, modifier = Modifier.size(14.dp))
                                Text("$batteryPct%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.8f))
                            }
                        }

                        // Header bar: Back + filename + Cast / HD / CC / Queue / More
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                text = snapshot.title.ifBlank { "Video" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            IconButton(onClick = { hudIcon = Icons.Rounded.Cast; hudText = "Cast needs a receiver on the same Wi-Fi" }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Cast, "Cast", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            IconButton(onClick = {
                                val res = FormatUtils.formatResolution(snapshot.videoWidth, snapshot.videoHeight)
                                hudIcon = Icons.Rounded.Hd
                                hudText = "Decoder: Fallback Auto${if (res.isNotEmpty()) " • $res" else ""}"
                            }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Hd, "Quality", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            IconButton(onClick = { showTracksDialog = true }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.ClosedCaption, "Subtitles", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            Box {
                                IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(38.dp)) {
                                    Icon(Icons.Rounded.MoreVert, "More", tint = Color.White, modifier = Modifier.size(21.dp))
                                }
                                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }, containerColor = ObsidianCard) {
                                    DropdownMenuItem(text = { Text("Capture Snapshot") }, leadingIcon = { Icon(Icons.Rounded.CameraAlt, null) }, onClick = { showMoreMenu = false; captureSnapshot() })
                                    DropdownMenuItem(text = { Text("Subtitles & Audio") }, leadingIcon = { Icon(Icons.Rounded.Subtitles, null) }, onClick = { showMoreMenu = false; showTracksDialog = true })
                                    DropdownMenuItem(text = { Text("Equalizer") }, leadingIcon = { Icon(Icons.Rounded.Equalizer, null) }, onClick = { showMoreMenu = false; onOpenEqualizer() })
                                    DropdownMenuItem(text = { Text("Sleep Timer") }, leadingIcon = { Icon(Icons.Rounded.Bedtime, null) }, onClick = { showMoreMenu = false; showSleepDialog = true })
                                    DropdownMenuItem(text = { Text("Open in External Player") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) }, onClick = {
                                        showMoreMenu = false
                                        if (snapshot.uriString.isNotBlank()) FileUtils.openWithExternalApp(context, Uri.parse(snapshot.uriString), "video/*")
                                    })
                                    DropdownMenuItem(text = { Text("Video Info") }, leadingIcon = { Icon(Icons.Rounded.Info, null) }, onClick = { showMoreMenu = false; showInfoDialog = true })
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Expanded Scrollable Circular Quick-Tools Row (13 pro controls!)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            PlayerToolCircle(Icons.Rounded.NightlightRound, "Night Mode", nightMode) {
                                nightMode = !nightMode
                                hudIcon = Icons.Rounded.NightlightRound
                                hudText = if (nightMode) "Night Mode ON" else "Night Mode OFF"
                            }
                            PlayerToolCircle(
                                Icons.Rounded.Repeat,
                                "AB Repeat",
                                snapshot.abLoopStartMs != null,
                                activeColor = if (snapshot.abLoopEndMs != null) XBlue else XGold
                            ) {
                                hudIcon = Icons.Rounded.Repeat
                                hudText = playbackController.cycleAbRepeat()
                            }
                            PlayerToolCircle(Icons.Rounded.PictureInPictureAlt, "Pop-up Play", false, onClick = onEnterPip)
                            PlayerToolCircle(Icons.Rounded.Equalizer, "Equalizer", false, onClick = onOpenEqualizer)
                            PlayerToolCircle(Icons.Rounded.Flip, "Mirror", mirrored) {
                                mirrored = !mirrored
                                hudIcon = Icons.Rounded.Flip
                                hudText = if (mirrored) "Mirror ON" else "Mirror OFF"
                            }
                            PlayerToolCircle(
                                if (isLandscapeLocked) Icons.Rounded.ScreenLockPortrait else Icons.Rounded.ScreenLockLandscape,
                                if (isLandscapeLocked) "Portrait" else "Landscape",
                                isLandscapeLocked
                            ) {
                                isLandscapeLocked = !isLandscapeLocked
                                activity?.requestedOrientation = if (isLandscapeLocked) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                }
                                hudText = if (isLandscapeLocked) "Locked Landscape" else "Locked Portrait"
                            }
                            PlayerToolCircle(
                                if (snapshot.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                if (snapshot.isMuted) "Unmute" else "Mute",
                                snapshot.isMuted
                            ) {
                                val m = playbackController.toggleMute()
                                hudText = if (m) "Muted" else "Unmuted"
                            }
                            PlayerToolCircle(Icons.Rounded.Headphones, "Background\nPlay", false, onClick = onBack)
                            PlayerToolCircleText(speedLabel, "Speed", kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f) { showSpeedDialog = true }
                            PlayerToolCircle(Icons.Rounded.CameraAlt, "Snapshot", false) { captureSnapshot() }
                            PlayerToolCircle(Icons.Rounded.ZoomIn, "Pinch\nZoom", pinchZoomEnabled) {
                                pinchZoomEnabled = !pinchZoomEnabled
                                if (!pinchZoomEnabled) { videoScale = 1f; videoPan = Offset.Zero }
                                hudIcon = Icons.Rounded.ZoomIn
                                hudText = if (pinchZoomEnabled) "Pinch Zoom ON (double-tap reset)" else "Pinch Zoom OFF"
                            }
                            PlayerToolCircle(Icons.Rounded.GraphicEq, "Audio Only", audioOnlyMode) {
                                audioOnlyMode = !audioOnlyMode
                            }
                            PlayerToolCircle(
                                if (snapshot.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Loop,
                                when (snapshot.repeatMode) { RepeatModeOption.ONE -> "Loop One"; RepeatModeOption.ALL -> "Loop All"; RepeatModeOption.OFF -> "Loop Off" },
                                snapshot.repeatMode != RepeatModeOption.OFF
                            ) {
                                playbackController.cycleRepeatMode()
                            }
                            if (sleepTimer != null) {
                                PlayerToolCircle(Icons.Rounded.Bedtime, "Sleep\nTimer", timerState?.active == true, activeColor = XGold) {
                                    showSleepDialog = true
                                }
                            }
                        }

                        if (nightMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Night Dim", style = MaterialTheme.typography.labelSmall, color = XGold)
                                Slider(
                                    value = nightDimAlpha,
                                    onValueChange = { nightDimAlpha = it },
                                    valueRange = 0.15f..0.75f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                                    colors = SliderDefaults.colors(thumbColor = XGold, activeTrackColor = XGold)
                                )
                            }
                        }
                    }

                    // ── BOTTOM SECTION: Thin White Timeline + Symmetric Transport ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.94f))))
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val displayPos = if (isScrubbing) scrubPosition else snapshot.positionMs
                        val dur = snapshot.durationMs.coerceAtLeast(1L)

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                FormatUtils.formatDuration(displayPos),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White,
                                modifier = Modifier.width(48.dp)
                            )
                            Box(modifier = Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                Slider(
                                    value = (displayPos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { isScrubbing = true; scrubPosition = (it * dur).toLong() },
                                    onValueChangeFinished = { playbackController.seekTo(scrubPosition); isScrubbing = false },
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (snapshot.abLoopStartMs != null && dur > 0L) {
                                    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 8.dp)) {
                                        val ax = (snapshot.abLoopStartMs!!.toFloat() / dur.toFloat()).coerceIn(0f, 1f) * size.width
                                        drawCircle(XGold, radius = 5f, center = Offset(ax, size.height / 2f))
                                        snapshot.abLoopEndMs?.let { bMs ->
                                            val bx = (bMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) * size.width
                                            drawCircle(XBlue, radius = 5f, center = Offset(bx, size.height / 2f))
                                        }
                                    }
                                }
                            }
                            Text(
                                FormatUtils.formatDuration(snapshot.durationMs),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(48.dp)
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { isLocked = true }) {
                                Icon(Icons.Rounded.LockOpen, "Lock", tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { playbackController.seekBy(-settings.doubleTapSeekSeconds * 1000L) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.Replay10, "Rewind", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                                IconButton(onClick = { playbackController.skipPrevious() }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.8.dp, Color.White, CircleShape)
                                        .clickable { playbackController.togglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        if (snapshot.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                IconButton(onClick = { playbackController.skipNext() }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                IconButton(onClick = { playbackController.seekBy(settings.doubleTapSeekSeconds * 1000L) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.Forward10, "Forward", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f) speedLabel else "Speed",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f) XBlue else Color.White,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showSpeedDialog = true }.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                IconButton(
                                    onClick = {
                                        aspectMode = when (aspectMode) {
                                            VideoAspectMode.FIT -> VideoAspectMode.FILL
                                            VideoAspectMode.FILL -> VideoAspectMode.ZOOM
                                            VideoAspectMode.ZOOM -> VideoAspectMode.FIT
                                        }
                                        hudIcon = Icons.Rounded.AspectRatio
                                        hudText = "Aspect: ${aspectMode.label}"
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Rounded.AspectRatio, "Aspect ratio", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Speed Dialog with Fine Slider + Presets ──
    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Playback Speed (${FormatUtils.formatSpeed(snapshot.playbackSpeed)})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Slider(
                        value = snapshot.playbackSpeed,
                        onValueChange = { playbackController.setSpeed((it * 20).toInt() / 20f) },
                        valueRange = 0.25f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = XBlue)
                    )
                    speeds.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { spd ->
                                val selected = kotlin.math.abs(snapshot.playbackSpeed - spd) < 0.02f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else Color(0xFF202327))
                                        .clickable { playbackController.setSpeed(spd); showSpeedDialog = false }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(FormatUtils.formatSpeed(spd), style = MaterialTheme.typography.labelSmall, color = if (selected) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Done", color = XBlue) } }
        )
    }

    // ── Subtitles, Styling & Audio Tracks Dialog ──
    if (showTracksDialog) {
        AlertDialog(
            onDismissRequest = { showTracksDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Audio & Subtitles", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    item { Text("AUDIO TRACKS", style = MaterialTheme.typography.labelSmall, color = XMuted) }
                    if (audioTracks.isEmpty()) {
                        item { Text("Default embedded audio", style = MaterialTheme.typography.bodySmall, color = Color.White) }
                    } else {
                        items(audioTracks) { tr ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (tr.selected) XBlue.copy(alpha = 0.2f) else Color.Transparent).clickable { playbackController.selectTrack(tr) }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Audiotrack, null, modifier = Modifier.size(18.dp), tint = if (tr.selected) XBlue else Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("${tr.label} (${tr.language})", modifier = Modifier.weight(1f), color = Color.White)
                                if (tr.selected) Text("✓", color = XBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)); Text("SUBTITLES (CC)", style = MaterialTheme.typography.labelSmall, color = XMuted) }
                    item {
                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { playbackController.selectTrack(null); showTracksDialog = false }.padding(10.dp)) {
                            Text("Off", color = Color.White)
                        }
                    }
                    items(subtitleTracks) { tr ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (tr.selected) XBlue.copy(alpha = 0.2f) else Color.Transparent).clickable { playbackController.selectTrack(tr); showTracksDialog = false }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(18.dp), tint = if (tr.selected) XBlue else Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("${tr.label} (${tr.language})", modifier = Modifier.weight(1f), color = Color.White)
                            if (tr.selected) Text("✓", color = XBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                    item {
                        TextButton(onClick = { showTracksDialog = false; subtitlePicker.launch(arrayOf("*/*")) }) {
                            Text("+ Load External SRT / VTT / ASS", color = XBlue)
                        }
                        Text("Subtitle Size: ${subSizeSp.toInt()} sp", style = MaterialTheme.typography.labelSmall, color = XMuted)
                        Slider(value = subSizeSp, onValueChange = { subSizeSp = it }, valueRange = 12f..32f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = XBlue))
                        Text("Caption Box Opacity: ${(subBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = XMuted)
                        Slider(value = subBgOpacity, onValueChange = { subBgOpacity = it }, valueRange = 0f..0.95f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = XBlue))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTracksDialog = false }) { Text("Done", color = XBlue) } }
        )
    }

    // ── Up Next Video Queue ──
    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = ObsidianCard) {
            Text("Up Next (${queue.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                itemsIndexed(queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                    val current = idx == snapshot.currentIndex
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { playbackController.skipToQueueIndex(idx); showQueueSheet = false }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (current) { EqualizerBarsIndicator(isPlaying = snapshot.isPlaying, color = XBlue); Spacer(Modifier.width(12.dp)) }
                        else Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = XMuted, modifier = Modifier.width(24.dp))
                        Text(item.title, color = if (current) XBlue else Color.White, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(FormatUtils.formatDuration(item.duration), style = MaterialTheme.typography.labelSmall, color = XMuted)
                    }
                }
            }
        }
    }

    // ── Sleep Timer Dialog ──
    if (showSleepDialog && sleepTimer != null) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Sleep Timer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 15, 30, 45, 60).forEach { m ->
                        Surface(color = Color(0xFF202327), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { sleepTimer.startMinutes(m); showSleepDialog = false }) {
                            Text("$m minutes", modifier = Modifier.padding(13.dp), color = Color.White)
                        }
                    }
                    Surface(color = Color(0xFF202327), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { sleepTimer.setStopAfterCurrentTrack(true); showSleepDialog = false }) {
                        Text("Stop after current video", modifier = Modifier.padding(13.dp), color = Color.White)
                    }
                }
            },
            confirmButton = {
                if (timerState?.active == true) TextButton(onClick = { sleepTimer.cancel(); showSleepDialog = false }) { Text("Cancel Timer", color = XHeart) }
            },
            dismissButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = XBlue) } }
        )
    }

    // ── Video Technical Info ──
    if (showInfoDialog) {
        val res = FormatUtils.formatResolution(snapshot.videoWidth, snapshot.videoHeight)
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Media Info", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Title", snapshot.title)
                    InfoLine("Resolution", if (res.isNotEmpty()) "$res (${snapshot.videoWidth}×${snapshot.videoHeight})" else "Unknown")
                    InfoLine("Duration", FormatUtils.formatDuration(snapshot.durationMs))
                    InfoLine("Speed", FormatUtils.formatSpeed(snapshot.playbackSpeed))
                    InfoLine("Surface", "TextureView (HDR/Flip ready)")
                    InfoLine("Audio Tracks", audioTracks.size.toString())
                    InfoLine("Subtitle Tracks", subtitleTracks.size.toString())
                }
            },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text("Close", color = XBlue) } }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = XMuted)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlayerToolCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = XBlue,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f))
                .border(if (active) 1.4.dp else 0.5.dp, if (active) activeColor else Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (active) activeColor else Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp), color = if (active) activeColor else Color.White.copy(alpha = 0.88f), textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun PlayerToolCircleText(text: String, label: String, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) XBlue.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f))
                .border(if (active) 1.4.dp else 0.5.dp, if (active) XBlue else Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) XBlue else Color.White)
        }
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp), color = if (active) XBlue else Color.White.copy(alpha = 0.88f), textAlign = TextAlign.Center, maxLines = 2)
    }
}
