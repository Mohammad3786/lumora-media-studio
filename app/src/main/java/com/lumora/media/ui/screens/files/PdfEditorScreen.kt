package com.lumora.media.ui.screens.files

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumora.media.files.FileUtils
import com.lumora.media.files.NormalizedPoint
import com.lumora.media.files.PdfAnnotation
import com.lumora.media.files.PdfDocumentEngine
import com.lumora.media.files.PdfPageSpec
import com.lumora.media.files.PdfToolMode
import com.lumora.media.ui.theme.LumoraAmber
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PdfEditorScreen(
    uri: Uri,
    fileName: String,
    initialDarkInvert: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { PdfDocumentEngine(context) }

    val pages = remember { mutableStateListOf<PdfPageSpec>() }
    var currentPageIdx by remember { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var toolMode by remember { mutableStateOf(PdfToolMode.VIEW) }
    var selectedColor by remember { mutableStateOf(Color(0xFFFF3B5C)) }
    var darkInvert by remember { mutableStateOf(initialDarkInvert) }
    var showPageManager by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var pendingTextPoint by remember { mutableStateOf<NormalizedPoint?>(null) }
    var mergeUri by remember { mutableStateOf<Uri?>(null) }

    // Zoom & pan state
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }

    val colorPalette = listOf(
        Color(0xFFFF3B5C), // Red/Coral
        Color(0xFF7C5CFF), // Violet
        Color(0xFF2AD4D9), // Cyan
        Color(0xFFFFD60A), // Yellow (great highlighter)
        Color(0xFF2FD494), // Green
        Color(0xFF11131A)  // Ink Black
    )

    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                isSaving = true
                context.contentResolver.openOutputStream(destUri)?.let { out ->
                    engine.exportPdf(pages.toList(), outputStream = out, extraMergeUri = mergeUri)
                        .onSuccess { count -> statusToast = "Saved $count-page PDF" }
                        .onFailure { statusToast = "Save failed: ${it.message}" }
                }
                isSaving = false
            }
        }
    }

    val mergePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { picked ->
        if (picked != null) {
            mergeUri = picked
            statusToast = "Extra PDF queued to merge on Save"
        }
    }

    LaunchedEffect(uri) {
        isLoading = true
        engine.open(uri)
            .onSuccess { count ->
                pages.clear()
                repeat(count) { i -> pages.add(PdfPageSpec(sourcePageIndex = i)) }
                if (count == 0) pages.add(PdfPageSpec(sourcePageIndex = null))
                currentPageIdx = 0
                errorMsg = null
            }
            .onFailure { errorMsg = it.message ?: "Unable to open PDF" }
        isLoading = false
    }

    val currentSpec = pages.getOrNull(currentPageIdx)

    LaunchedEffect(currentPageIdx, currentSpec?.sourcePageIndex, currentSpec?.rotationDegrees, pages.size) {
        val spec = pages.getOrNull(currentPageIdx) ?: return@LaunchedEffect
        currentBitmap = if (spec.sourcePageIndex != null) {
            engine.renderPage(spec.sourcePageIndex, targetWidthPx = 1280, rotationDegrees = spec.rotationDegrees)
        } else {
            Bitmap.createBitmap(900, 1272, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AColor.WHITE)
            }
        }
        scale = 1f
        offset = Offset.Zero
    }

    DisposableEffect(Unit) {
        onDispose {
            scope.launch { engine.close() }
        }
    }

    val darkMatrix = remember {
        ColorMatrix(
            floatArrayOf(
                -0.92f, 0f, 0f, 0f, 240f,
                0f, -0.92f, 0f, 0f, 242f,
                0f, 0f, -0.88f, 0f, 246f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E15))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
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
                    text = fileName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Page ${currentPageIdx + 1} of ${pages.size.coerceAtLeast(1)}${if (mergeUri != null) " • +Merge" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LumoraCyan
                )
            }
            IconButton(onClick = { darkInvert = !darkInvert }) {
                Icon(
                    Icons.Rounded.Contrast,
                    contentDescription = "Dark reading mode",
                    tint = if (darkInvert) LumoraAmber else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = {
                val spec = pages.getOrNull(currentPageIdx) ?: return@IconButton
                pages[currentPageIdx] = spec.copy(rotationDegrees = (spec.rotationDegrees + 90) % 360)
            }) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate page")
            }
            IconButton(onClick = { showPageManager = true }) {
                Icon(Icons.Rounded.Layers, contentDescription = "Manage pages")
            }
            IconButton(
                onClick = {
                    val baseName = fileName.substringBeforeLast('.')
                    saveAsLauncher.launch("${baseName}_edited.pdf")
                },
                enabled = !isSaving && pages.isNotEmpty()
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save PDF As", tint = LumoraEmerald)
            }
            IconButton(onClick = {
                // Quick-save to Documents/Lumora then share
                scope.launch {
                    isSaving = true
                    val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                    val outDir = File(docs, "Lumora").apply { mkdirs() }
                    val safeDir = if (outDir.canWrite()) outDir else File(context.filesDir, "Lumora").apply { mkdirs() }
                    val outFile = File(safeDir, "${fileName.substringBeforeLast('.')}_edited.pdf")
                    engine.exportPdf(pages.toList(), outputFile = outFile, extraMergeUri = mergeUri)
                        .onSuccess {
                            statusToast = "Exported to ${outFile.name}"
                            FileUtils.shareUri(context, Uri.fromFile(outFile), "application/pdf", "Share Edited PDF")
                        }
                        .onFailure { statusToast = "Export error: ${it.message}" }
                    isSaving = false
                }
            }) {
                Icon(Icons.Rounded.Share, contentDescription = "Export and share")
            }
        }

        statusToast?.let { msg ->
            Surface(
                color = LumoraViolet.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth().clickable { statusToast = null }
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Main PDF Canvas Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading || isSaving -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = LumoraCyan)
                    Spacer(Modifier.height(10.dp))
                    Text(if (isSaving) "Exporting PDF..." else "Rendering page...", color = Color.White)
                }
                errorMsg != null -> Text(errorMsg!!, color = LumoraCoral)
                currentBitmap != null && currentSpec != null -> {
                    val bmp = currentBitmap!!
                    Box(
                        modifier = Modifier
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(toolMode, currentPageIdx) {
                                when (toolMode) {
                                    PdfToolMode.VIEW -> detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                        scale = nextScale
                                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                                    }
                                    PdfToolMode.PEN, PdfToolMode.HIGHLIGHT -> detectDragGestures(
                                        onDragStart = { start ->
                                            activeStroke.clear()
                                            activeStroke.add(
                                                NormalizedPoint(
                                                    (start.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                    (start.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                )
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activeStroke.add(
                                                NormalizedPoint(
                                                    (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                    (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                )
                                            )
                                        },
                                        onDragEnd = {
                                            if (activeStroke.size >= 2) {
                                                val stroke = PdfAnnotation.Stroke(
                                                    points = activeStroke.toList(),
                                                    colorArgb = selectedColor.toArgb(),
                                                    widthFraction = if (toolMode == PdfToolMode.HIGHLIGHT) 0.035f else 0.006f,
                                                    isHighlighter = toolMode == PdfToolMode.HIGHLIGHT
                                                )
                                                val sp = pages[currentPageIdx]
                                                pages[currentPageIdx] = sp.copy(annotations = sp.annotations + stroke)
                                            }
                                            activeStroke.clear()
                                        }
                                    )
                                    PdfToolMode.TEXT -> detectTapGestures { pos ->
                                        pendingTextPoint = NormalizedPoint(
                                            (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.85f),
                                            (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                        )
                                        showTextDialog = true
                                    }
                                    PdfToolMode.ERASER -> detectTapGestures {
                                        val sp = pages[currentPageIdx]
                                        if (sp.annotations.isNotEmpty()) {
                                            pages[currentPageIdx] = sp.copy(annotations = sp.annotations.dropLast(1))
                                        }
                                    }
                                }
                            }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPageIdx + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (darkInvert) ColorFilter.colorMatrix(darkMatrix) else null,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Vector annotations overlay
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height

                            currentSpec.annotations.forEach { ann ->
                                when (ann) {
                                    is PdfAnnotation.Stroke -> {
                                        if (ann.points.size >= 2) {
                                            val path = Path()
                                            path.moveTo(ann.points.first().x * w, ann.points.first().y * h)
                                            ann.points.drop(1).forEach { pt ->
                                                path.lineTo(pt.x * w, pt.y * h)
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color(ann.colorArgb).copy(alpha = if (ann.isHighlighter) 0.36f else 1f),
                                                style = Stroke(
                                                    width = (ann.widthFraction * w).coerceAtLeast(3f),
                                                    cap = if (ann.isHighlighter) StrokeCap.Square else StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                    is PdfAnnotation.TextNote -> {
                                        // Draw anchor pill marker; text rendered cleanly below via Compose overlay
                                        drawCircle(
                                            color = Color(ann.colorArgb).copy(alpha = 0.25f),
                                            radius = 10f,
                                            center = Offset(ann.x * w, ann.y * h)
                                        )
                                    }
                                }
                            }

                            // Active in-progress stroke
                            if (activeStroke.size >= 2) {
                                val path = Path()
                                path.moveTo(activeStroke.first().x * w, activeStroke.first().y * h)
                                activeStroke.drop(1).forEach { pt -> path.lineTo(pt.x * w, pt.y * h) }
                                drawPath(
                                    path = path,
                                    color = selectedColor.copy(alpha = if (toolMode == PdfToolMode.HIGHLIGHT) 0.36f else 1f),
                                    style = Stroke(
                                        width = if (toolMode == PdfToolMode.HIGHLIGHT) (0.035f * w) else (0.006f * w).coerceAtLeast(3f),
                                        cap = if (toolMode == PdfToolMode.HIGHLIGHT) StrokeCap.Square else StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Text note overlays (preview accurately matches exported PDF)
                        currentSpec.annotations.filterIsInstance<PdfAnnotation.TextNote>().forEach { note ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .graphicsLayer {
                                        translationX = note.x * canvasSize.width
                                        translationY = (note.y * canvasSize.height) - 24f
                                    }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xE6FFFFF0))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = note.text,
                                    color = Color(note.colorArgb),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Color palette row when drawing/annotating
        if (toolMode == PdfToolMode.PEN || toolMode == PdfToolMode.HIGHLIGHT || toolMode == PdfToolMode.TEXT) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
            ) {
                items(colorPalette) { color ->
                    val selected = color == selectedColor
                    Box(
                        modifier = Modifier
                            .size(if (selected) 32.dp else 26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = color }
                    )
                }
            }
        }

        // Bottom Toolbar: Navigation + Annotation Tools
        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PdfToolButton(Icons.Rounded.PanTool, "Pan", toolMode == PdfToolMode.VIEW) { toolMode = PdfToolMode.VIEW }
                PdfToolButton(Icons.Rounded.Edit, "Pen", toolMode == PdfToolMode.PEN) { toolMode = PdfToolMode.PEN }
                PdfToolButton(Icons.Rounded.Brush, "Mark", toolMode == PdfToolMode.HIGHLIGHT) { toolMode = PdfToolMode.HIGHLIGHT }
                PdfToolButton(Icons.Rounded.TextFields, "Text", toolMode == PdfToolMode.TEXT) { toolMode = PdfToolMode.TEXT }
                PdfToolButton(Icons.Rounded.CleaningServices, "Erase", toolMode == PdfToolMode.ERASER) { toolMode = PdfToolMode.ERASER }
                IconButton(
                    onClick = {
                        val sp = pages.getOrNull(currentPageIdx) ?: return@IconButton
                        if (sp.annotations.isNotEmpty()) {
                            pages[currentPageIdx] = sp.copy(annotations = sp.annotations.dropLast(1))
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (currentPageIdx > 0) currentPageIdx-- },
                    enabled = currentPageIdx > 0
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page")
                }
                Text(
                    text = "Page ${currentPageIdx + 1} / ${pages.size.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(
                    onClick = { if (currentPageIdx < pages.lastIndex) currentPageIdx++ },
                    enabled = currentPageIdx < pages.lastIndex
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page")
                }
            }
        }
    }

    if (showTextDialog) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Text Annotation") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Type note or signature") },
                    singleLine = false
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pt = pendingTextPoint
                        if (pt != null && noteText.isNotBlank()) {
                            val sp = pages[currentPageIdx]
                            pages[currentPageIdx] = sp.copy(
                                annotations = sp.annotations + PdfAnnotation.TextNote(
                                    text = noteText.trim(),
                                    x = pt.x,
                                    y = pt.y,
                                    colorArgb = selectedColor.toArgb()
                                )
                            )
                        }
                        showTextDialog = false
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPageManager) {
        ModalBottomSheet(
            onDismissRequest = { showPageManager = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text("Page Manager", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = LumoraViolet.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable {
                            pages.add(currentPageIdx + 1, PdfPageSpec(sourcePageIndex = null))
                            currentPageIdx = currentPageIdx + 1
                            showPageManager = false
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = LumoraViolet)
                            Spacer(Modifier.width(6.dp))
                            Text("Blank Page", color = LumoraViolet)
                        }
                    }
                    Surface(
                        color = LumoraCyan.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable {
                            showPageManager = false
                            mergePdfLauncher.launch(arrayOf("application/pdf"))
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.MergeType, contentDescription = null, tint = LumoraCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Merge PDF", color = LumoraCyan)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                    itemsIndexed(pages) { idx, spec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (idx == currentPageIdx) LumoraViolet.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable {
                                    currentPageIdx = idx
                                    showPageManager = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Page ${idx + 1} ${if (spec.sourcePageIndex == null) "(Blank)" else ""} • ${spec.annotations.size} edits",
                                modifier = Modifier.weight(1f),
                                fontWeight = if (idx == currentPageIdx) FontWeight.Bold else FontWeight.Normal
                            )
                            if (pages.size > 1) {
                                IconButton(
                                    onClick = {
                                        pages.removeAt(idx)
                                        currentPageIdx = currentPageIdx.coerceIn(0, pages.lastIndex)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete page", tint = LumoraCoral, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PdfToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) LumoraViolet.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (active) LumoraCyan else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) LumoraCyan else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
