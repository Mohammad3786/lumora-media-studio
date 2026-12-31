package com.lumora.media.ui.screens.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.lumora.media.data.db.PlaylistEntity
import com.lumora.media.data.db.PlaylistEntryEntity
import com.lumora.media.data.model.MediaKind
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.components.SectionHeader
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet
import com.lumora.media.util.FormatUtils

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    entries: List<PlaylistEntryEntity>,
    allMedia: List<MediaItemEntity>,
    favorites: List<MediaItemEntity>,
    playbackStates: Map<String, PlaybackStateEntity>,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onMoveItem: (Long, List<String>, Int, Int) -> Unit,
    onPlayMedia: (List<MediaItemEntity>, Int) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var activePlaylistId by remember { mutableStateOf<Long?>(null) }
    var showSmartList by remember { mutableStateOf<String?>(null) } // "favorites" or "recent"

    val mediaMap = remember(allMedia) { allMedia.associateBy { it.id } }

    val activePlaylist = playlists.firstOrNull { it.id == activePlaylistId }
    if (activePlaylist != null) {
        val orderedIds = entries.filter { it.playlistId == activePlaylist.id }.sortedBy { it.order }.map { it.mediaId }
        val items = orderedIds.mapNotNull { mediaMap[it] }
        PlaylistDetailView(
            title = activePlaylist.name,
            subtitle = "${items.size} items",
            items = items,
            canReorder = true,
            onBack = { activePlaylistId = null },
            onPlayAt = { idx -> onPlayMedia(items, idx) },
            onMoveUp = { idx -> if (idx > 0) onMoveItem(activePlaylist.id, orderedIds, idx, idx - 1) },
            onMoveDown = { idx -> if (idx < items.lastIndex) onMoveItem(activePlaylist.id, orderedIds, idx, idx + 1) },
            onRemove = { item -> onRemoveFromPlaylist(activePlaylist.id, item.id) },
            onDeletePlaylist = {
                onDeletePlaylist(activePlaylist.id)
                activePlaylistId = null
            }
        )
        return
    }

    if (showSmartList != null) {
        val list = if (showSmartList == "favorites") favorites else {
            playbackStates.values
                .sortedByDescending { it.lastPlayed }
                .mapNotNull { mediaMap[it.mediaId] }
                .take(40)
        }
        PlaylistDetailView(
            title = if (showSmartList == "favorites") "Favorites" else "Recently Played",
            subtitle = "${list.size} items",
            items = list,
            canReorder = false,
            onBack = { showSmartList = null },
            onPlayAt = { idx -> onPlayMedia(list, idx) },
            onMoveUp = {},
            onMoveDown = {},
            onRemove = {},
            onDeletePlaylist = null
        )
        return
    }

    val recentCount = playbackStates.values.count { mediaMap.containsKey(it.mediaId) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    Text("Playlists", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${playlists.size} custom • ${favorites.size} favorites",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmartPlaylistCard(
                        title = "Favorites",
                        subtitle = "${favorites.size} items",
                        icon = Icons.Rounded.Favorite,
                        gradient = Brush.linearGradient(listOf(Color(0xFF4F1D3A), Color(0xFF281833))),
                        accent = LumoraCoral,
                        onClick = { showSmartList = "favorites" },
                        modifier = Modifier.weight(1f)
                    )
                    SmartPlaylistCard(
                        title = "Recent",
                        subtitle = "$recentCount played",
                        icon = Icons.Rounded.History,
                        gradient = Brush.linearGradient(listOf(Color(0xFF143542), Color(0xFF182238))),
                        accent = LumoraCyan,
                        onClick = { showSmartList = "recent" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SectionHeader(title = "Your Playlists")
            }

            if (playlists.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.QueueMusic,
                        title = "No Custom Playlists Yet",
                        subtitle = "Mix videos and music into unified playlists, then reorder or play them seamlessly.",
                        actionLabel = "Create Playlist",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(playlists, key = { it.id }) { pl ->
                    val count = entries.count { it.playlistId == pl.id }
                    val firstArt = entries.firstOrNull { it.playlistId == pl.id }?.let { mediaMap[it.mediaId]?.artworkUri }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { activePlaylistId = pl.id },
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaArtwork(
                                uri = firstArt,
                                isVideo = false,
                                placeholderIcon = Icons.Rounded.QueueMusic,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "$count items${if (pl.description.isNotBlank()) " • ${pl.description}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = LumoraCoral.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = LumoraViolet,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "New Playlist")
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name, desc)
                            showCreateDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SmartPlaylistCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: Brush,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.background(gradient).padding(16.dp)) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun PlaylistDetailView(
    title: String,
    subtitle: String,
    items: List<MediaItemEntity>,
    canReorder: Boolean,
    onBack: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (MediaItemEntity) -> Unit,
    onDeletePlaylist: (() -> Unit)?
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (items.isNotEmpty()) {
                IconButton(onClick = { onPlayAt(0) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", tint = LumoraCyan)
                }
            }
            if (onDeletePlaylist != null) {
                IconButton(onClick = onDeletePlaylist) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = LumoraCoral)
                }
            }
        }
        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.QueueMusic,
                title = "Playlist Is Empty",
                subtitle = "Tap the playlist icon next to any video or song to add it here."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(items, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { onPlayAt(idx) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaArtwork(
                            uri = item.artworkUri,
                            isVideo = item.type == MediaKind.VIDEO.name,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.artist} • ${FormatUtils.formatDuration(item.duration)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (canReorder) {
                            IconButton(onClick = { onMoveUp(idx) }, modifier = Modifier.size(30.dp), enabled = idx > 0) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onMoveDown(idx) }, modifier = Modifier.size(30.dp), enabled = idx < items.lastIndex) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onRemove(item) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove", tint = LumoraCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
