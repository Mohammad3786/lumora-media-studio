package com.lumora.media.ui.screens.music

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.EqualizerBarsIndicator
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.components.XSearchPill
import com.lumora.media.ui.components.XUnderlineTabRow
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils

@Composable
fun MusicScreen(
    tracks: List<MediaItemEntity>,
    currentMediaId: String?,
    isPlaying: Boolean,
    isScanning: Boolean,
    hasPermission: Boolean,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onPickExternalAudio: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayTracks: (List<MediaItemEntity>, Int) -> Unit,
    onShufflePlay: (List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onAddToPlaylist: (MediaItemEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Songs", "Albums", "Artists", "Folders")

    val albums = remember(tracks) { tracks.groupBy { it.album }.toSortedMap() }
    val artists = remember(tracks) { tracks.groupBy { it.artist }.toSortedMap() }
    val folders = remember(tracks) { tracks.groupBy { it.folder }.toSortedMap() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // X-Style Top Search Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            XSearchPill(
                placeholder = "Search ${tracks.size} songs...",
                onClick = onOpenSearch,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenEqualizer) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = "Equalizer", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onPickExternalAudio) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open audio file", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        XUnderlineTabRow(tabs = tabs, selectedIndex = selectedTab, onSelect = { selectedTab = it })

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = XBlue, trackColor = Color.Transparent)
        }

        if (!hasPermission && tracks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "Audio access needed",
                subtitle = "Grant permission to scan FLAC, MP3, WAV, M4A, and Opus tracks.",
                actionLabel = "Grant access",
                onAction = onRequestPermission
            )
            return@Column
        }

        if (tracks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "No music found",
                subtitle = "Rescan internal storage or open any audio file directly.",
                actionLabel = "Open audio file",
                onAction = onPickExternalAudio
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 140.dp), modifier = Modifier.fillMaxSize()) {
            if (selectedTab == 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onShufflePlay(tracks) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("All tracks", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                            Text("${tracks.size} songs · ${albums.size} albums", style = MaterialTheme.typography.bodySmall, color = XMuted)
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", style = MaterialTheme.typography.labelLarge, color = Color.Black)
                        }
                    }
                    XHairline()
                }
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackListRow(
                        track = track,
                        isCurrent = track.id == currentMediaId,
                        isPlaying = isPlaying && track.id == currentMediaId,
                        onClick = { onPlayTracks(tracks, index) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                    XHairline()
                }
            }
            if (selectedTab == 1) {
                items(albums.entries.toList(), key = { it.key }) { (album, list) ->
                    GroupFeedRow(album, "${list.firstOrNull()?.artist ?: "Unknown"} · ${list.size} tracks", list.firstNotNullOfOrNull { it.artworkUri }, Icons.Rounded.Album) {
                        onPlayTracks(list, 0)
                    }
                    XHairline()
                }
            }
            if (selectedTab == 2) {
                items(artists.entries.toList(), key = { it.key }) { (artist, list) ->
                    GroupFeedRow(artist, "${list.size} tracks · ${list.map { it.album }.distinct().size} albums", list.firstNotNullOfOrNull { it.artworkUri }, Icons.Rounded.Person) {
                        onPlayTracks(list, 0)
                    }
                    XHairline()
                }
            }
            if (selectedTab == 3) {
                items(folders.entries.toList(), key = { it.key }) { (folder, list) ->
                    GroupFeedRow(folder, "${list.size} audio files", null, Icons.Rounded.FolderOpen) {
                        onPlayTracks(list, 0)
                    }
                    XHairline()
                }
            }
        }
    }
}

@Composable
fun TrackListRow(
    track: MediaItemEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) Color(0xFF0A1620) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(46.dp)) {
            MediaArtwork(uri = track.artworkUri, isVideo = false, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
            if (isCurrent) {
                Box(
                    modifier = Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBarsIndicator(isPlaying = isPlaying, color = XBlue)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isCurrent) XBlue else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(" · ${FormatUtils.formatDuration(track.duration)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = XMuted)
            }
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorite", tint = if (track.isFavorite) XHeart else XMuted, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", tint = XMuted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun GroupFeedRow(
    title: String,
    subtitle: String,
    artworkUri: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaArtwork(uri = artworkUri, isVideo = false, placeholderIcon = icon, cornerRadius = 8.dp, modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = XMuted)
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
