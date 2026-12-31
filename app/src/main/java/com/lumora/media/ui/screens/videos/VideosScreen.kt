package com.lumora.media.ui.screens.videos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.db.PlaybackStateEntity
import com.lumora.media.data.model.SortOption
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.components.SectionHeader
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet
import com.lumora.media.util.FormatUtils

@Composable
fun VideosScreen(
    videos: List<MediaItemEntity>,
    playbackStates: Map<String, PlaybackStateEntity>,
    selectedFolder: String,
    sortOption: SortOption,
    gridMode: Boolean,
    isScanning: Boolean,
    hasPermission: Boolean,
    onSelectFolder: (String) -> Unit,
    onChangeSort: (SortOption) -> Unit,
    onToggleGridMode: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onPickExternalVideo: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayVideo: (List<MediaItemEntity>, Int) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onAddToPlaylist: (MediaItemEntity) -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }

    val folders = remember(videos) {
        listOf("All") + videos.map { it.folder }.distinct().sorted()
    }

    val filtered = remember(videos, selectedFolder, sortOption) {
        val byFolder = if (selectedFolder == "All") videos else videos.filter { it.folder == selectedFolder }
        when (sortOption) {
            SortOption.DATE_ADDED -> byFolder.sortedByDescending { it.dateAdded }
            SortOption.TITLE -> byFolder.sortedBy { it.title.lowercase() }
            SortOption.DURATION -> byFolder.sortedByDescending { it.duration }
            SortOption.SIZE -> byFolder.sortedByDescending { it.size }
        }
    }

    val continueWatching = remember(videos, playbackStates) {
        videos
            .mapNotNull { v ->
                val st = playbackStates[v.id]
                if (st != null && st.position > 2_000L) v to st else null
            }
            .sortedByDescending { it.second.lastPlayed }
            .take(6)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Videos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${videos.size} local videos • ${folders.size - 1} folders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onPickExternalVideo) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open video file", tint = MaterialTheme.colorScheme.onSurface)
            }
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Sort videos", tint = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    SortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text("${opt.label}${if (opt == sortOption) " ✓" else ""}") },
                            onClick = {
                                onChangeSort(opt)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
            IconButton(onClick = onToggleGridMode) {
                Icon(
                    imageVector = if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle layout",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan library", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        if (isScanning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = LumoraCyan
            )
        }

        if (!hasPermission && videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = "Storage Permission Needed",
                subtitle = "Grant media access to automatically scan all your movies, clips, and folders.",
                actionLabel = "Grant Access",
                onAction = onRequestPermission
            )
            return@Column
        }

        if (videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = "No Videos Found Yet",
                subtitle = "Tap Rescan to index your device storage, or open any MKV/MP4/WebM directly via the file picker.",
                actionLabel = "Open Video File",
                onAction = onPickExternalVideo
            )
            return@Column
        }

        // Folder filter pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(folders) { folder ->
                val selected = folder == selectedFolder
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFolder(folder) },
                    label = { Text(folder, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumoraViolet,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }
        }

        if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (continueWatching.isNotEmpty() && selectedFolder == "All") {
                    item(span = { GridItemSpan(2) }) {
                        ContinueWatchingStrip(
                            items = continueWatching,
                            onPlay = { v ->
                                val idx = filtered.indexOfFirst { it.id == v.id }.coerceAtLeast(0)
                                onPlayVideo(filtered, idx)
                            }
                        )
                    }
                }
                itemsIndexed(filtered, key = { _, v -> v.id }) { index, video ->
                    VideoGridCard(
                        video = video,
                        state = playbackStates[video.id],
                        onClick = { onPlayVideo(filtered, index) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (continueWatching.isNotEmpty() && selectedFolder == "All") {
                    item {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            ContinueWatchingStrip(
                                items = continueWatching,
                                onPlay = { v ->
                                    val idx = filtered.indexOfFirst { it.id == v.id }.coerceAtLeast(0)
                                    onPlayVideo(filtered, idx)
                                }
                            )
                        }
                    }
                }
                itemsIndexed(filtered, key = { _, v -> v.id }) { index, video ->
                    VideoListRow(
                        video = video,
                        state = playbackStates[video.id],
                        onClick = { onPlayVideo(filtered, index) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingStrip(
    items: List<Pair<MediaItemEntity, PlaybackStateEntity>>,
    onPlay: (MediaItemEntity) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        SectionHeader(title = "Continue Watching", modifier = Modifier.padding(horizontal = 0.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.first.id }) { (video, state) ->
                val progress = if (video.duration > 0L) (state.position.toFloat() / video.duration).coerceIn(0f, 1f) else 0f
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .clickable { onPlay(video) },
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                            MediaArtwork(
                                uri = video.artworkUri,
                                isVideo = true,
                                cornerRadius = 0.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = LumoraCyan,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Resume at ${FormatUtils.formatDuration(state.position)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LumoraCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoGridCard(
    video: MediaItemEntity,
    state: PlaybackStateEntity?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val resLabel = FormatUtils.formatResolution(video.width, video.height)
    val progress = if (state != null && video.duration > 0L) (state.position.toFloat() / video.duration).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
                if (resLabel.isNotEmpty()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    ) {
                        Text(
                            text = resLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LumoraCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDuration(video.duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (progress > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                        color = LumoraViolet,
                        trackColor = Color.Transparent
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${video.folder} • ${FormatUtils.formatFileSize(video.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (video.isFavorite) "Remove Favorite" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = LumoraCoral
                                )
                            },
                            onClick = { menuExpanded = false; onToggleFavorite() }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Playlist") },
                            leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null) },
                            onClick = { menuExpanded = false; onAddToPlaylist() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    video: MediaItemEntity,
    state: PlaybackStateEntity?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(108.dp).aspectRatio(16f / 10f)) {
                MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDuration(video.duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val res = FormatUtils.formatResolution(video.width, video.height)
                Text(
                    text = listOfNotNull(video.folder, res.ifEmpty { null }, FormatUtils.formatFileSize(video.size)).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state != null && state.position > 2_000L) {
                    Text(
                        text = "Resume at ${FormatUtils.formatDuration(state.position)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LumoraCyan
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (video.isFavorite) LumoraCoral else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
