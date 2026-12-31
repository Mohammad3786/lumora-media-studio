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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.lumora.media.data.model.VideoAspectMode
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.media.PlaybackController
import com.lumora.media.ui.components.EqualizerBarsIndicator
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGold
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    playbackController: PlaybackController,
    settings: UserSettings,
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

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var nightMode by remember { mutableStateOf(false) }
    var mirrored by remember { mutableStateOf(false) }
    var isLandscapeLocked by remember { mutableStateOf(false) }
    var hwDecoderLabel by remember { mutableStateOf("HD") }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIcon by remember { mutableStateOf(Icons.AutoMirrored.Rounded.VolumeUp) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableLongStateOf(0L) }
    var brightness by remember { mutableFloatStateOf(0.5f) }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            playbackController.addExternalSubtitle(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Subtitle")
            hudIcon = Icons.Rounded.Subtitles
            hudText = "Subtitle loaded"
        }
    }

    // Hide system bars for pure OLED fullscreen cinema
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
            delay(1600L)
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
        // Video Surface (supports Mirror horizontal flip!)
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
                if (playerView.player !== controller) playerView.player = controller
                playerView.resizeMode = resizeMode
                playerView.subtitleView?.setFixedTextSize(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    settings.subtitleSizeSp
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = if (mirrored) -1f else 1f)
        )

        // Night Mode warm amber dim overlay
        if (nightMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55221200))
            )
        }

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
                                    hudText = "${if (deltaSec > 0) "+" else ""}${deltaSec}s"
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
                                    hudIcon = Icons.AutoMirrored.Rounded.VolumeUp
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
                color = Color(0xE616181C),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(0.6.dp, Color(0xFF2F3336), RoundedCornerShape(14.dp))
                    .padding(24.dp)
            ) {
                Text(
                    text = snapshot.errorMessage!!,
                    color = Color(0xFFFF6B81),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Crisp Gesture / Tool Feedback Pill
        AnimatedVisibility(
            visible = hudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = CircleShape,
                modifier = Modifier.border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(hudIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = hudText ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Detailed Pro Controls Overlay (inspired directly by reference screenshot)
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
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                            .clickable {
                                isLocked = false
                                hudIcon = Icons.Rounded.LockOpen
                                hudText = "Controls unlocked"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // ── TOP SECTION: Header + Scrollable Circular Quick-Tools Row ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.88f),
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(bottom = 18.dp)
                    ) {
                        // Top bar row: Back + filename + Cast / HD / CC / Queue / More
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = snapshot.title.ifBlank { "Video.mp4" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    hudIcon = Icons.Rounded.Cast
                                    hudText = "Cast requires Google Cast receiver on Wi-Fi"
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            IconButton(
                                onClick = {
                                    val res = FormatUtils.formatResolution(snapshot.videoWidth, snapshot.videoHeight)
                                    hwDecoderLabel = if (hwDecoderLabel == "HD") "HW" else "HD"
                                    hudIcon = Icons.Rounded.Hd
                                    hudText = "$hwDecoderLabel Decoder${if (res.isNotEmpty()) " • $res" else ""}"
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Hd, contentDescription = "Quality / Decoder", tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                            IconButton(
                                onClick = { showTracksDialog = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.ClosedCaption, contentDescription = "Subtitles", tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                            IconButton(
                                onClick = { showQueueSheet = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                    containerColor = ObsidianCard
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Audio & Subtitles") },
                                        leadingIcon = { Icon(Icons.Rounded.Subtitles, null) },
                                        onClick = { showMoreMenu = false; showTracksDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Equalizer") },
                                        leadingIcon = { Icon(Icons.Rounded.Equalizer, null) },
                                        onClick = { showMoreMenu = false; onOpenEqualizer() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Video Info") },
                                        leadingIcon = { Icon(Icons.Rounded.Info, null) },
                                        onClick = { showMoreMenu = false; showInfoDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Background Play") },
                                        leadingIcon = { Icon(Icons.Rounded.Headphones, null) },
                                        onClick = { showMoreMenu = false; onBack() }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Iconic Horizontal Circular Quick-Tools Row (Night Mode, AB Repeat, Pop-up Play, Equalizer, Mirror, Landscape, Mute, Background Play, Speed)
                        val abActive = snapshot.abLoopStartMs != null
                        val speedLabel = FormatUtils.formatSpeed(snapshot.playbackSpeed).uppercase().replace(".0X", "X")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PlayerToolCircle(
                                icon = Icons.Rounded.NightlightRound,
                                label = "Night Mode",
                                active = nightMode,
                                onClick = {
                                    nightMode = !nightMode
                                    hudIcon = Icons.Rounded.NightlightRound
                                    hudText = if (nightMode) "Night Mode ON" else "Night Mode OFF"
                                }
                            )
                            PlayerToolCircle(
                                icon = Icons.Rounded.Repeat,
                                label = "AB Repeat",
                                active = abActive,
                                activeColor = if (snapshot.abLoopEndMs != null) XBlue else XGold,
                                onClick = {
                                    hudIcon = Icons.Rounded.Repeat
                                    hudText = playbackController.cycleAbRepeat()
                                }
                            )
                            PlayerToolCircle(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                label = "Pop-up Play",
                                active = false,
                                onClick = onEnterPip
                            )
                            PlayerToolCircle(
                                icon = Icons.Rounded.Equalizer,
                                label = "Equalizer",
                                active = false,
                                onClick = onOpenEqualizer
                            )
                            PlayerToolCircle(
                                icon = Icons.Rounded.Flip,
                                label = "Mirror",
                                active = mirrored,
                                onClick = {
                                    mirrored = !mirrored
                                    hudIcon = Icons.Rounded.Flip
                                    hudText = if (mirrored) "Mirror Flip ON" else "Mirror Flip OFF"
                                }
                            )
                            PlayerToolCircle(
                                icon = if (isLandscapeLocked) Icons.Rounded.ScreenLockPortrait else Icons.Rounded.ScreenLockLandscape,
                                label = if (isLandscapeLocked) "Portrait" else "Landscape",
                                active = isLandscapeLocked,
                                onClick = {
                                    isLandscapeLocked = !isLandscapeLocked
                                    activity?.requestedOrientation = if (isLandscapeLocked) {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                    }
                                    hudIcon = Icons.Rounded.ScreenLockLandscape
                                    hudText = if (isLandscapeLocked) "Locked Landscape" else "Locked Portrait"
                                }
                            )
                            PlayerToolCircle(
                                icon = if (snapshot.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                label = if (snapshot.isMuted) "Unmute" else "Mute",
                                active = snapshot.isMuted,
                                onClick = {
                                    val muted = playbackController.toggleMute()
                                    hudIcon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp
                                    hudText = if (muted) "Muted" else "Unmuted"
                                }
                            )
                            PlayerToolCircle(
                                icon = Icons.Rounded.Headphones,
                                label = "Background\nPlay",
                                active = false,
                                onClick = {
                                    // Returns to app while LumoraPlaybackService continues playing in background
                                    onBack()
                                }
                            )
                            PlayerToolCircleText(
                                text = speedLabel,
                                label = "Speed",
                                active = kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f,
                                onClick = { showSpeedDialog = true }
                            )
                        }
                    }

                    // ── BOTTOM SECTION: Thin White Timeline + Symmetric Transport Row ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Black.copy(alpha = 0.94f)
                                    )
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val displayPos = if (isScrubbing) scrubPosition else snapshot.positionMs
                        val dur = snapshot.durationMs.coerceAtLeast(1L)

                        // Timeline row with tabular timestamps & optional A-B markers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatDuration(displayPos),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White,
                                modifier = Modifier.width(48.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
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
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                // A-B Loop marker ticks on top of seek bar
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
                                text = FormatUtils.formatDuration(snapshot.durationMs),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(48.dp)
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // Bottom Transport Row matching reference photo symmetry:
                        // [Lock]    [↺10]   [|<]   (  ▶  )   [>|]   [↻10]    [Speed]  [[ ]]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { isLocked = true }) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = Color.White, modifier = Modifier.size(23.dp))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { playbackController.seekBy(-settings.doubleTapSeekSeconds * 1000L) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                                IconButton(
                                    onClick = { playbackController.skipPrevious() },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                // Iconic outlined circular Play/Pause button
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
                                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { playbackController.skipNext() },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                IconButton(
                                    onClick = { playbackController.seekBy(settings.doubleTapSeekSeconds * 1000L) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val bottomSpeedLabel = FormatUtils.formatSpeed(snapshot.playbackSpeed).uppercase().replace(".0X", "X")
                                Text(
                                    text = if (kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f) bottomSpeedLabel else "Speed",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (kotlin.math.abs(snapshot.playbackSpeed - 1f) > 0.01f) XBlue else Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showSpeedDialog = true }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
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
                                    Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect ratio", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Speed Dialog ──
    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Playback Speed", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { spd ->
                                val selected = kotlin.math.abs(snapshot.playbackSpeed - spd) < 0.01f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else Color(0xFF202327))
                                        .clickable {
                                            playbackController.setSpeed(spd)
                                            showSpeedDialog = false
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = FormatUtils.formatSpeed(spd),
                                        color = if (selected) Color.Black else Color.White,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close", color = XBlue) }
            }
        )
    }

    // ── Subtitles & Audio Tracks Dialog ──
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (tr.selected) XBlue.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { playbackController.selectTrack(tr) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Audiotrack, null, modifier = Modifier.size(18.dp), tint = if (tr.selected) XBlue else Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("${tr.label} (${tr.language})", modifier = Modifier.weight(1f), color = Color.White)
                                if (tr.selected) Text("✓", color = XBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(10.dp))
                        Text("SUBTITLES (CC)", style = MaterialTheme.typography.labelSmall, color = XMuted)
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { playbackController.selectTrack(null); showTracksDialog = false }
                                .padding(10.dp)
                        ) {
                            Text("Off", color = Color.White)
                        }
                    }
                    items(subtitleTracks) { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (tr.selected) XBlue.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { playbackController.selectTrack(tr); showTracksDialog = false }
                                .padding(10.dp),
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
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTracksDialog = false }) { Text("Done", color = XBlue) }
            }
        )
    }

    // ── Up Next Video Queue Sheet ──
    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = ObsidianCard) {
            Text(
                "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                itemsIndexed(queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                    val current = idx == snapshot.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playbackController.skipToQueueIndex(idx); showQueueSheet = false }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (current) {
                            EqualizerBarsIndicator(isPlaying = snapshot.isPlaying, color = XBlue)
                            Spacer(Modifier.width(12.dp))
                        } else {
                            Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = XMuted, modifier = Modifier.width(24.dp))
                        }
                        Text(
                            item.title,
                            color = if (current) XBlue else Color.White,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(FormatUtils.formatDuration(item.duration), style = MaterialTheme.typography.labelSmall, color = XMuted)
                    }
                }
            }
        }
    }

    // ── Video Technical Info Dialog ──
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
                    InfoLine("Decoder", hwDecoderLabel)
                    InfoLine("Audio Tracks", audioTracks.size.toString())
                    InfoLine("Subtitle Tracks", subtitleTracks.size.toString())
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Close", color = XBlue) }
            }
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(60.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f))
                .border(
                    width = if (active) 1.4.dp else 0.5.dp,
                    color = if (active) activeColor else Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (active) activeColor else Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun PlayerToolCircleText(
    text: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(60.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) XBlue.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f))
                .border(
                    width = if (active) 1.4.dp else 0.5.dp,
                    color = if (active) XBlue else Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (active) XBlue else Color.White
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (active) XBlue else Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}
