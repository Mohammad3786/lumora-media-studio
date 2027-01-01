package com.lumora.media.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.model.MediaKind
import com.lumora.media.data.model.PlaybackSnapshot
import com.lumora.media.data.model.RepeatModeOption
import com.lumora.media.data.model.TrackOption
import com.lumora.media.data.repository.MediaLibraryRepository
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import java.io.File

class PlaybackController(
    private val context: Context,
    private val mediaRepository: MediaLibraryRepository,
    private val audioEffects: AudioEffectsManager,
    private val sleepTimer: SleepTimerManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _controller = MutableStateFlow<MediaController?>(null)
    val controllerFlow: StateFlow<MediaController?> = _controller.asStateFlow()

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaItemEntity>>(emptyList())
    val queue: StateFlow<List<MediaItemEntity>> = _queue.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<TrackOption>>(emptyList())
    val audioTracks: StateFlow<List<TrackOption>> = _audioTracks.asStateFlow()

    private val _subtitleTracks = MutableStateFlow<List<TrackOption>>(emptyList())
    val subtitleTracks: StateFlow<List<TrackOption>> = _subtitleTracks.asStateFlow()

    private var connectJob: Job? = null
    private var progressJob: Job? = null
    private var lastSaveTimestamp = 0L
    private var abLoopStartMs: Long? = null
    private var abLoopEndMs: Long? = null
    private var isMuted: Boolean = false
    private val retriedWithFilePath = mutableSetOf<String>()

    init {
        sleepTimer.onTimerExpired = {
            _controller.value?.pause()
        }
        connect()
    }

    fun connect() {
        if (_controller.value != null || connectJob?.isActive == true) return
        connectJob = scope.launch {
            runCatching {
                val token = SessionToken(context, ComponentName(context, LumoraPlaybackService::class.java))
                val mc = MediaController.Builder(context, token).buildAsync().await()
                _controller.value = mc
                mc.addListener(playerListener)
                syncSnapshot(mc)
                syncTracks(mc.currentTracks)
                startProgressLoop()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncSnapshot(player)
        }

        override fun onTracksChanged(tracks: Tracks) {
            syncTracks(tracks)
        }

        override fun onPlayerError(error: PlaybackException) {
            val currentIdx = playerCurrentIndex()
            val entity = _queue.value.getOrNull(currentIdx)
            val mc = _controller.value

            // Auto-retry #1: If content:// URI failed and direct readable file path exists, retry with file:// URI!
            if (entity != null && mc != null && entity.id !in retriedWithFilePath &&
                entity.path.isNotBlank() && File(entity.path).canRead() &&
                entity.uri.startsWith("content://")
            ) {
                retriedWithFilePath.add(entity.id)
                val fallbackUri = Uri.fromFile(File(entity.path))
                val fixedItem = entity.copy(uri = fallbackUri.toString()).toMedia3Item()
                mc.replaceMediaItem(currentIdx, fixedItem)
                mc.seekTo(currentIdx, 0L)
                mc.prepare()
                mc.play()
                _snapshot.value = _snapshot.value.copy(errorMessage = null)
                return
            }

            // Friendly actionable error message (no blind auto-skip that hides the problem!)
            val friendly = when {
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ->
                    "Unsupported video/audio codec (${error.errorCodeName}). Try opening with an external player or disabling the audio track."
                error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "File not found or moved. Rescan your library."
                error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                    "Storage permission blocked this file. Grant All Files Access in Settings."
                else ->
                    "Could not start playback (${error.errorCodeName}). Tap Retry or Open External."
            }
            _snapshot.value = _snapshot.value.copy(errorMessage = friendly, isPlaying = false)
        }
    }

    private fun playerCurrentIndex(): Int = _controller.value?.currentMediaItemIndex?.coerceAtLeast(0) ?: 0

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mc = _controller.value
                if (mc != null) {
                    val a = abLoopStartMs
                    val b = abLoopEndMs
                    if (a != null && b != null && b > a && mc.isPlaying && mc.currentPosition >= b) {
                        mc.seekTo(a)
                    }
                    syncSnapshot(mc)
                    val now = System.currentTimeMillis()
                    if (mc.isPlaying && now - lastSaveTimestamp > 3000L) {
                        lastSaveTimestamp = now
                        saveCurrentProgress(mc, incrementCount = false)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncSnapshot(player: Player) {
        val currentItem = player.currentMediaItem
        val meta = currentItem?.mediaMetadata
        val isVideo = meta?.extras?.getBoolean("isVideo", false) == true
        val repeatOpt = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        val vSize = player.videoSize
        _snapshot.value = PlaybackSnapshot(
            mediaId = currentItem?.mediaId,
            title = meta?.title?.toString() ?: "",
            subtitle = meta?.artist?.toString() ?: "",
            uriString = meta?.extras?.getString("uri") ?: "",
            artworkUri = meta?.artworkUri?.toString(),
            isVideo = isVideo,
            isPlaying = player.isPlaying,
            isMuted = isMuted,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L,
            bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
            playbackSpeed = player.playbackParameters.speed,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeatOpt,
            abLoopStartMs = abLoopStartMs,
            abLoopEndMs = abLoopEndMs,
            queueSize = player.mediaItemCount,
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            videoWidth = vSize.width,
            videoHeight = vSize.height,
            errorMessage = _snapshot.value.errorMessage?.takeIf { player.playerError != null }
        )
    }

    private fun syncTracks(tracks: Tracks) {
        val audios = mutableListOf<TrackOption>()
        val subs = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { groupIndex, group ->
            val type = group.type
            if (type == C.TRACK_TYPE_AUDIO || type == C.TRACK_TYPE_TEXT) {
                for (trackIdx in 0 until group.length) {
                    val format = group.getTrackFormat(trackIdx)
                    val lang = format.language ?: "und"
                    val label = format.label
                        ?: lang.takeIf { it != "und" }?.uppercase()
                        ?: if (type == C.TRACK_TYPE_AUDIO) "Audio ${audios.size + 1}" else "Subtitle ${subs.size + 1}"
                    val opt = TrackOption(
                        groupIndex = groupIndex,
                        trackIndex = trackIdx,
                        label = label,
                        language = lang,
                        selected = group.isTrackSelected(trackIdx),
                        isSubtitle = type == C.TRACK_TYPE_TEXT
                    )
                    if (type == C.TRACK_TYPE_AUDIO) audios += opt else subs += opt
                }
            }
        }
        _audioTracks.value = audios
        _subtitleTracks.value = subs
    }

    private fun saveCurrentProgress(player: Player, incrementCount: Boolean) {
        val id = player.currentMediaItem?.mediaId ?: return
        if (id.startsWith("ext_") || id.startsWith("stream_")) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        scope.launch {
            mediaRepository.savePlaybackPosition(id, pos, dur, incrementCount)
        }
    }

    private fun ensureControllerReady(block: (MediaController) -> Unit) {
        val mc = _controller.value
        if (mc != null) {
            block(mc)
        } else {
            scope.launch {
                val token = SessionToken(context, ComponentName(context, LumoraPlaybackService::class.java))
                val ready = runCatching { MediaController.Builder(context, token).buildAsync().await() }.getOrNull()
                if (ready != null) {
                    _controller.value = ready
                    ready.addListener(playerListener)
                    startProgressLoop()
                    block(ready)
                }
            }
        }
    }

    fun playMediaList(
        items: List<MediaItemEntity>,
        startIndex: Int = 0,
        resumeIfSaved: Boolean = true,
        speed: Float = 1f
    ) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        clearAbRepeat()
        retriedWithFilePath.clear()
        _queue.value = items
        val targetEntity = items[safeIndex]

        scope.launch {
            val savedRaw = if (resumeIfSaved) {
                mediaRepository.getPlaybackState(targetEntity.id)?.position ?: 0L
            } else 0L
            // Guard against corrupted/end-of-file resume timestamps preventing video startup!
            val safeSavedPos = if (targetEntity.duration > 10_000L && savedRaw in 3_000L..(targetEntity.duration - 5_000L)) {
                savedRaw
            } else 0L

            ensureControllerReady { mc ->
                val mediaItems = items.map { it.toMedia3Item() }
                mc.volume = if (isMuted) 0f else 1f
                mc.setMediaItems(mediaItems, safeIndex, safeSavedPos)
                mc.setPlaybackSpeed(speed.coerceIn(0.25f, 3f))
                mc.prepare()
                mc.play()
                _snapshot.value = _snapshot.value.copy(errorMessage = null)
                saveCurrentProgress(mc, incrementCount = true)
            }
        }
    }

    fun playExternalUri(uri: Uri, title: String, isVideo: Boolean) {
        val isRemote = uri.scheme == "http" || uri.scheme == "https"
        val entity = MediaItemEntity(
            id = "${if (isRemote) "stream" else "ext"}_${uri.hashCode()}",
            uri = uri.toString(),
            path = if (uri.scheme == "file") uri.path ?: "" else "",
            type = if (isVideo) MediaKind.VIDEO.name else MediaKind.AUDIO.name,
            title = title,
            artist = if (isRemote) "Network Stream" else if (isVideo) "External Video" else "External Audio",
            album = "Opened File",
            duration = 0L,
            size = 0L,
            folder = if (isRemote) "Streams" else "External",
            mimeType = if (isVideo) "video/*" else "audio/*",
            artworkUri = if (isVideo && !isRemote) uri.toString() else null,
            dateAdded = System.currentTimeMillis()
        )
        playMediaList(listOf(entity), 0, resumeIfSaved = false)
    }

    fun retryFromStart() {
        ensureControllerReady { mc ->
            mc.seekTo(mc.currentMediaItemIndex, 0L)
            mc.prepare()
            mc.play()
            _snapshot.value = _snapshot.value.copy(errorMessage = null)
        }
    }

    fun addExternalSubtitle(uri: Uri, label: String = "External Subtitle") {
        ensureControllerReady { mc ->
            val current = mc.currentMediaItem ?: return@ensureControllerReady
            val pos = mc.currentPosition
            val wasPlaying = mc.isPlaying
            val subConfig = MediaItem.SubtitleConfiguration.Builder(uri)
                .setMimeType(SubtitleUtils.guessSubtitleMimeType(label.ifBlank { uri.toString() }))
                .setLabel(label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            val updated = current.buildUpon()
                .setSubtitleConfigurations(listOf(subConfig))
                .build()
            val idx = mc.currentMediaItemIndex
            mc.replaceMediaItem(idx, updated)
            mc.seekTo(idx, pos)
            mc.prepare()
            if (wasPlaying) mc.play()
        }
    }

    fun selectTrack(option: TrackOption?) {
        ensureControllerReady { mc ->
            val builder = mc.trackSelectionParameters.buildUpon()
            if (option == null) {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            } else {
                val trackType = if (option.isSubtitle) C.TRACK_TYPE_TEXT else C.TRACK_TYPE_AUDIO
                builder.setTrackTypeDisabled(trackType, false)
                val group = mc.currentTracks.groups.getOrNull(option.groupIndex) ?: return@ensureControllerReady
                builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            }
            mc.trackSelectionParameters = builder.build()
        }
    }

    fun setAudioTrackEnabled(enabled: Boolean) {
        ensureControllerReady { mc ->
            mc.trackSelectionParameters = mc.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !enabled)
                .build()
        }
    }

    fun togglePlayPause() {
        ensureControllerReady { mc ->
            if (mc.isPlaying) {
                mc.pause()
                saveCurrentProgress(mc, incrementCount = false)
            } else {
                if (mc.playbackState == Player.STATE_ENDED) {
                    mc.seekTo(0L)
                }
                mc.play()
            }
        }
    }

    fun pause() {
        _controller.value?.let { mc ->
            mc.pause()
            saveCurrentProgress(mc, incrementCount = false)
        }
    }

    fun seekTo(positionMs: Long) {
        _controller.value?.let { mc ->
            val dur = mc.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
            mc.seekTo(positionMs.coerceIn(0L, dur))
            syncSnapshot(mc)
        }
    }

    fun seekBy(deltaMs: Long) {
        _controller.value?.let { mc ->
            seekTo(mc.currentPosition + deltaMs)
        }
    }

    fun skipNext() {
        _controller.value?.let { mc ->
            if (mc.hasNextMediaItem()) mc.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        _controller.value?.let { mc ->
            if (mc.currentPosition > 3000L || !mc.hasPreviousMediaItem()) {
                mc.seekTo(0L)
            } else {
                mc.seekToPreviousMediaItem()
            }
        }
    }

    fun skipToQueueIndex(index: Int) {
        _controller.value?.let { mc ->
            if (index in 0 until mc.mediaItemCount) {
                mc.seekToDefaultPosition(index)
                mc.play()
            }
        }
    }

    fun setSpeed(speed: Float) {
        _controller.value?.setPlaybackSpeed(speed.coerceIn(0.25f, 3f))
    }

    fun toggleShuffle() {
        _controller.value?.let { mc ->
            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        _controller.value?.let { mc ->
            mc.repeatMode = when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        _controller.value?.volume = if (isMuted) 0f else 1f
        _snapshot.value = _snapshot.value.copy(isMuted = isMuted)
        return isMuted
    }

    fun cycleAbRepeat(): String {
        val pos = _controller.value?.currentPosition ?: 0L
        return when {
            abLoopStartMs == null -> {
                abLoopStartMs = pos
                abLoopEndMs = null
                _snapshot.value = _snapshot.value.copy(abLoopStartMs = abLoopStartMs, abLoopEndMs = null)
                "A set (${FormatUtils.formatDuration(pos)}) — tap again for B"
            }
            abLoopEndMs == null -> {
                val start = abLoopStartMs!!
                if (pos > start + 500L) {
                    abLoopEndMs = pos
                    _snapshot.value = _snapshot.value.copy(abLoopEndMs = pos)
                    "A–B Loop ON (${FormatUtils.formatDuration(start)} → ${FormatUtils.formatDuration(pos)})"
                } else {
                    "Move ahead of point A first"
                }
            }
            else -> {
                clearAbRepeat()
                "A–B Loop cleared"
            }
        }
    }

    fun clearAbRepeat() {
        abLoopStartMs = null
        abLoopEndMs = null
        _snapshot.value = _snapshot.value.copy(abLoopStartMs = null, abLoopEndMs = null)
    }

    fun clearQueueAndStop() {
        clearAbRepeat()
        _controller.value?.let { mc ->
            saveCurrentProgress(mc, incrementCount = false)
            mc.stop()
            mc.clearMediaItems()
        }
        _queue.value = emptyList()
        _snapshot.value = PlaybackSnapshot()
    }

    private fun MediaItemEntity.toMedia3Item(): MediaItem {
        // Choose the most reliable readable URI (direct file:// when readable, otherwise content://)
        val bestUri = if (path.isNotBlank() && File(path).canRead()) {
            Uri.fromFile(File(path))
        } else {
            Uri.parse(uri)
        }
        val extras = Bundle().apply {
            putBoolean("isVideo", type == MediaKind.VIDEO.name)
            putString("uri", bestUri.toString())
        }
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri?.let(Uri::parse))
            .setExtras(extras)
            .build()
        // Intentionally omit setMimeType so ExoPlayer sniffs container bytes accurately (fixes MKV/MP4 mismatches!)
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(bestUri)
            .setMediaMetadata(meta)
            .build()
    }

    fun release() {
        progressJob?.cancel()
        connectJob?.cancel()
        _controller.value?.release()
        _controller.value = null
    }
}
