package com.lumora.media.ui.screens.search

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.MediaItemEntity
import com.lumora.media.data.model.LocalFileItem
import com.lumora.media.data.model.MediaKind
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.MediaArtwork
import com.lumora.media.ui.components.SectionHeader
import com.lumora.media.ui.components.fileCategoryStyle
import com.lumora.media.util.FormatUtils

@Composable
fun SearchScreen(
    allMedia: List<MediaItemEntity>,
    allFiles: List<LocalFileItem>,
    onPlayMedia: (List<MediaItemEntity>, Int) -> Unit,
    onOpenFile: (Uri, String, String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matchedMedia = remember(q, allMedia) {
        if (q.isEmpty()) emptyList() else allMedia.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.folder.lowercase().contains(q)
        }
    }
    val matchedFiles = remember(q, allFiles) {
        if (q.isEmpty()) emptyList() else allFiles.filter {
            it.name.lowercase().contains(q) || it.extension.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search videos, music, PDFs & files...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
        }

        if (q.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Search,
                title = "Unified Instant Search",
                subtitle = "Find any movie, song, artist, PDF, note, JSON, or archive across your entire device."
            )
        } else if (matchedMedia.isEmpty() && matchedFiles.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Search,
                title = "No Matches Found",
                subtitle = "Try a different keyword for \"$query\"."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchedMedia.isNotEmpty()) {
                    item { SectionHeader("Media (${matchedMedia.size})") }
                    items(matchedMedia, key = { it.id }) { item ->
                        val idx = matchedMedia.indexOf(item)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPlayMedia(matchedMedia, idx) },
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                MediaArtwork(
                                    uri = item.artworkUri,
                                    isVideo = item.type == MediaKind.VIDEO.name,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${item.type.lowercase().replaceFirstChar { it.uppercase() }} • ${item.artist} • ${FormatUtils.formatDuration(item.duration)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (matchedFiles.isNotEmpty()) {
                    item { SectionHeader("Files & PDFs (${matchedFiles.size})") }
                    items(matchedFiles, key = { it.path }) { file ->
                        val (icon, tint) = fileCategoryStyle(file.category)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenFile(Uri.parse(file.uriString), file.name, file.mimeType) },
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${file.extension.uppercase()} • ${FormatUtils.formatFileSize(file.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
