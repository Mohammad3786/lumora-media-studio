package com.lumora.media.data.model

enum class MediaKind {
    VIDEO,
    AUDIO
}

enum class FileCategory(val label: String) {
    ALL("All"),
    PDF("PDF"),
    TEXT("Text & Code"),
    DOCS("Docs"),
    IMAGE("Images"),
    ARCHIVE("Archives"),
    MEDIA("Media"),
    OTHER("Other")
}

enum class RepeatModeOption {
    OFF, ALL, ONE
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Daylight"),
    SYSTEM("System")
}

enum class SortOption(val label: String) {
    DATE_ADDED("Newest"),
    TITLE("Name"),
    DURATION("Duration"),
    SIZE("Size")
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom")
}

data class LocalFileItem(
    val name: String,
    val path: String,
    val uriString: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val extension: String,
    val mimeType: String,
    val category: FileCategory,
    val childCount: Int = 0
)

data class PlaybackSnapshot(
    val mediaId: String? = null,
    val title: String = "",
    val subtitle: String = "",
    val uriString: String = "",
    val artworkUri: String? = null,
    val isVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val queueSize: Int = 0,
    val currentIndex: Int = 0,
    val audioSessionId: Int = 0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val errorMessage: String? = null
)

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val selected: Boolean,
    val isSubtitle: Boolean
)

data class EqualizerPreset(
    val id: String,
    val name: String,
    val bandLevelsDb: List<Float>, // 5 or 10 visual bands
    val bassBoost: Float = 0f
)

object EqualizerPresets {
    val ALL = listOf(
        EqualizerPreset("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f),
        EqualizerPreset("bass", "Deep Bass", listOf(6f, 5f, 4f, 2f, 0f, -1f, 0f, 1f, 2f, 2f), 0.7f),
        EqualizerPreset("vocal", "Vocal Boost", listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f), 0.1f),
        EqualizerPreset("cinema", "Cinema", listOf(5f, 4f, 2f, 1f, 0f, 1f, 3f, 4f, 3f, 2f), 0.5f),
        EqualizerPreset("rock", "Rock", listOf(4f, 3f, 1f, -1f, -2f, 0f, 2f, 4f, 5f, 4f), 0.4f),
        EqualizerPreset("electronic", "Electronic", listOf(5f, 4f, 2f, 0f, -1f, 1f, 3f, 4f, 5f, 5f), 0.6f),
        EqualizerPreset("acoustic", "Acoustic", listOf(3f, 2f, 1f, 0f, 1f, 2f, 3f, 2f, 2f, 1f), 0.2f),
        EqualizerPreset("night", "Late Night", listOf(-3f, -2f, 0f, 2f, 3f, 3f, 2f, 0f, -2f, -3f), 0.0f)
    )
}
