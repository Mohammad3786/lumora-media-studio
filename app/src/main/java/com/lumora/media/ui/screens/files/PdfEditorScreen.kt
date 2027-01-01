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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Layers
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Size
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
import com.lumora.media.ui.components.XHairline
import com.lumora.media.ui.theme.ObsidianCard
import com.lumora.media.ui.theme.XBlue
import com.lumora.media.ui.theme.XGold
import com.lumora.media.ui.theme.XGreen
import com.lumora.media.ui.theme.XHeart
import com.lumora.media.ui.theme.XMuted
import com.lumora.media.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val redoHistory = remember { mutableStateListOf<PdfAnnotation>() }
    var currentPageIdx by remember { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var toolMode by remember { mutableStateOf(PdfToolMode.VIEW) }
    var selectedColor by remember { mutableStateOf(Color(0xFFF91880)) }
    var brushWidth by remember { mutableFloatStateOf(0.006f) }
    var darkInvert by remember { mutableStateOf(initialDarkInvert) }
    var showPageManager by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var pendingTextPoint by remember { mutableStateOf<NormalizedPoint?>(null) }
    var mergeUri by remember { mutableStateOf<Uri?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }
    var activeShapeStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var activeShapeEnd by remember { mutableStateOf<NormalizedPoint?>(null) }

    val colorPalette = listOf(
        Color(0xFFF91880),
        Color(0xFF1D9BF0),
        Color(0xFFFFD400),
        Color(0xFF00BA7C),
        Color(0xFFFF5F1F),
        Color(0xFF0F1419)
    )

    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                isSaving = true
                val out = context.contentResolver.openOutputStream(destUri)
                if (out == null) {
                    statusToast = "Could not open destination for writing"
                } else {
                    engine.exportPdf(pages.toList(), outputStream = out, extraMergeUri = mergeUri)
                        .onSuccess { count -> statusToast = "Saved $count-page PDF ✓" }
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
            statusToast = "PDF queued to merge on Save"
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
            val (bw, bh) = if (spec.rotationDegrees % 180 != 0) 1272 to 900 else 900 to 1272
            Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).apply { eraseColor(AColor.WHITE) }
        }
        scale = 1f
        offset = Offset.Zero
        redoHistory.clear()
    }

    // Non-cancellable close prevents FD and temp copy leak!
    DisposableEffect(Unit) {
        onDispose {
            CoroutineScope(Dispatchers.IO).launch { engine.close() }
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
        modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) }
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Page ${currentPageIdx + 1}/${pages.size.coerceAtLeast(1)}${if (mergeUri != null) " · +Merge" else ""}", style = MaterialTheme.typography.labelSmall, color = XBlue)
            }
            IconButton(onClick = { darkInvert = !darkInvert }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Contrast, "Dark mode", tint = if (darkInvert) XGold else Color.White)
            }
            IconButton(onClick = {
                val sp = pages.getOrNull(currentPageIdx) ?: return@IconButton
                pages[currentPageIdx] = sp.copy(rotationDegrees = (sp.rotationDegrees + 90) % 360)
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.RotateRight, "Rotate", tint = Color.White)
            }
            IconButton(onClick = { showPageManager = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Layers, "Pages", tint = Color.White)
            }
            IconButton(
                onClick = {
                    val baseName = FormatUtils.sanitizeFileName(fileName.substringBeforeLast('.'))
                    saveAsLauncher.launch("${baseName}_edited.pdf")
                },
                enabled = !isSaving && pages.isNotEmpty(),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Rounded.Save, "Save As", tint = XGreen)
            }
            IconButton(onClick = {
                scope.launch {
                    isSaving = true
                    val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                    val outDir = File(docs, "Lumora").apply { mkdirs() }
                    val safeDir = if (outDir.canWrite()) outDir else File(context.filesDir, "Lumora").apply { mkdirs() }
                    val safeBase = FormatUtils.sanitizeFileName(fileName.substringBeforeLast('.'))
                    val outFile = File(safeDir, "${safeBase}_edited.pdf")
                    engine.exportPdf(pages.toList(), outputFile = outFile, extraMergeUri = mergeUri)
                        .onSuccess {
                            statusToast = "Exported ${outFile.name}"
                            FileUtils.shareUri(context, Uri.fromFile(outFile), "application/pdf", "Share Edited PDF")
                        }
                        .onFailure { statusToast = "Export failed: ${it.message}" }
                    isSaving = false
                }
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Share, "Export & share", tint = Color.White)
            }
        }
        XHairline()

        statusToast?.let { msg ->
            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFF0E2130)).clickable { statusToast = null }.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }

        // Aspect-ratio locked PDF canvas (fixes annotation alignment on ALL aspect ratios!)
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading || isSaving -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = XBlue)
                    Spacer(Modifier.height(10.dp))
                    Text(if (isSaving) "Exporting PDF..." else "Rendering...", color = Color.White)
                }
                errorMsg != null -> Text(errorMsg!!, color = XHeart)
                currentBitmap != null && currentSpec != null -> {
                    val bmp = currentBitmap!!
                    val pageAspect = (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)).coerceIn(0.35f, 3f)
                    Box(
                        modifier = Modifier
                            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
                            .aspectRatio(pageAspect)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(toolMode, currentPageIdx, brushWidth, selectedColor) {
                                when (toolMode) {
                                    PdfToolMode.VIEW -> detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                        scale = nextScale
                                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                                    }
                                    PdfToolMode.PEN, PdfToolMode.HIGHLIGHT -> detectDragGestures(
                                        onDragStart = { start ->
                                            activeStroke.clear()
                                            activeStroke.add(NormalizedPoint((start.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f), (start.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)))
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activeStroke.add(NormalizedPoint((change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f), (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)))
                                        },
                                        onDragCancel = { activeStroke.clear() },
                                        onDragEnd = {
                                            val sp = pages.getOrNull(currentPageIdx)
                                            if (sp != null && activeStroke.size >= 2) {
                                                val stroke = PdfAnnotation.Stroke(
                                                    points = activeStroke.toList(),
                                                    colorArgb = selectedColor.toArgb(),
                                                    widthFraction = if (toolMode == PdfToolMode.HIGHLIGHT) 0.035f else brushWidth,
                                                    isHighlighter = toolMode == PdfToolMode.HIGHLIGHT
                                                )
                                                pages[currentPageIdx] = sp.copy(annotations = sp.annotations + stroke)
                                                redoHistory.clear()
                                            }
                                            activeStroke.clear()
                                        }
                                    )
                                    PdfToolMode.RECT, PdfToolMode.LINE -> detectDragGestures(
                                        onDragStart = { s ->
                                            val pt = NormalizedPoint((s.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f), (s.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                                            activeShapeStart = pt
                                            activeShapeEnd = pt
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activeShapeEnd = NormalizedPoint((change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f), (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                                        },
                                        onDragCancel = { activeShapeStart = null; activeShapeEnd = null },
                                        onDragEnd = {
                                            val sp = pages.getOrNull(currentPageIdx)
                                            val s = activeShapeStart
                                            val e = activeShapeEnd
                                            if (sp != null && s != null && e != null) {
                                                pages[currentPageIdx] = sp.copy(
                                                    annotations = sp.annotations + PdfAnnotation.Shape(s, e, selectedColor.toArgb(), brushWidth, isRect = toolMode == PdfToolMode.RECT)
                                                )
                                                redoHistory.clear()
                                            }
                                            activeShapeStart = null
                                            activeShapeEnd = null
                                        }
                                    )
                                    PdfToolMode.TEXT -> detectTapGestures { pos ->
                                        pendingTextPoint = NormalizedPoint((pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.85f), (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f))
                                        showTextDialog = true
                                    }
                                    PdfToolMode.ERASER -> detectTapGestures {
                                        val sp = pages.getOrNull(currentPageIdx)
                                        if (sp != null && sp.annotations.isNotEmpty()) {
                                            redoHistory.add(sp.annotations.last())
                                            pages[currentPageIdx] = sp.copy(annotations = sp.annotations.dropLast(1))
                                        }
                                    }
                                }
                            }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPageIdx + 1}",
                            contentScale = ContentScale.FillBounds,
                            colorFilter = if (darkInvert) ColorFilter.colorMatrix(darkMatrix) else null,
                            modifier = Modifier.fillMaxSize()
                        )

                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            currentSpec.annotations.forEach { ann ->
                                when (ann) {
                                    is PdfAnnotation.Stroke -> if (ann.points.size >= 2) {
                                        val path = Path()
                                        path.moveTo(ann.points.first().x * w, ann.points.first().y * h)
                                        ann.points.drop(1).forEach { pt -> path.lineTo(pt.x * w, pt.y * h) }
                                        drawPath(
                                            path = path,
                                            color = Color(ann.colorArgb).copy(alpha = if (ann.isHighlighter) 0.36f else 1f),
                                            style = Stroke(width = (ann.widthFraction * w).coerceAtLeast(3f), cap = if (ann.isHighlighter) StrokeCap.Square else StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                    is PdfAnnotation.Shape -> {
                                        val x1 = ann.start.x * w; val y1 = ann.start.y * h
                                        val x2 = ann.end.x * w; val y2 = ann.end.y * h
                                        val sw = (ann.widthFraction * w).coerceAtLeast(3f)
                                        if (ann.isRect) {
                                            drawRect(color = Color(ann.colorArgb), topLeft = Offset(minOf(x1, x2), minOf(y1, y2)), size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)), style = Stroke(sw))
                                        } else {
                                            drawLine(color = Color(ann.colorArgb), start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = sw, cap = StrokeCap.Round)
                                        }
                                    }
                                    is PdfAnnotation.TextNote -> {
                                        drawCircle(color = Color(ann.colorArgb).copy(alpha = 0.2f), radius = 8f, center = Offset(ann.x * w, ann.y * h))
                                    }
                                }
                            }
                            if (activeStroke.size >= 2) {
                                val path = Path()
                                path.moveTo(activeStroke.first().x * w, activeStroke.first().y * h)
                                activeStroke.drop(1).forEach { pt -> path.lineTo(pt.x * w, pt.y * h) }
                                drawPath(
                                    path = path,
                                    color = selectedColor.copy(alpha = if (toolMode == PdfToolMode.HIGHLIGHT) 0.36f else 1f),
                                    style = Stroke(width = if (toolMode == PdfToolMode.HIGHLIGHT) (0.035f * w) else (brushWidth * w).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                            val s = activeShapeStart; val e = activeShapeEnd
                            if (s != null && e != null) {
                                val x1 = s.x * w; val y1 = s.y * h; val x2 = e.x * w; val y2 = e.y * h
                                val sw = (brushWidth * w).coerceAtLeast(3f)
                                if (toolMode == PdfToolMode.RECT) {
                                    drawRect(color = selectedColor, topLeft = Offset(minOf(x1, x2), minOf(y1, y2)), size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)), style = Stroke(sw))
                                } else {
                                    drawLine(color = selectedColor, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = sw, cap = StrokeCap.Round)
                                }
                            }
                        }

                        currentSpec.annotations.filterIsInstance<PdfAnnotation.TextNote>().forEach { note ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .graphicsLayer {
                                        translationX = note.x * canvasSize.width
                                        translationY = (note.y * canvasSize.height) - 22f
                                    }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xE6FFFFF0))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(note.text, color = Color(note.colorArgb), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Color + Stroke Width bar for active drawing/shape tools
        if (toolMode != PdfToolMode.VIEW && toolMode != PdfToolMode.ERASER) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF0B0D10)).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(colorPalette) { color ->
                        val selected = color == selectedColor
                        Box(
                            modifier = Modifier
                                .size(if (selected) 28.dp else 22.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(if (selected) 2.2.dp else 0.8.dp, if (selected) Color.White else Color.Gray, CircleShape)
                                .clickable { selectedColor = color }
                        )
                    }
                }
                if (toolMode == PdfToolMode.PEN || toolMode == PdfToolMode.RECT || toolMode == PdfToolMode.LINE) {
                    Slider(
                        value = brushWidth,
                        onValueChange = { brushWidth = it },
                        valueRange = 0.003f..0.02f,
                        modifier = Modifier.width(96.dp),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = XBlue)
                    )
                }
            }
        }

        XHairline()
        // Scrollable Tool Bar
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfToolBtn(Icons.Rounded.PanTool, "Pan", toolMode == PdfToolMode.VIEW) { toolMode = PdfToolMode.VIEW }
            PdfToolBtn(Icons.Rounded.Edit, "Pen", toolMode == PdfToolMode.PEN) { toolMode = PdfToolMode.PEN }
            PdfToolBtn(Icons.Rounded.Brush, "Mark", toolMode == PdfToolMode.HIGHLIGHT) { toolMode = PdfToolMode.HIGHLIGHT }
            PdfToolBtn(Icons.Rounded.CropSquare, "Box", toolMode == PdfToolMode.RECT) { toolMode = PdfToolMode.RECT }
            PdfToolBtn(Icons.Rounded.HorizontalRule, "Line", toolMode == PdfToolMode.LINE) { toolMode = PdfToolMode.LINE }
            PdfToolBtn(Icons.Rounded.TextFields, "Text", toolMode == PdfToolMode.TEXT) { toolMode = PdfToolMode.TEXT }
            PdfToolBtn(Icons.Rounded.CleaningServices, "Erase", toolMode == PdfToolMode.ERASER) { toolMode = PdfToolMode.ERASER }
            IconButton(onClick = {
                val sp = pages.getOrNull(currentPageIdx) ?: return@IconButton
                if (sp.annotations.isNotEmpty()) {
                    redoHistory.add(sp.annotations.last())
                    pages[currentPageIdx] = sp.copy(annotations = sp.annotations.dropLast(1))
                }
            }) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = Color.White, modifier = Modifier.size(20.dp)) }
            IconButton(onClick = {
                val sp = pages.getOrNull(currentPageIdx) ?: return@IconButton
                if (redoHistory.isNotEmpty()) {
                    pages[currentPageIdx] = sp.copy(annotations = sp.annotations + redoHistory.removeAt(redoHistory.lastIndex))
                }
            }) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", tint = if (redoHistory.isNotEmpty()) Color.White else XMuted, modifier = Modifier.size(20.dp)) }
            IconButton(onClick = {
                val sp = pages.getOrNull(currentPageIdx) ?: return@IconButton
                if (sp.annotations.isNotEmpty()) {
                    pages[currentPageIdx] = sp.copy(annotations = emptyList())
                    redoHistory.clear()
                    statusToast = "Cleared page annotations"
                }
            }) { Icon(Icons.Rounded.DeleteSweep, "Clear page", tint = XHeart, modifier = Modifier.size(20.dp)) }
        }

        // Page navigation strip
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (currentPageIdx > 0) currentPageIdx-- }, enabled = currentPageIdx > 0) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev", tint = if (currentPageIdx > 0) Color.White else XMuted)
            }
            Text("Page ${currentPageIdx + 1} / ${pages.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge, color = Color.White)
            IconButton(onClick = { if (currentPageIdx < pages.lastIndex) currentPageIdx++ }, enabled = currentPageIdx < pages.lastIndex) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next", tint = if (currentPageIdx < pages.lastIndex) Color.White else XMuted)
            }
        }
    }

    if (showTextDialog) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Add Text / Stamp", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Type note or signature") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("APPROVED ✓", "SIGNED", SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())).forEach { stamp ->
                            Box(
                                modifier = Modifier.clip(CircleShape).background(Color(0xFF202327)).clickable { noteText = stamp }.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text(stamp, style = MaterialTheme.typography.labelSmall, color = Color.White) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val pt = pendingTextPoint
                    val sp = pages.getOrNull(currentPageIdx)
                    if (pt != null && sp != null && noteText.isNotBlank()) {
                        pages[currentPageIdx] = sp.copy(annotations = sp.annotations + PdfAnnotation.TextNote(noteText.trim(), pt.x, pt.y, selectedColor.toArgb()))
                        redoHistory.clear()
                    }
                    showTextDialog = false
                }) { Text("Add", color = XBlue) }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPageManager) {
        ModalBottomSheet(onDismissRequest = { showPageManager = false }, containerColor = ObsidianCard) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text("Page Manager", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(color = Color(0xFF202327), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).clickable {
                        pages.add((currentPageIdx + 1).coerceAtMost(pages.size), PdfPageSpec(sourcePageIndex = null))
                        currentPageIdx = (currentPageIdx + 1).coerceAtMost(pages.lastIndex)
                        showPageManager = false
                    }) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Add, null, tint = XBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Blank Page", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(color = Color(0xFF202327), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).clickable {
                        val sp = pages.getOrNull(currentPageIdx)
                        if (sp != null) {
                            pages.add(currentPageIdx + 1, sp.copy())
                            currentPageIdx++
                            statusToast = "Page duplicated"
                        }
                        showPageManager = false
                    }) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = XGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Duplicate", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(color = Color(0xFF202327), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).clickable {
                        showPageManager = false
                        mergePdfLauncher.launch(arrayOf("application/pdf"))
                    }) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.AutoMirrored.Rounded.MergeType, null, tint = XGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Merge", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                    itemsIndexed(pages) { idx, spec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (idx == currentPageIdx) XBlue.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { currentPageIdx = idx; showPageManager = false }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Page ${idx + 1}${if (spec.sourcePageIndex == null) " (Blank)" else ""} · ${spec.annotations.size} edits", modifier = Modifier.weight(1f), color = Color.White, fontWeight = if (idx == currentPageIdx) FontWeight.Bold else FontWeight.Normal)
                            IconButton(onClick = {
                                if (idx > 0) {
                                    val moved = pages.removeAt(idx)
                                    pages.add(idx - 1, moved)
                                    currentPageIdx = idx - 1
                                }
                            }, enabled = idx > 0, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.ArrowUpward, "Up", modifier = Modifier.size(16.dp)) }
                            IconButton(onClick = {
                                if (idx < pages.lastIndex) {
                                    val moved = pages.removeAt(idx)
                                    pages.add(idx + 1, moved)
                                    currentPageIdx = idx + 1
                                }
                            }, enabled = idx < pages.lastIndex, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.ArrowDownward, "Down", modifier = Modifier.size(16.dp)) }
                            if (pages.size > 1) {
                                IconButton(onClick = { pages.removeAt(idx); currentPageIdx = currentPageIdx.coerceIn(0, pages.lastIndex) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Delete, "Delete", tint = XHeart, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun PdfToolBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (active) XBlue.copy(alpha = 0.22f) else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = if (active) XBlue else Color.White, modifier = Modifier.size(19.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) XBlue else XMuted)
    }
}
