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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.lumora.media.ui.components.fileCategoryStyle
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraViolet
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

    val categories = listOf(
        FileCategory.ALL,
        FileCategory.PDF,
        FileCategory.TEXT,
        FileCategory.DOCS,
        FileCategory.IMAGE,
        FileCategory.ARCHIVE,
        FileCategory.OTHER
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Files & PDF",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (browseMode) currentDir.name.ifBlank { "Internal Storage" }
                        else "${scannedFiles.size} documents indexed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search files")
                }
                IconButton(onClick = onPickSystemFile) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open with file picker", tint = LumoraCyan)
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

            // Mode switcher: Smart Library vs Storage Browser
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = !browseMode,
                    onClick = { onSetBrowseMode(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("Documents")
                }
                SegmentedButton(
                    selected = browseMode,
                    onClick = { onSetBrowseMode(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("Internal Storage")
                }
            }

            if (!hasAllFilesAccess) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, LumoraCoral.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onRequestAllFilesAccess),
                    color = LumoraCoral.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = LumoraCoral, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Grant All Files Access to browse & save PDF/file edits across storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelLarge,
                            color = LumoraCoral
                        )
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = LumoraCoral)
            }

            if (browseMode) {
                // Path breadcrumb + Up button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateUp, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Parent folder", tint = LumoraCyan)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = currentDir.absolutePath,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (directoryItems.isEmpty() && !isLoading) {
                    EmptyStateCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Folder Empty or Restricted",
                        subtitle = if (!hasAllFilesAccess) "Enable All Files Access to browse internal folders, or use the system picker."
                        else "This directory has no visible files.",
                        actionLabel = "Pick Any File",
                        onAction = onPickSystemFile
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(directoryItems, key = { it.path }) { item ->
                            FileRowCard(
                                item = item,
                                onClick = {
                                    if (item.isDirectory) {
                                        onOpenDirectory(File(item.path))
                                    } else {
                                        onOpenFile(Uri.parse(item.uriString), item.name, item.mimeType)
                                    }
                                },
                                onRename = { renameTarget = item },
                                onDelete = { onDeleteFile(item.path) },
                                onShare = {
                                    FileUtils.shareUri(context, Uri.parse(item.uriString), item.mimeType)
                                },
                                onOpenExternal = {
                                    FileUtils.openWithExternalApp(context, Uri.parse(item.uriString), item.mimeType)
                                }
                            )
                        }
                    }
                }
            } else {
                // Category filter chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LumoraCoral,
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

                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (recentFiles.isNotEmpty() && selectedCategory == FileCategory.ALL) {
                        item {
                            SectionHeader(title = "Recently Opened")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(recentFiles.take(8), key = { it.uri }) { rec ->
                                    val cat = runCatching { FileCategory.valueOf(rec.category) }.getOrDefault(FileCategory.OTHER)
                                    val (icon, tint) = fileCategoryStyle(cat)
                                    Surface(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                            .clickable { onOpenFile(Uri.parse(rec.uri), rec.name, rec.mimeType) },
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(tint.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                rec.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                FormatUtils.formatFileSize(rec.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            SectionHeader(title = "Library Files")
                        }
                    }

                    if (scannedFiles.isEmpty() && !isLoading) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PictureAsPdf,
                                title = "No Files in This Category",
                                subtitle = "Create a new note/JSON/Markdown file, or open any PDF or document from your phone.",
                                actionLabel = "Open Any File",
                                onAction = onPickSystemFile
                            )
                        }
                    } else {
                        items(scannedFiles, key = { it.path }) { item ->
                            FileRowCard(
                                item = item,
                                onClick = { onOpenFile(Uri.parse(item.uriString), item.name, item.mimeType) },
                                onRename = { renameTarget = item },
                                onDelete = { onDeleteFile(item.path) },
                                onShare = { FileUtils.shareUri(context, Uri.parse(item.uriString), item.mimeType) },
                                onOpenExternal = { FileUtils.openWithExternalApp(context, Uri.parse(item.uriString), item.mimeType) }
                            )
                        }
                    }
                }
            }
        }

        // Floating New File button
        FloatingActionButton(
            onClick = { showCreateFileDialog = true },
            containerColor = LumoraViolet,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new file")
        }
    }

    if (showCreateFileDialog) {
        CreateFileDialog(
            onDismiss = { showCreateFileDialog = false },
            onCreate = { name, template ->
                showCreateFileDialog = false
                onCreateFile(name, template)
            }
        )
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            onCreateFolder(FormatUtils.sanitizeFileName(folderName))
                            showCreateFolderDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onRenameFile(target.path, newName.trim())
                            renameTarget = null
                        }
                    }
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FileRowCard(
    item: LocalFileItem,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val (icon, accent) = fileCategoryStyle(item.category, item.isDirectory)
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(15.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (item.isDirectory) {
                    "${item.childCount} items • ${FormatUtils.formatDate(item.lastModifiedMs)}"
                } else {
                    listOf(
                        item.extension.uppercase().ifEmpty { "FILE" },
                        FormatUtils.formatFileSize(item.sizeBytes),
                        FormatUtils.formatDate(item.lastModifiedMs)
                    ).joinToString(" • ")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "File options", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!item.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = { menuOpen = false; onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text("Open With...") },
                            leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                            onClick = { menuOpen = false; onOpenExternal() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = LumoraCoral) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = LumoraCoral) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateFileDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("notes") }
    var selectedExt by remember { mutableStateOf("md") }
    val extensions = listOf("md", "txt", "json", "csv", "html", "srt")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New File") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("File name") },
                    singleLine = true,
                    trailingIcon = { Text(".$selectedExt", modifier = Modifier.padding(end = 8.dp), color = LumoraCyan) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(extensions) { ext ->
                        FilterChip(
                            selected = selectedExt == ext,
                            onClick = { selectedExt = ext },
                            label = { Text(".$ext") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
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
                }
            ) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
