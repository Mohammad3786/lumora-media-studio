package com.lumora.media.ui.screens.music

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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.EqualizerBarsIndicator
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet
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

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Music",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${tracks.size} tracks • ${albums.size} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Rounded.Search, contentDescription = "Search music")
            }
            IconButton(onClick = onOpenEqualizer) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = "Equalizer", tint = LumoraAmber)
            }
            IconButton(onClick = onPickExternalAudio) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open audio file")
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan music")
            }
        }

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = LumoraViolet)
        }

        if (!hasPermission && tracks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "Audio Permission Needed",
                subtitle = "Grant audio access to scan your FLAC, MP3, WAV, M4A, and Opus music collection.",
                actionLabel = "Grant Access",
                onAction = onRequestPermission
            )
            return@Column
        }

        if (tracks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "Your Music Library Is Empty",
                subtitle = "Rescan internal storage or open any audio file directly with Lumora.",
                actionLabel = "Open Audio File",
                onAction = onPickExternalAudio
            )
            return@Column
        }

        // Quick Play / Shuffle Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp)),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF281A52), Color(0xFF132C3B))
                        )
                    )
                    .border(1.dp, LumoraViolet.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hi-Fi Offline Playback",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Gapless queue • Equalizer • Lock screen",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Button(
                    onClick = { onShufflePlay(tracks) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LumoraViolet),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = LumoraViolet
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) LumoraViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (selectedTab) {
                0 -> itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackListRow(
                        track = track,
                        isCurrent = track.id == currentMediaId,
                        isPlaying = isPlaying && track.id == currentMediaId,
                        onClick = { onPlayTracks(tracks, index) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
                1 -> items(albums.entries.toList(), key = { it.key }) { (album, list) ->
                    GroupRowCard(
                        title = album,
                        subtitle = "${list.firstOrNull()?.artist ?: "Unknown"} • ${list.size} tracks",
                        artworkUri = list.firstNotNullOfOrNull { it.artworkUri },
                        icon = Icons.Rounded.Album,
                        onClick = { onPlayTracks(list, 0) }
                    )
                }
                2 -> items(artists.entries.toList(), key = { it.key }) { (artist, list) ->
                    GroupRowCard(
                        title = artist,
                        subtitle = "${list.size} tracks • ${list.map { it.album }.distinct().size} albums",
                        artworkUri = list.firstNotNullOfOrNull { it.artworkUri },
                        icon = Icons.Rounded.Person,
                        onClick = { onPlayTracks(list, 0) }
                    )
                }
                3 -> items(folders.entries.toList(), key = { it.key }) { (folder, list) ->
                    GroupRowCard(
                        title = folder,
                        subtitle = "${list.size} audio files",
                        artworkUri = null,
                        icon = Icons.Rounded.FolderOpen,
                        onClick = { onPlayTracks(list, 0) }
                    )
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (isCurrent) LumoraViolet.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        color = if (isCurrent) LumoraViolet.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                MediaArtwork(uri = track.artworkUri, isVideo = false, cornerRadius = 11.dp, modifier = Modifier.fillMaxSize())
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBarsIndicator(isPlaying = isPlaying, color = LumoraCyan)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrent) LumoraCyan else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${track.artist} • ${FormatUtils.formatDuration(track.duration)}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (track.isFavorite) LumoraCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun GroupRowCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaArtwork(
                uri = artworkUri,
                isVideo = false,
                placeholderIcon = icon,
                cornerRadius = 12.dp,
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(LumoraViolet.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play group", tint = LumoraViolet)
            }
        }
    }
}
