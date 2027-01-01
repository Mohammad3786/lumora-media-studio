package com.lumora.media.ui.screens.files

import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lumora.media.data.model.FileCategory
import com.lumora.media.files.DocxZipReader
import com.lumora.media.files.FileUtils
import com.lumora.media.files.ZipEntrySummary
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun OtherFileViewerScreen(
    uri: Uri,
    fileName: String,
    mimeType: String,
    onEditAsText: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = remember(fileName) { fileName.substringAfterLast('.', "").lowercase() }
    val category = remember(ext) { FileUtils.categorize(ext) }

    var rotation by remember { mutableFloatStateOf(0f) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    var docxText by remember { mutableStateOf<String?>(null) }
    var zipEntries by remember { mutableStateOf<List<ZipEntrySummary>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uri, ext) {
        if (ext == "docx") {
            loading = true
            DocxZipReader.readDocxText(context, uri)
                .onSuccess { docxText = it }
                .onFailure { message = "DOCX preview error: ${it.message}" }
            loading = false
        } else if (ext == "zip" || ext == "jar" || ext == "apk") {
            loading = true
            DocxZipReader.listZipEntries(context, uri)
                .onSuccess { zipEntries = it }
                .onFailure { message = "Archive error: ${it.message}" }
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(mimeType.ifBlank { ext.uppercase() }, style = MaterialTheme.typography.labelSmall, color = LumoraCyan)
            }
            if (category == FileCategory.IMAGE) {
                IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate")
                }
            }
            IconButton(onClick = { FileUtils.shareUri(context, uri, mimeType) }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share")
            }
            IconButton(onClick = { FileUtils.openWithExternalApp(context, uri, mimeType) }) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open with external app")
            }
        }

        message?.let {
            Surface(color = LumoraViolet.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                Text(it, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(12.dp))
            }
        }

        when {
            category == FileCategory.IMAGE -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val next = (scale * zoom).coerceIn(1f, 5f)
                                scale = next
                                offset = if (next > 1f) offset + pan else Offset.Zero
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                rotationZ = rotation,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }
            }
            ext == "docx" -> {
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LumoraViolet) }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Text(docxText ?: "Unable to preview document.", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            ext == "zip" || ext == "jar" || ext == "apk" -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${zipEntries.size} entries", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = {
                                scope.launch {
                                    loading = true
                                    val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                                    val safeFolder = FormatUtils.sanitizeFileName(fileName.substringBeforeLast('.'))
                                    val preferred = File(docs, "Lumora/${safeFolder}_extracted").apply { mkdirs() }
                                    val dest = if (preferred.exists() && preferred.canWrite()) preferred
                                    else File(context.filesDir, "Lumora/${safeFolder}_extracted").apply { mkdirs() }
                                    DocxZipReader.extractZip(context, uri, dest)
                                        .onSuccess { n -> message = "Extracted $n files to ${dest.name}" }
                                        .onFailure { e -> message = "Extract failed: ${e.message}" }
                                    loading = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LumoraAmber)
                        ) {
                            Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Extract All", color = Color.Black)
                        }
                    }
                    if (loading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LumoraAmber) }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(zipEntries) { entry ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.FolderZip,
                                            contentDescription = null,
                                            tint = if (entry.isDirectory) LumoraAmber else LumoraCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (!entry.isDirectory) {
                                                Text(
                                                    FormatUtils.formatFileSize(entry.sizeBytes),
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
            else -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.InsertDriveFile, contentDescription = null, tint = LumoraViolet, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(14.dp))
                            Text(fileName, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Text("Type: ${mimeType.ifBlank { ext.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = { FileUtils.openWithExternalApp(context, uri, mimeType) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = LumoraViolet)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open With System App")
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = onEditAsText, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Inspect / Edit as Text")
                            }
                        }
                    }
                }
            }
        }
    }
}
