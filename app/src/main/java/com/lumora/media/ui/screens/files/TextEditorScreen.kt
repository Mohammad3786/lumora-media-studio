package com.lumora.media.ui.screens.files

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumora.media.data.repository.FileBrowserRepository
import com.lumora.media.files.FileUtils
import com.lumora.media.files.TextCodeHighlighter
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
import kotlinx.coroutines.launch

@Composable
fun TextEditorScreen(
    uri: Uri,
    fileName: String,
    fileRepo: FileBrowserRepository,
    initialFontSize: Float,
    showLineNumbersDefault: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = remember(fileName) { fileName.substringAfterLast('.', "").lowercase() }

    var content by remember { mutableStateOf("") }
    var isDirty by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var fontSize by remember { mutableFloatStateOf(initialFontSize.coerceIn(11f, 24f)) }
    var showLineNumbers by remember { mutableStateOf(showLineNumbersDefault) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var previewMode by remember { mutableStateOf(false) }
    val undoStack = remember { mutableStateListOf<String>() }

    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(FileUtils.guessMimeType(fileName))
    ) { dest ->
        if (dest != null) {
            scope.launch {
                fileRepo.writeText(dest, content)
                    .onSuccess {
                        isDirty = false
                        statusMessage = "Saved copy successfully"
                    }
                    .onFailure { statusMessage = "Save As failed: ${it.message}" }
            }
        }
    }

    LaunchedEffect(uri) {
        isLoading = true
        fileRepo.readText(uri)
            .onSuccess { text ->
                content = text
                isDirty = false
            }
            .onFailure { statusMessage = "Error reading file: ${it.message}" }
        isLoading = false
    }

    val saveAction: () -> Unit = {
        scope.launch {
            fileRepo.writeText(uri, content)
                .onSuccess {
                    isDirty = false
                    statusMessage = "Saved ${fileName}"
                }
                .onFailure {
                    statusMessage = "Direct save blocked — launching Save As..."
                    saveAsLauncher.launch(fileName)
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top App Bar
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
                Text(
                    text = "${if (isDirty) "● " else ""}$fileName",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isDirty) LumoraAmber else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${ext.uppercase().ifEmpty { "TEXT" }} • ${TextCodeHighlighter.lineCount(content)} lines • ${TextCodeHighlighter.wordCount(content)} words",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = {
                if (undoStack.isNotEmpty()) {
                    content = undoStack.removeAt(undoStack.lastIndex)
                    isDirty = true
                }
            }) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = { showFindReplace = !showFindReplace }) {
                Icon(
                    Icons.Rounded.FindReplace,
                    contentDescription = "Find and Replace",
                    tint = if (showFindReplace) LumoraCyan else MaterialTheme.colorScheme.onSurface
                )
            }
            if (ext == "json") {
                IconButton(onClick = {
                    TextCodeHighlighter.formatJson(content)
                        .onSuccess { formatted ->
                            undoStack.add(content)
                            content = formatted
                            isDirty = true
                            statusMessage = "Formatted valid JSON ✓"
                        }
                        .onFailure { statusMessage = "JSON error: ${it.message}" }
                }) {
                    Icon(Icons.Rounded.Code, contentDescription = "Format JSON", tint = LumoraCyan)
                }
            }
            if (ext == "md" || ext == "markdown" || ext == "csv") {
                IconButton(onClick = { previewMode = !previewMode }) {
                    Icon(
                        if (ext == "csv") Icons.Rounded.TableChart else Icons.Rounded.Preview,
                        contentDescription = "Toggle preview",
                        tint = if (previewMode) LumoraViolet else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(onClick = saveAction) {
                Icon(Icons.Rounded.Save, contentDescription = "Save", tint = LumoraEmerald)
            }
        }

        // Secondary toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showLineNumbers = !showLineNumbers }) {
                    Text(if (showLineNumbers) "Lines: ON" else "Lines: OFF", style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(11f) }, modifier = Modifier.size(32.dp)) {
                    Text("A-", style = MaterialTheme.typography.labelMedium, color = LumoraCyan)
                }
                Icon(Icons.Rounded.FormatSize, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(24f) }, modifier = Modifier.size(32.dp)) {
                    Text("A+", style = MaterialTheme.typography.labelMedium, color = LumoraCyan)
                }
            }
            Row {
                IconButton(onClick = { saveAsLauncher.launch(fileName) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SaveAs, contentDescription = "Save As", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { FileUtils.shareUri(context, uri, FileUtils.guessMimeType(fileName)) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Find & Replace Bar
        if (showFindReplace) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = findText,
                            onValueChange = { findText = it },
                            label = { Text("Find") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = replaceText,
                            onValueChange = { replaceText = it },
                            label = { Text("Replace") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = {
                            val (updated, count) = TextCodeHighlighter.replaceAll(content, findText, replaceText)
                            if (count > 0) {
                                undoStack.add(content)
                                content = updated
                                isDirty = true
                            }
                            statusMessage = "Replaced $count occurrence(s)"
                        }) { Text("Replace All") }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            Surface(color = LumoraViolet.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LumoraCyan)
            }
        } else if (previewMode && ext == "csv") {
            val rows = remember(content) { TextCodeHighlighter.parseCsv(content) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier
                            .background(
                                if (rIdx == 0) LumoraViolet.copy(alpha = 0.25f)
                                else if (rIdx % 2 == 0) MaterialTheme.colorScheme.surfaceContainer
                                else Color.Transparent
                            )
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        row.forEach { cell ->
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal
                                ),
                                modifier = Modifier.width(120.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else if (previewMode && (ext == "md" || ext == "markdown")) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content.lines().forEach { line ->
                    when {
                        line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineMedium, color = LumoraViolet)
                        line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, color = LumoraCyan)
                        line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleMedium, color = LumoraAmber)
                        line.startsWith("- ") || line.startsWith("* ") -> Text("•  ${line.drop(2)}", style = MaterialTheme.typography.bodyLarge)
                        line.startsWith("> ") -> Surface(color = LumoraViolet.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                            Text(line.removePrefix("> "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                        }
                        line.startsWith("---") -> HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        else -> Text(line, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        } else {
            val vScroll = rememberScrollState()
            val lines = remember(content) { content.split('\n') }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(vScroll)
                    .padding(vertical = 10.dp)
            ) {
                if (showLineNumbers) {
                    Column(
                        modifier = Modifier
                            .padding(start = 8.dp, end = 8.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (i in 1..lines.size.coerceAtLeast(1)) {
                            Text(
                                text = i.toString(),
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.45f).sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
                BasicTextField(
                    value = content,
                    onValueChange = { next ->
                        if (undoStack.size > 25) undoStack.removeAt(0)
                        if (next.length != content.length && kotlin.math.abs(next.length - content.length) > 1 || undoStack.isEmpty()) {
                            undoStack.add(content)
                        }
                        content = next
                        isDirty = true
                    },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.45f).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(LumoraCyan),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
            }
        }
    }
}
