package com.lumora.media.ui.screens.downloads

import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.DownloadItemEntity
import com.lumora.media.files.ActiveTransferMetrics
import com.lumora.media.files.DownloadFolderTarget
import com.lumora.media.files.LinkDownloader
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.ObsidianInput
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils
import java.io.File

@Composable
fun DownloaderScreen(
    downloader: LinkDownloader,
    initialUrl: String = "",
    onOpenLocalFile: (Uri, String, String) -> Unit,
    onStreamUrl: (Uri, String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val downloads by downloader.downloads.collectAsState(initial = emptyList())
    val metrics by downloader.metrics.collectAsState()

    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var customName by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf(DownloadFolderTarget.AUTO) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Link Downloader", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                Text("Direct videos, audio, PDFs & any file URL", style = MaterialTheme.typography.labelSmall, color = XMuted)
            }
            if (downloads.any { it.status in listOf("COMPLETED", "FAILED", "CANCELED") }) {
                IconButton(onClick = { downloader.clearFinished() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear finished", tint = XMuted)
                }
            }
        }
        XHairline()

        LazyColumn(
            contentPadding = PaddingValues(bottom = 80.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Input Composer
            item {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it; inlineError = null },
                        label = { Text("Paste direct file or media URL") },
                        placeholder = { Text("https://example.com/movie.mp4", color = XMuted) },
                        leadingIcon = { Icon(Icons.Rounded.Link, null, tint = XBlue) },
                        trailingIcon = {
                            IconButton(onClick = {
                                val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    urlInput = pasted
                                    inlineError = null
                                }
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = Color.White)
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = XBlue,
                            unfocusedBorderColor = Color(0xFF2F3336),
                            focusedContainerColor = ObsidianInput,
                            unfocusedContainerColor = ObsidianInput,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Custom file name (optional)") },
                        placeholder = { Text("Auto-detected from link", color = XMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = XBlue,
                            unfocusedBorderColor = Color(0xFF2F3336),
                            focusedContainerColor = ObsidianInput,
                            unfocusedContainerColor = ObsidianInput,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Save destination pills
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DownloadFolderTarget.entries) { target ->
                            val selected = target == selectedTarget
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else Color(0xFF16181C))
                                    .border(0.6.dp, if (selected) Color.White else Color(0xFF2F3336), CircleShape)
                                    .clickable { selectedTarget = target }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    target.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.Black else Color.White
                                )
                            }
                        }
                    }

                    inlineError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = XHeart)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val res = downloader.enqueue(urlInput, customName.ifBlank { null }, selectedTarget)
                                res.onSuccess {
                                    urlInput = ""
                                    customName = ""
                                    inlineError = null
                                }.onFailure {
                                    inlineError = it.message ?: "Invalid link"
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val link = urlInput.trim()
                                if (!link.startsWith("http://") && !link.startsWith("https://")) {
                                    inlineError = "Enter a valid http:// or https:// media link to stream"
                                } else {
                                    val name = customName.ifBlank { Uri.parse(link).lastPathSegment ?: "Stream" }
                                    val isAudio = listOf(".mp3", ".flac", ".m4a", ".wav", ".ogg", ".opus").any { link.lowercase().contains(it) }
                                    onStreamUrl(Uri.parse(link), name, !isAudio)
                                }
                            },
                            modifier = Modifier.height(48.dp),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2F3336))
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = XBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stream", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        text = "Tip: Share any direct video, audio, or PDF link from your browser straight to Lumora. Saved files auto-appear in Videos, Music, or Files.",
                        style = MaterialTheme.typography.labelSmall,
                        color = XMuted
                    )
                }
                XHairline()
            }

            if (downloads.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Download,
                        title = "No downloads yet",
                        subtitle = "Paste any direct HTTP/HTTPS link above to download videos, music, PDFs, ZIPs, or documents at full speed."
                    )
                }
            } else {
                item {
                    Text(
                        "TRANSFERS (${downloads.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = XMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                items(downloads, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        metric = metrics[item.id],
                        onOpen = {
                            val file = File(item.localPath)
                            if (file.exists()) {
                                onOpenLocalFile(Uri.fromFile(file), item.fileName, item.mimeType)
                            }
                        },
                        onCancel = { downloader.cancel(item.id) },
                        onRetry = { downloader.retry(item) },
                        onDelete = { downloader.delete(item, deleteLocalFile = false) }
                    )
                    XHairline()
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItemEntity,
    metric: ActiveTransferMetrics?,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = when (item.category) {
        "VIDEO" -> Icons.Rounded.Movie
        "AUDIO" -> Icons.Rounded.MusicNote
        "PDF" -> Icons.Rounded.PictureAsPdf
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
    val statusColor = when (item.status) {
        "COMPLETED" -> XGreen
        "DOWNLOADING", "QUEUED" -> XBlue
        "FAILED" -> XHeart
        else -> XMuted
    }

    val progress = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.status == "COMPLETED", onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF16181C)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = statusColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.fileName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val metaText = when (item.status) {
                    "DOWNLOADING" -> {
                        val sizePart = if (item.totalBytes > 0L) {
                            "${FormatUtils.formatFileSize(item.downloadedBytes)} / ${FormatUtils.formatFileSize(item.totalBytes)}"
                        } else FormatUtils.formatFileSize(item.downloadedBytes)
                        val speedPart = metric?.bytesPerSecond?.takeIf { it > 0L }?.let { " · ${FormatUtils.formatFileSize(it)}/s" } ?: ""
                        val etaPart = metric?.etaSeconds?.takeIf { it >= 0L }?.let { " · ${FormatUtils.formatDuration(it * 1000L)} left" } ?: ""
                        "$sizePart$speedPart$etaPart"
                    }
                    "COMPLETED" -> "Saved · ${FormatUtils.formatFileSize(item.downloadedBytes)}"
                    "FAILED" -> item.errorMessage ?: "Failed"
                    "CANCELED" -> "Canceled"
                    else -> "Queued..."
                }
                Text(metaText, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = if (item.status == "FAILED") XHeart else XMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when (item.status) {
                "DOWNLOADING", "QUEUED" -> IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Cancel, "Cancel", tint = XMuted)
                }
                "FAILED", "CANCELED" -> {
                    IconButton(onClick = onRetry) { Icon(Icons.Rounded.Refresh, "Retry", tint = XBlue) }
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Remove", tint = XMuted) }
                }
                "COMPLETED" -> {
                    Icon(Icons.Rounded.CheckCircle, null, tint = XGreen, modifier = Modifier.size(18.dp))
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Remove entry", tint = XMuted, modifier = Modifier.size(18.dp)) }
                }
            }
        }
        if (item.status == "DOWNLOADING" || item.status == "QUEUED") {
            Spacer(Modifier.height(8.dp))
            if (item.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = XBlue,
                    trackColor = Color(0xFF2F3336)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = XBlue,
                    trackColor = Color(0xFF2F3336)
                )
            }
        }
    }
}
