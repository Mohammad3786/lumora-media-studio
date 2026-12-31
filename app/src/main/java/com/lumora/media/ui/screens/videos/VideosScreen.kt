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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.db.PlaybackStateEntity
import com.lumora.media.data.model.SortOption
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.components.XSearchPill
import com.lumora.media.ui.components.XUnderlineTabRow
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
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

    val folders = remember(videos) { listOf("All") + videos.map { it.folder }.distinct().sorted() }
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
        videos.mapNotNull { v ->
            val st = playbackStates[v.id]
            if (st != null && st.position > 2_000L) v to st else null
        }.sortedByDescending { it.second.lastPlayed }.take(8)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // X-Style Top Header + Search Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            XSearchPill(
                placeholder = "Search ${videos.size} videos...",
                onClick = onOpenSearch,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onPickExternalVideo) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open video file", tint = MaterialTheme.colorScheme.onBackground)
            }
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = ObsidianCard) {
                    SortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text("${opt.label}${if (opt == sortOption) "  ✓" else ""}") },
                            onClick = { onChangeSort(opt); showSortMenu = false }
                        )
                    }
                }
            }
            IconButton(onClick = onToggleGridMode) {
                Icon(
                    imageVector = if (gridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle layout",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        // X Underline Folder Tabs
        val topTabs = remember(folders) { folders.take(5) }
        val activeTabIdx = topTabs.indexOf(selectedFolder).coerceAtLeast(0)
        XUnderlineTabRow(
            tabs = topTabs,
            selectedIndex = activeTabIdx,
            onSelect = { idx -> onSelectFolder(topTabs[idx]) }
        )

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = XBlue, trackColor = Color.Transparent)
        }

        if (!hasPermission && videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = "Storage access needed",
                subtitle = "Allow media permission to index local movies, clips, and folders.",
                actionLabel = "Grant access",
                onAction = onRequestPermission
            )
            return@Column
        }

        if (videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = "No videos found",
                subtitle = "Tap refresh to scan internal storage, or open any MKV/MP4/WebM directly.",
                actionLabel = "Open video file",
                onAction = onPickExternalVideo
            )
            return@Column
        }

        if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (continueWatching.isNotEmpty() && selectedFolder == "All") {
                    item(span = { GridItemSpan(2) }) {
                        ContinueWatchingStrip(
                            items = continueWatching,
                            onPlay = { v -> onPlayVideo(filtered, filtered.indexOfFirst { it.id == v.id }.coerceAtLeast(0)) }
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
            LazyColumn(contentPadding = PaddingValues(bottom = 140.dp), modifier = Modifier.fillMaxSize()) {
                if (continueWatching.isNotEmpty() && selectedFolder == "All") {
                    item {
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                            ContinueWatchingStrip(
                                items = continueWatching,
                                onPlay = { v -> onPlayVideo(filtered, filtered.indexOfFirst { it.id == v.id }.coerceAtLeast(0)) }
                            )
                        }
                        XHairline()
                    }
                }
                itemsIndexed(filtered, key = { _, v -> v.id }) { index, video ->
                    VideoFeedRow(
                        video = video,
                        state = playbackStates[video.id],
                        onClick = { onPlayVideo(filtered, index) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) }
                    )
                    XHairline()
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
    Column(modifier = Modifier.padding(bottom = 4.dp)) {
        Text(
            text = "Continue watching",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.first.id }) { (video, state) ->
                val progress = if (video.duration > 0L) (state.position.toFloat() / video.duration).coerceIn(0f, 1f) else 0f
                Column(
                    modifier = Modifier
                        .width(210.dp)
                        .clickable { onPlay(video) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.6.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    ) {
                        MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 12.dp, modifier = Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(1.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.5.dp),
                            color = XBlue,
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Resume ${FormatUtils.formatDuration(state.position)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = XBlue
                    )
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

    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(10.dp))
                .border(0.6.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
        ) {
            MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
            if (resLabel.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(resLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    FormatUtils.formatDuration(video.duration),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White
                )
            }
            if (progress > 0.02f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.5.dp),
                    color = XBlue,
                    trackColor = Color.Transparent
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${video.folder} · ${FormatUtils.formatFileSize(video.size)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = XMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = XMuted, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, containerColor = ObsidianCard) {
                    DropdownMenuItem(
                        text = { Text(if (video.isFavorite) "Remove favorite" else "Favorite") },
                        leadingIcon = { Icon(if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = XHeart) },
                        onClick = { menuExpanded = false; onToggleFavorite() }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to playlist") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        onClick = { menuExpanded = false; onAddToPlaylist() }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoFeedRow(
    video: MediaItemEntity,
    state: PlaybackStateEntity?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(114.dp).aspectRatio(16f / 10f)) {
            MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    FormatUtils.formatDuration(video.duration),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(video.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            val res = FormatUtils.formatResolution(video.width, video.height)
            Text(
                listOfNotNull(video.folder, res.ifEmpty { null }, FormatUtils.formatFileSize(video.size)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = XMuted,
                maxLines = 1
            )
            if (state != null && state.position > 2_000L) {
                Text("Resume ${FormatUtils.formatDuration(state.position)}", style = MaterialTheme.typography.labelSmall, color = XBlue)
            }
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(
                if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (video.isFavorite) XHeart else XMuted,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Playlist", tint = XMuted, modifier = Modifier.size(20.dp))
        }
    }
}
