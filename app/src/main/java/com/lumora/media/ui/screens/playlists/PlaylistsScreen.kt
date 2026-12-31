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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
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
    var showSmartList by remember { mutableStateOf<String?>(null) }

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
            onDeletePlaylist = { onDeletePlaylist(activePlaylist.id); activePlaylistId = null }
        )
        return
    }

    if (showSmartList != null) {
        val list = if (showSmartList == "favorites") favorites else {
            playbackStates.values.sortedByDescending { it.lastPlayed }.mapNotNull { mediaMap[it.mediaId] }.take(40)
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

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 140.dp), modifier = Modifier.fillMaxSize()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("Playlists", style = MaterialTheme.typography.headlineMedium)
                    Text("${playlists.size} custom · ${favorites.size} favorites", style = MaterialTheme.typography.bodySmall, color = XMuted)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmartTile("Favorites", "${favorites.size} items", Icons.Rounded.Favorite, XHeart, Modifier.weight(1f)) { showSmartList = "favorites" }
                    SmartTile("Recent", "$recentCount played", Icons.Rounded.History, XBlue, Modifier.weight(1f)) { showSmartList = "recent" }
                }
                Spacer(Modifier.height(10.dp))
                XHairline()
                SectionHeader("Your playlists")
            }

            if (playlists.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = "No custom playlists",
                        subtitle = "Mix videos and music into unified playlists and reorder freely.",
                        actionLabel = "Create playlist",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(playlists, key = { it.id }) { pl ->
                    val count = entries.count { it.playlistId == pl.id }
                    val firstArt = entries.firstOrNull { it.playlistId == pl.id }?.let { mediaMap[it.mediaId]?.artworkUri }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activePlaylistId = pl.id }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaArtwork(uri = firstArt, isVideo = false, placeholderIcon = Icons.AutoMirrored.Rounded.QueueMusic, cornerRadius = 8.dp, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$count items${if (pl.description.isNotBlank()) " · ${pl.description}" else ""}", style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1)
                        }
                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = XMuted)
                        }
                    }
                    XHairline()
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            shape = CircleShape,
            containerColor = XBlue,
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
            containerColor = ObsidianCard,
            title = { Text("Create Playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) { onCreatePlaylist(name, desc); showCreateDialog = false }
                }) { Text("Create", color = XBlue) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SmartTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF16181C))
            .border(0.6.dp, Color(0xFF2F3336), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = XMuted)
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
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = XMuted)
            }
            if (items.isNotEmpty()) {
                IconButton(onClick = { onPlayAt(0) }) { Icon(Icons.Rounded.PlayArrow, "Play all", tint = XBlue) }
            }
            if (onDeletePlaylist != null) {
                IconButton(onClick = onDeletePlaylist) { Icon(Icons.Rounded.Delete, "Delete playlist", tint = XHeart) }
            }
        }
        XHairline()
        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = "Playlist is empty",
                subtitle = "Tap the playlist icon next to any video or song to add it here."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
                itemsIndexed(items, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayAt(idx) }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaArtwork(uri = item.artworkUri, isVideo = item.type == MediaKind.VIDEO.name, cornerRadius = 8.dp, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.artist} · ${FormatUtils.formatDuration(item.duration)}", style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1)
                        }
                        if (canReorder) {
                            IconButton(onClick = { onMoveUp(idx) }, modifier = Modifier.size(30.dp), enabled = idx > 0) {
                                Icon(Icons.Rounded.ArrowUpward, "Up", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onMoveDown(idx) }, modifier = Modifier.size(30.dp), enabled = idx < items.lastIndex) {
                                Icon(Icons.Rounded.ArrowDownward, "Down", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onRemove(item) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.RemoveCircleOutline, "Remove", tint = XHeart, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    XHairline()
                }
            }
        }
    }
}
