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
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.lumora.media.ui.theme.XGold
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
    onOpenDownloader: () -> Unit,
    onPickExternalVideo: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayVideo: (List<MediaItemEntity>, Int) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onAddToPlaylist: (MediaItemEntity) -> Unit,
    onCreateFolder: (String) -> Unit,
    onMoveVideoToFolder: (MediaItemEntity, String) -> Unit
) {
    // 0 = All Videos, 1 = Folders (real cover cards!), 2 = Recent
    var sectionTab by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var moveTargetVideo by remember { mutableStateOf<MediaItemEntity?>(null) }

    val folderGroups = remember(videos) {
        videos.groupBy { it.folder.ifBlank { "Videos" } }.toSortedMap()
    }
    val allFolderNames = remember(folderGroups) { folderGroups.keys.toList() }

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
        }.sortedByDescending { it.second.lastPlayed }.take(10)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // X-Style Header: Search Pill + Download + Pick + Sort + Layout + Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            XSearchPill(
                placeholder = if (videos.isEmpty()) "Search videos..." else "Search ${videos.size} videos...",
                onClick = onOpenSearch,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenDownloader, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Download, contentDescription = "Download by link", tint = XBlue)
            }
            IconButton(onClick = onPickExternalVideo, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open video file", tint = MaterialTheme.colorScheme.onBackground)
            }
            Box {
                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = ObsidianCard) {
                    SortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text("${opt.label}${if (opt == sortOption) "  ✓" else ""}") },
                            onClick = { onChangeSort(opt); showSortMenu = false }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("New Folder...") },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = XBlue) },
                        onClick = { showSortMenu = false; showCreateFolderDialog = true }
                    )
                }
            }
            IconButton(onClick = onToggleGridMode, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (gridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle layout",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        // X Underline Section Tabs: Videos | Folders | Recent
        XUnderlineTabRow(
            tabs = listOf("Videos (${videos.size})", "Folders (${folderGroups.size})", "Recent"),
            selectedIndex = sectionTab,
            onSelect = { idx ->
                sectionTab = idx
                if (idx == 0) onSelectFolder("All")
            }
        )

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = XBlue, trackColor = Color.Transparent)
        }

        if (!hasPermission && videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = "Storage access needed",
                subtitle = "Allow media permission so Lumora can show all your video thumbnails, names, and folders immediately.",
                actionLabel = "Grant access",
                onAction = onRequestPermission
            )
            return@Column
        }

        if (videos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.VideoLibrary,
                title = if (isScanning) "Scanning internal storage..." else "No videos found yet",
                subtitle = "Tap Refresh to scan all folders (Movies, DCIM, Downloads, WhatsApp, Telegram), open a file, or download a video by link.",
                actionLabel = if (isScanning) "Open video file" else "Rescan now",
                onAction = if (isScanning) onPickExternalVideo else onRefresh
            )
            return@Column
        }

        // Active folder back pill when browsing inside a specific folder
        if (sectionTab == 0 && selectedFolder != "All") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1116))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, tint = XGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(selectedFolder, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("  · ${filtered.size} videos", style = MaterialTheme.typography.bodySmall, color = XMuted)
                }
                Text(
                    "Show all",
                    style = MaterialTheme.typography.labelLarge,
                    color = XBlue,
                    modifier = Modifier.clickable { onSelectFolder("All") }.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            XHairline()
        }

        when (sectionTab) {
            // ── FOLDERS TAB (real thumbnail cards + create folder!) ──
            1 -> {
                LazyColumn(contentPadding = PaddingValues(bottom = 140.dp), modifier = Modifier.fillMaxSize()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCreateFolderDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF16181C))
                                    .border(0.6.dp, XBlue.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, null, tint = XBlue, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Create new folder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = XBlue)
                                Text("Organize videos into Movies/your folder", style = MaterialTheme.typography.bodySmall, color = XMuted)
                            }
                        }
                        XHairline()
                    }
                    items(folderGroups.entries.toList(), key = { it.key }) { (folderName, items) ->
                        val coverUri = items.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                        val totalSize = items.sumOf { it.size }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFolder(folderName)
                                    sectionTab = 0
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(86.dp).aspectRatio(16f / 10f)) {
                                MediaArtwork(uri = coverUri, isVideo = true, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.82f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("${items.size}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folderName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${items.size} video${if (items.size == 1) "" else "s"} · ${FormatUtils.formatFileSize(totalSize)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = XMuted
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Open folder", tint = XMuted)
                        }
                        XHairline()
                    }
                }
            }

            // ── RECENT TAB ──
            2 -> {
                if (continueWatching.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.PlayArrow,
                        title = "No recent videos yet",
                        subtitle = "Videos you start watching will appear here with instant resume timestamps."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
                        itemsIndexed(continueWatching, key = { _, p -> p.first.id }) { _, (video, state) ->
                            VideoFeedRow(
                                video = video,
                                state = state,
                                onClick = { onPlayVideo(videos, videos.indexOfFirst { it.id == video.id }.coerceAtLeast(0)) },
                                onToggleFavorite = { onToggleFavorite(video) },
                                onAddToPlaylist = { onAddToPlaylist(video) },
                                onMoveToFolder = { moveTargetVideo = video }
                            )
                            XHairline()
                        }
                    }
                }
            }

            // ── ALL VIDEOS TAB (Thumbnails + Names immediately visible!) ──
            else -> {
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
                                onAddToPlaylist = { onAddToPlaylist(video) },
                                onMoveToFolder = { moveTargetVideo = video }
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
                                onAddToPlaylist = { onAddToPlaylist(video) },
                                onMoveToFolder = { moveTargetVideo = video }
                            )
                            XHairline()
                        }
                    }
                }
            }
        }
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Create Video Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name (e.g. Movies, Study, Clips)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreateFolder(FormatUtils.sanitizeFileName(name))
                        showCreateFolderDialog = false
                    }
                }) { Text("Create", color = XBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Move Video to Folder Dialog
    moveTargetVideo?.let { video ->
        var customFolder by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { moveTargetVideo = null },
            containerColor = ObsidianCard,
            title = { Text("Move to Folder", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(video.title, style = MaterialTheme.typography.labelMedium, color = XMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    OutlinedTextField(
                        value = customFolder,
                        onValueChange = { customFolder = it },
                        label = { Text("New or target folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (allFolderNames.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allFolderNames.take(8)) { fname ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF202327))
                                        .clickable {
                                            onMoveVideoToFolder(video, fname)
                                            moveTargetVideo = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(fname, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (customFolder.isNotBlank()) {
                        onMoveVideoToFolder(video, FormatUtils.sanitizeFileName(customFolder))
                        moveTargetVideo = null
                    }
                }) { Text("Move", color = XBlue) }
            },
            dismissButton = {
                TextButton(onClick = { moveTargetVideo = null }) { Text("Cancel") }
            }
        )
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
                Column(modifier = Modifier.width(206.dp).clickable { onPlay(video) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.6.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    ) {
                        MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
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
                    Text("Resume ${FormatUtils.formatDuration(state.position)}", style = MaterialTheme.typography.labelSmall, color = XBlue)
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
    onAddToPlaylist: () -> Unit,
    onMoveToFolder: () -> Unit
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
            if (video.duration > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        FormatUtils.formatDuration(video.duration),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White
                    )
                }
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
                Text(video.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                    DropdownMenuItem(
                        text = { Text("Move to folder") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, tint = XGold) },
                        onClick = { menuExpanded = false; onMoveToFolder() }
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
    onAddToPlaylist: () -> Unit,
    onMoveToFolder: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(114.dp).aspectRatio(16f / 10f)) {
            MediaArtwork(uri = video.artworkUri, isVideo = true, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
            if (video.duration > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        FormatUtils.formatDuration(video.duration),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White
                    )
                }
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
        IconButton(onClick = onMoveToFolder, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = "Move to folder", tint = XMuted, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
            Icon(
                if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (video.isFavorite) XHeart else XMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Playlist", tint = XMuted, modifier = Modifier.size(19.dp))
        }
    }
}
