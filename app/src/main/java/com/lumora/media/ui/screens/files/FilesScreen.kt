package com.lumora.media.ui.screens.files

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumora.media.data.db.RecentFileEntity
import com.lumora.media.data.model.FileCategory
import com.lumora.media.data.model.LocalFileItem
import com.lumora.media.files.FileUtils
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.components.SectionHeader
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.components.XSearchPill
import com.lumora.media.ui.components.XUnderlineTabRow
import com.lumora.media.ui.components.fileCategoryStyle
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils
import java.io.File

@Composable
fun FilesScreen(
    scannedFiles: List<LocalFileItem>,
    directoryItems: List<LocalFileItem>,
    recentFiles: List<RecentFileEntity>,
    selectedCategory: FileCategory,
    browseMode: Boolean,
    currentDir: File,
    isLoading: Boolean,
    hasAllFilesAccess: Boolean,
    onSetBrowseMode: (Boolean) -> Unit,
    onSelectCategory: (FileCategory) -> Unit,
    onRefresh: () -> Unit,
    onOpenDirectory: (File) -> Unit,
    onNavigateUp: () -> Unit,
    onOpenFile: (Uri, String, String) -> Unit,
    onPickSystemFile: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenSearch: () -> Unit,
    onCreateFile: (String, String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFile: (String, String) -> Unit,
    onDeleteFile: (String) -> Unit
) {
    val context = LocalContext.current
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LocalFileItem?>(null) }

    val categories = listOf(FileCategory.ALL, FileCategory.PDF, FileCategory.TEXT, FileCategory.DOCS, FileCategory.IMAGE, FileCategory.ARCHIVE, FileCategory.OTHER)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // X-Style Search Bar Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                XSearchPill(
                    placeholder = if (browseMode) currentDir.name.ifBlank { "Internal Storage" } else "Search PDFs & files...",
                    onClick = onOpenSearch,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPickSystemFile) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Pick file", tint = XBlue)
                }
                if (browseMode) {
                    IconButton(onClick = { showCreateFolderDialog = true }) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder")
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
            }

            // X Underline Tabs: Documents | Internal Storage
            XUnderlineTabRow(
                tabs = listOf("Documents", "Internal Storage"),
                selectedIndex = if (browseMode) 1 else 0,
                onSelect = { idx -> onSetBrowseMode(idx == 1) }
            )

            if (!hasAllFilesAccess) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1A0E14))
                        .clickable(onClick = onRequestAllFilesAccess)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Storage, null, tint = XHeart, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Enable All Files Access to edit & save across storage.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), color = Color.White)
                    Text("Allow", style = MaterialTheme.typography.labelLarge, color = XBlue)
                }
                XHairline()
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = XBlue, trackColor = Color.Transparent)
            }

            if (browseMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateUp, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = XBlue)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(currentDir.absolutePath, style = MaterialTheme.typography.labelMedium, color = XMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                XHairline()

                if (directoryItems.isEmpty() && !isLoading) {
                    EmptyStateCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Folder restricted or empty",
                        subtitle = "Enable All Files Access or open any file with the system picker.",
                        actionLabel = "Pick file",
                        onAction = onPickSystemFile
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 150.dp), modifier = Modifier.fillMaxSize()) {
                        items(directoryItems, key = { it.path }) { item ->
                            FileFeedRow(
                                item = item,
                                onClick = {
                                    if (item.isDirectory) onOpenDirectory(File(item.path))
                                    else onOpenFile(Uri.parse(item.uriString), item.name, item.mimeType)
                                },
                                onRename = { renameTarget = item },
                                onDelete = { onDeleteFile(item.path) },
                                onShare = { FileUtils.shareUri(context, Uri.parse(item.uriString), item.mimeType) },
                                onOpenExternal = { FileUtils.openWithExternalApp(context, Uri.parse(item.uriString), item.mimeType) }
                            )
                            XHairline()
                        }
                    }
                }
            } else {
                // Minimal pill filter strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        val selected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color(0xFF16181C))
                                .border(0.6.dp, if (selected) Color.White else Color(0xFF2F3336), CircleShape)
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.Black else Color.White
                            )
                        }
                    }
                }
                XHairline()

                LazyColumn(contentPadding = PaddingValues(bottom = 150.dp), modifier = Modifier.fillMaxSize()) {
                    if (recentFiles.isNotEmpty() && selectedCategory == FileCategory.ALL) {
                        item {
                            SectionHeader("Recently opened")
                            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(recentFiles.take(8), key = { it.uri }) { rec ->
                                    val cat = runCatching { FileCategory.valueOf(rec.category) }.getOrDefault(FileCategory.OTHER)
                                    val (icon, tint) = fileCategoryStyle(cat)
                                    Column(
                                        modifier = Modifier
                                            .width(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF16181C))
                                            .border(0.6.dp, Color(0xFF2F3336), RoundedCornerShape(12.dp))
                                            .clickable { onOpenFile(Uri.parse(rec.uri), rec.name, rec.mimeType) }
                                            .padding(12.dp)
                                    ) {
                                        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(rec.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(FormatUtils.formatFileSize(rec.size), style = MaterialTheme.typography.labelSmall, color = XMuted)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            XHairline()
                        }
                    }

                    if (scannedFiles.isEmpty() && !isLoading) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PictureAsPdf,
                                title = "No files in this category",
                                subtitle = "Create a note, JSON, or Markdown file, or open any PDF from storage.",
                                actionLabel = "Open any file",
                                onAction = onPickSystemFile
                            )
                        }
                    } else {
                        items(scannedFiles, key = { it.path }) { item ->
                            FileFeedRow(
                                item = item,
                                onClick = { onOpenFile(Uri.parse(item.uriString), item.name, item.mimeType) },
                                onRename = { renameTarget = item },
                                onDelete = { onDeleteFile(item.path) },
                                onShare = { FileUtils.shareUri(context, Uri.parse(item.uriString), item.mimeType) },
                                onOpenExternal = { FileUtils.openWithExternalApp(context, Uri.parse(item.uriString), item.mimeType) }
                            )
                            XHairline()
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateFileDialog = true },
            shape = CircleShape,
            containerColor = XBlue,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 148.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new file")
        }
    }

    if (showCreateFileDialog) {
        CreateFileDialog(
            onDismiss = { showCreateFileDialog = false },
            onCreate = { name, template -> showCreateFileDialog = false; onCreateFile(name, template) }
        )
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = ObsidianCard,
            title = { Text("New Folder") },
            text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (folderName.isNotBlank()) { onCreateFolder(FormatUtils.sanitizeFileName(folderName)); showCreateFolderDialog = false }
                }) { Text("Create", color = XBlue) }
            },
            dismissButton = { TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = ObsidianCard,
            title = { Text("Rename") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("New name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) { onRenameFile(target.path, newName.trim()); renameTarget = null }
                }) { Text("Rename", color = XBlue) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FileFeedRow(
    item: LocalFileItem,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val (icon, accent) = fileCategoryStyle(item.category, item.isDirectory)
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subtitle = if (item.isDirectory) "${item.childCount} items · ${FormatUtils.formatDate(item.lastModifiedMs)}"
            else listOf(item.extension.uppercase().ifEmpty { "FILE" }, FormatUtils.formatFileSize(item.sizeBytes), FormatUtils.formatDate(item.lastModifiedMs)).joinToString(" · ")
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = XMuted, maxLines = 1)
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = XMuted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ObsidianCard) {
                if (!item.isDirectory) {
                    DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = { menuOpen = false; onShare() })
                    DropdownMenuItem(text = { Text("Open With...") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) }, onClick = { menuOpen = false; onOpenExternal() })
                }
                DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) }, onClick = { menuOpen = false; onRename() })
                DropdownMenuItem(text = { Text("Delete", color = XHeart) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = XHeart) }, onClick = { menuOpen = false; onDelete() })
            }
        }
    }
}

@Composable
private fun CreateFileDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("notes") }
    var selectedExt by remember { mutableStateOf("md") }
    val extensions = listOf("md", "txt", "json", "csv", "html", "srt")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Create New File", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("File name") },
                    singleLine = true,
                    trailingIcon = { Text(".$selectedExt", modifier = Modifier.padding(end = 8.dp), color = XBlue) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(extensions) { ext ->
                        FilterChip(selected = selectedExt == ext, onClick = { selectedExt = ext }, label = { Text(".$ext") })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clean = FormatUtils.sanitizeFileName(name)
                val fullName = if (clean.contains('.')) clean else "$clean.$selectedExt"
                val template = when (selectedExt) {
                    "md" -> "# $name\n\nWrite your notes here...\n"
                    "json" -> "{\n  \"title\": \"$name\",\n  \"items\": []\n}\n"
                    "csv" -> "Name,Category,Notes\nSample,General,Created in Lumora\n"
                    "html" -> "<!DOCTYPE html>\n<html>\n<head><title>$name</title></head>\n<body>\n  <h1>$name</h1>\n</body>\n</html>\n"
                    "srt" -> "1\n00:00:01,000 --> 00:00:04,000\nHello from Lumora!\n"
                    else -> ""
                }
                onCreate(fullName, template)
            }) {
                Icon(Icons.AutoMirrored.Rounded.NoteAdd, null, modifier = Modifier.size(16.dp), tint = XBlue)
                Spacer(Modifier.width(6.dp))
                Text("Create", color = XBlue)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
