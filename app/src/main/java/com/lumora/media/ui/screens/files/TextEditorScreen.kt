package com.lumora.media.ui.screens.files

import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGold
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var wordWrap by remember { mutableStateOf(true) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var previewMode by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    fun pushEdit(next: String) {
        if (next == content) return
        if (undoStack.size > 40) undoStack.removeAt(0)
        undoStack.add(content)
        redoStack.clear()
        content = next
        isDirty = true
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(FileUtils.guessMimeType(fileName))
    ) { dest ->
        if (dest != null) {
            scope.launch {
                fileRepo.writeText(dest, content)
                    .onSuccess { isDirty = false; statusMessage = "Saved copy ✓" }
                    .onFailure { statusMessage = "Save As failed: ${it.message}" }
            }
        }
    }

    fun exportToPdf() {
        scope.launch {
            runCatching {
                val outFile = withContext(Dispatchers.IO) {
                    val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                    val outDir = File(docs, "Lumora").apply { mkdirs() }
                    val safeDir = if (outDir.canWrite()) outDir else File(context.filesDir, "Lumora").apply { mkdirs() }
                    val target = File(safeDir, "${fileName.substringBeforeLast('.')}.pdf")

                    val pdf = PdfDocument()
                    val pageW = 595
                    val pageH = 842
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AColor.BLACK
                        textSize = 11f
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                    val lines = content.lines().flatMap { line ->
                        if (line.length <= 76) listOf(line) else line.chunked(76)
                    }.ifEmpty { listOf("") }
                    val linesPerPage = 52
                    lines.chunked(linesPerPage).forEachIndexed { pageIdx, chunk ->
                        val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
                        val page = pdf.startPage(info)
                        val canvas: Canvas = page.canvas
                        canvas.drawColor(AColor.WHITE)
                        var y = 44f
                        chunk.forEach { ln ->
                            canvas.drawText(ln, 34f, y, paint)
                            y += 14.5f
                        }
                        pdf.finishPage(page)
                    }
                    target.outputStream().use { pdf.writeTo(it) }
                    pdf.close()
                    target
                }
                statusMessage = "Exported PDF: ${outFile.name}"
                FileUtils.shareUri(context, Uri.fromFile(outFile), "application/pdf", "Share PDF")
            }.onFailure {
                statusMessage = "PDF export error: ${it.message}"
            }
        }
    }

    LaunchedEffect(uri) {
        isLoading = true
        fileRepo.readText(uri)
            .onSuccess { text -> content = text; isDirty = false }
            .onFailure { statusMessage = "Error reading file: ${it.message}" }
        isLoading = false
    }

    val saveAction: () -> Unit = {
        scope.launch {
            fileRepo.writeText(uri, content)
                .onSuccess { isDirty = false; statusMessage = "Saved $fileName ✓" }
                .onFailure {
                    statusMessage = "Direct save blocked — launching Save As..."
                    saveAsLauncher.launch(fileName)
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (isDirty) "● " else ""}$fileName",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isDirty) XGold else Color.White
                )
                Text(
                    "${ext.uppercase().ifEmpty { "TEXT" }} · ${TextCodeHighlighter.lineCount(content)} lines · ${TextCodeHighlighter.wordCount(content)} words",
                    style = MaterialTheme.typography.labelSmall,
                    color = XMuted
                )
            }
            IconButton(onClick = {
                if (undoStack.isNotEmpty()) { redoStack.add(content); content = undoStack.removeAt(undoStack.lastIndex); isDirty = true }
            }, enabled = undoStack.isNotEmpty(), modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = if (undoStack.isNotEmpty()) Color.White else XMuted)
            }
            IconButton(onClick = {
                if (redoStack.isNotEmpty()) { undoStack.add(content); content = redoStack.removeAt(redoStack.lastIndex); isDirty = true }
            }, enabled = redoStack.isNotEmpty(), modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", tint = if (redoStack.isNotEmpty()) Color.White else XMuted)
            }
            IconButton(onClick = saveAction, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Save, "Save", tint = XGreen)
            }
            Box {
                IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.MoreVert, "More", tint = Color.White)
                }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }, containerColor = ObsidianCard) {
                    DropdownMenuItem(text = { Text("Text Tools & Transforms") }, leadingIcon = { Icon(Icons.Rounded.TextFields, null, tint = XBlue) }, onClick = { showMoreMenu = false; showToolsSheet = true })
                    DropdownMenuItem(text = { Text("Find & Replace") }, leadingIcon = { Icon(Icons.Rounded.FindReplace, null) }, onClick = { showMoreMenu = false; showFindReplace = !showFindReplace })
                    DropdownMenuItem(text = { Text("Export as PDF") }, leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null, tint = XGold) }, onClick = { showMoreMenu = false; exportToPdf() })
                    DropdownMenuItem(text = { Text("Document Stats") }, leadingIcon = { Icon(Icons.Rounded.Code, null) }, onClick = { showMoreMenu = false; showStatsDialog = true })
                    DropdownMenuItem(text = { Text("Save As...") }, leadingIcon = { Icon(Icons.Rounded.SaveAs, null) }, onClick = { showMoreMenu = false; saveAsLauncher.launch(fileName) })
                    DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = { showMoreMenu = false; FileUtils.shareUri(context, uri, FileUtils.guessMimeType(fileName)) })
                }
            }
        }
        XHairline()

        // Quick Editing Toolbar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { showToolsSheet = true }) {
                Text("Tools", color = XBlue, style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onClick = { showLineNumbers = !showLineNumbers }) {
                Text(if (showLineNumbers) "Lines: ON" else "Lines: OFF", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = { wordWrap = !wordWrap }) {
                Text(if (wordWrap) "Wrap: ON" else "Wrap: OFF", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(11f) }, modifier = Modifier.size(30.dp)) { Text("A-", color = XBlue, style = MaterialTheme.typography.labelMedium) }
            Icon(Icons.Rounded.FormatSize, null, modifier = Modifier.size(15.dp), tint = XMuted)
            IconButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(24f) }, modifier = Modifier.size(30.dp)) { Text("A+", color = XBlue, style = MaterialTheme.typography.labelMedium) }
            if (ext == "json") {
                TextButton(onClick = {
                    TextCodeHighlighter.formatJson(content).onSuccess { pushEdit(it); statusMessage = "JSON formatted ✓" }.onFailure { statusMessage = "Invalid JSON: ${it.message}" }
                }) { Text("Format JSON", color = XGreen, style = MaterialTheme.typography.labelMedium) }
            }
            if (ext == "md" || ext == "markdown" || ext == "csv") {
                TextButton(onClick = { previewMode = !previewMode }) {
                    Icon(if (ext == "csv") Icons.Rounded.TableChart else Icons.Rounded.Preview, null, modifier = Modifier.size(15.dp), tint = XGold)
                    Spacer(Modifier.width(4.dp))
                    Text(if (previewMode) "Edit" else "Preview", color = XGold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (showFindReplace) {
            Column(modifier = Modifier.fillMaxWidth().background(ObsidianCard).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = findText, onValueChange = { findText = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = replaceText, onValueChange = { replaceText = it }, label = { Text("Replace") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = {
                        val (updated, count) = TextCodeHighlighter.replaceAll(content, findText, replaceText)
                        if (count > 0) pushEdit(updated)
                        statusMessage = "Replaced $count occurrence(s)"
                    }) { Text("Replace All", color = XBlue) }
                }
            }
        }

        statusMessage?.let { msg ->
            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFF0E2130)).clickable { statusMessage = null }.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
        XHairline()

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = XBlue) }
        } else if (previewMode && ext == "csv") {
            val rows = remember(content) { TextCodeHighlighter.parseCsv(content) }
            Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp)) {
                rows.forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.background(if (rIdx == 0) Color(0xFF1E2125) else Color.Black).border(0.5.dp, Color(0xFF2F3336))) {
                        row.forEach { cell ->
                            Text(cell, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal), color = Color.White, modifier = Modifier.width(120.dp).padding(10.dp), maxLines = 2)
                        }
                    }
                }
            }
        } else if (previewMode && (ext == "md" || ext == "markdown")) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content.lines().forEach { line ->
                    when {
                        line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, color = XBlue)
                        line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleMedium, color = XGold)
                        line.startsWith("- ") || line.startsWith("* ") -> Text("•  ${line.drop(2)}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        line.startsWith("---") -> HorizontalDivider(color = Color(0xFF2F3336))
                        else -> Text(line, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFE7E9EA))
                    }
                }
            }
        } else {
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val lines = remember(content) { content.split('\n') }
            val editorModifier = if (wordWrap) Modifier.weight(1f).fillMaxWidth().verticalScroll(vScroll).padding(vertical = 10.dp)
            else Modifier.weight(1f).fillMaxWidth().verticalScroll(vScroll).horizontalScroll(hScroll).padding(vertical = 10.dp)

            Row(modifier = editorModifier) {
                if (showLineNumbers) {
                    Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp), horizontalAlignment = Alignment.End) {
                        for (i in 1..lines.size.coerceAtLeast(1)) {
                            Text(
                                i.toString(),
                                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = fontSize.sp, lineHeight = (fontSize * 1.48f).sp, color = XMuted.copy(alpha = 0.55f)),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
                BasicTextField(
                    value = content,
                    onValueChange = { next ->
                        if (undoStack.size > 40) undoStack.removeAt(0)
                        if (undoStack.isEmpty() || kotlin.math.abs(next.length - content.length) > 1) undoStack.add(content)
                        redoStack.clear()
                        content = next
                        isDirty = true
                    },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = fontSize.sp, lineHeight = (fontSize * 1.48f).sp, color = Color(0xFFE7E9EA)),
                    cursorBrush = SolidColor(XBlue),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
            }
        }
    }

    // Advanced Editing Tools Bottom Sheet
    if (showToolsSheet) {
        ModalBottomSheet(onDismissRequest = { showToolsSheet = false }, containerColor = ObsidianCard) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Editing Tools", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                ToolOptionRow("UPPERCASE all text") { pushEdit(content.uppercase()); showToolsSheet = false }
                ToolOptionRow("lowercase all text") { pushEdit(content.lowercase()); showToolsSheet = false }
                ToolOptionRow("Sort lines A → Z") { pushEdit(content.lines().sortedBy { it.lowercase() }.joinToString("\n")); showToolsSheet = false }
                ToolOptionRow("Sort lines Z → A") { pushEdit(content.lines().sortedByDescending { it.lowercase() }.joinToString("\n")); showToolsSheet = false }
                ToolOptionRow("Remove duplicate lines") { pushEdit(content.lines().distinct().joinToString("\n")); showToolsSheet = false }
                ToolOptionRow("Remove blank lines") { pushEdit(content.lines().filter { it.isNotBlank() }.joinToString("\n")); showToolsSheet = false }
                ToolOptionRow("Trim trailing whitespace") { pushEdit(content.lines().joinToString("\n") { it.trimEnd() }); showToolsSheet = false }
                ToolOptionRow("JSON Pretty-Print") {
                    TextCodeHighlighter.formatJson(content).onSuccess { pushEdit(it); statusMessage = "JSON formatted ✓" }.onFailure { statusMessage = "Invalid JSON" }
                    showToolsSheet = false
                }
                ToolOptionRow("JSON Minify (compact)") {
                    pushEdit(content.replace(Regex("\\s+(?=([^\"]*\"[^\"]*\")*[^\"]*$)"), ""))
                    statusMessage = "Minified"
                    showToolsSheet = false
                }
                ToolOptionRow("Base64 Encode") {
                    pushEdit(Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                    statusMessage = "Base64 encoded"
                    showToolsSheet = false
                }
                ToolOptionRow("Base64 Decode") {
                    runCatching { String(Base64.decode(content.trim(), Base64.DEFAULT), Charsets.UTF_8) }
                        .onSuccess { pushEdit(it); statusMessage = "Base64 decoded" }
                        .onFailure { statusMessage = "Invalid Base64" }
                    showToolsSheet = false
                }
                ToolOptionRow("Insert current timestamp") {
                    val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                    pushEdit("$content\n[$ts] ")
                    showToolsSheet = false
                }
                ToolOptionRow("Insert Markdown checklist item") {
                    pushEdit("$content\n- [ ] ")
                    showToolsSheet = false
                }
                ToolOptionRow("Export document as real PDF") {
                    showToolsSheet = false
                    exportToPdf()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showStatsDialog) {
        val words = TextCodeHighlighter.wordCount(content)
        val lines = TextCodeHighlighter.lineCount(content)
        val chars = content.length
        val readMin = (words / 200.0).coerceAtLeast(0.1)
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Document Statistics", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Words: $words")
                    Text("Lines: $lines")
                    Text("Characters: $chars")
                    Text("Est. read time: ${String.format(Locale.US, "%.1f min", readMin)}")
                }
            },
            confirmButton = { TextButton(onClick = { showStatsDialog = false }) { Text("Close", color = XBlue) } }
        )
    }
}

@Composable
private fun ToolOptionRow(label: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF202327),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
    }
}
