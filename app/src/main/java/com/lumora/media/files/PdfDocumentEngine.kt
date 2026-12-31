package com.lumora.media.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

enum class PdfToolMode(val label: String) {
    VIEW("Pan"),
    PEN("Pen"),
    HIGHLIGHT("Highlight"),
    TEXT("Text"),
    ERASER("Erase")
}

data class NormalizedPoint(val x: Float, val y: Float)

sealed class PdfAnnotation {
    data class Stroke(
        val points: List<NormalizedPoint>,
        val colorArgb: Int,
        val widthFraction: Float,
        val isHighlighter: Boolean
    ) : PdfAnnotation()

    data class TextNote(
        val text: String,
        val x: Float, // normalized 0..1
        val y: Float, // normalized 0..1
        val colorArgb: Int,
        val sizeFraction: Float = 0.028f
    ) : PdfAnnotation()
}

data class PdfPageSpec(
    val sourcePageIndex: Int?, // null = newly added blank page
    val rotationDegrees: Int = 0,
    val annotations: List<PdfAnnotation> = emptyList()
)

class PdfDocumentEngine(private val context: Context) {
    private val mutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var tempCopyFile: File? = null

    var pageCount: Int = 0
        private set

    suspend fun open(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                closeInternal()
                val pfd = if (uri.scheme == "file" && uri.path != null) {
                    val f = File(uri.path!!)
                    ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                } else {
                    // Copy content:// stream to cache so PdfRenderer can always seek reliably
                    val temp = File(context.cacheDir, "lumora_pdf_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        temp.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("Unable to open PDF stream")
                    tempCopyFile = temp
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY)
                }
                fileDescriptor = pfd
                val pdfRenderer = PdfRenderer(pfd)
                renderer = pdfRenderer
                pageCount = pdfRenderer.pageCount
                pageCount
            }
        }
    }

    suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int = 1200,
        rotationDegrees: Int = 0
    ): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val r = renderer ?: return@withLock null
            if (pageIndex !in 0 until r.pageCount) return@withLock null
            runCatching {
                r.openPage(pageIndex).use { page ->
                    val safeWidth = targetWidthPx.coerceIn(240, 2200)
                    val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                    val targetHeight = (safeWidth * ratio).toInt().coerceIn(240, 3200)
                    val bitmap = Bitmap.createBitmap(safeWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    if (rotationDegrees % 360 != 0) {
                        val matrix = android.graphics.Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                        if (rotated != bitmap) bitmap.recycle()
                        rotated
                    } else {
                        bitmap
                    }
                }
            }.getOrNull()
        }
    }

    suspend fun exportPdf(
        pages: List<PdfPageSpec>,
        outputFile: File? = null,
        outputStream: OutputStream? = null,
        extraMergeUri: Uri? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val doc = PdfDocument()
                val r = renderer
                var written = 0

                pages.forEachIndexed { idx, spec ->
                    val (w, h) = if (spec.sourcePageIndex != null && r != null && spec.sourcePageIndex in 0 until r.pageCount) {
                        r.openPage(spec.sourcePageIndex).use { page ->
                            val scale = 1240f / page.width.coerceAtLeast(1)
                            val rw = (page.width * scale).toInt().coerceAtLeast(595)
                            val rh = (page.height * scale).toInt().coerceAtLeast(842)
                            if (spec.rotationDegrees % 180 != 0) rh to rw else rw to rh
                        }
                    } else {
                        1240 to 1754 // A4 crisp resolution
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(w, h, idx + 1).create()
                    val pdfPage = doc.startPage(pageInfo)
                    val canvas = pdfPage.canvas
                    canvas.drawColor(Color.WHITE)

                    if (spec.sourcePageIndex != null && r != null && spec.sourcePageIndex in 0 until r.pageCount) {
                        val baseBitmap = renderPageUnlocked(r, spec.sourcePageIndex, w, spec.rotationDegrees)
                        if (baseBitmap != null) {
                            canvas.drawBitmap(baseBitmap, 0f, 0f, null)
                            baseBitmap.recycle()
                        }
                    }

                    drawAnnotationsOnCanvas(canvas, w.toFloat(), h.toFloat(), spec.annotations)
                    doc.finishPage(pdfPage)
                    written++
                }

                // Optional merge another PDF at the end
                if (extraMergeUri != null) {
                    val temp = File(context.cacheDir, "lumora_merge_${System.currentTimeMillis()}.pdf")
                    try {
                        context.contentResolver.openInputStream(extraMergeUri)?.use { input ->
                            temp.outputStream().use { out -> input.copyTo(out) }
                        }
                        ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { mergeRenderer ->
                                for (i in 0 until mergeRenderer.pageCount) {
                                    val bmp = renderPageUnlocked(mergeRenderer, i, 1240, 0) ?: continue
                                    val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, written + 1).create()
                                    val p = doc.startPage(info)
                                    p.canvas.drawColor(Color.WHITE)
                                    p.canvas.drawBitmap(bmp, 0f, 0f, null)
                                    doc.finishPage(p)
                                    bmp.recycle()
                                    written++
                                }
                            }
                        }
                    } finally {
                        temp.delete()
                    }
                }

                when {
                    outputFile != null -> {
                        outputFile.parentFile?.mkdirs()
                        outputFile.outputStream().use { doc.writeTo(it) }
                    }
                    outputStream != null -> {
                        outputStream.use { doc.writeTo(it) }
                    }
                    else -> error("No output destination provided")
                }
                doc.close()
                written
            }
        }
    }

    private fun renderPageUnlocked(r: PdfRenderer, index: Int, width: Int, rotation: Int): Bitmap? {
        return runCatching {
            r.openPage(index).use { page ->
                val safeW = width.coerceIn(300, 1600)
                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val safeH = (safeW * ratio).toInt().coerceIn(300, 2400)
                val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                if (rotation % 360 != 0) {
                    val m = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
                    val rot = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    if (rot != bmp) bmp.recycle()
                    rot
                } else bmp
            }
        }.getOrNull()
    }

    private fun drawAnnotationsOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        annotations: List<PdfAnnotation>
    ) {
        annotations.forEach { ann ->
            when (ann) {
                is PdfAnnotation.Stroke -> {
                    if (ann.points.size < 2) return@forEach
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.colorArgb
                        alpha = if (ann.isHighlighter) 95 else 255
                        style = Paint.Style.STROKE
                        strokeWidth = (ann.widthFraction * width).coerceAtLeast(2f)
                        strokeCap = if (ann.isHighlighter) Paint.Cap.SQUARE else Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    val path = Path()
                    val first = ann.points.first()
                    path.moveTo(first.x * width, first.y * height)
                    ann.points.drop(1).forEach { pt ->
                        path.lineTo(pt.x * width, pt.y * height)
                    }
                    canvas.drawPath(path, paint)
                }
                is PdfAnnotation.TextNote -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.colorArgb
                        textSize = (ann.sizeFraction * width).coerceAtLeast(18f)
                        isFakeBoldText = true
                    }
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(215, 255, 255, 240)
                        style = Paint.Style.FILL
                    }
                    val tx = ann.x * width
                    val ty = ann.y * height
                    val lines = ann.text.split("\n")
                    val maxW = lines.maxOfOrNull { paint.measureText(it) } ?: 60f
                    val lineH = paint.textSize * 1.25f
                    val pad = 10f
                    canvas.drawRoundRect(
                        tx - pad,
                        ty - paint.textSize - pad / 2f,
                        tx + maxW + pad,
                        ty + (lines.size - 1) * lineH + pad,
                        10f,
                        10f,
                        bgPaint
                    )
                    lines.forEachIndexed { i, line ->
                        canvas.drawText(line, tx, ty + i * lineH, paint)
                    }
                }
            }
        }
    }

    suspend fun close() = mutex.withLock {
        closeInternal()
    }

    private fun closeInternal() {
        runCatching { renderer?.close() }
        runCatching { fileDescriptor?.close() }
        runCatching { tempCopyFile?.delete() }
        renderer = null
        fileDescriptor = null
        tempCopyFile = null
        pageCount = 0
    }

    companion object {
        fun darkInvertColorFilter(): ColorMatrixColorFilter {
            val matrix = ColorMatrix(
                floatArrayOf(
                    -0.92f, 0f, 0f, 0f, 240f,
                    0f, -0.92f, 0f, 0f, 242f,
                    0f, 0f, -0.88f, 0f, 246f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            return ColorMatrixColorFilter(matrix)
        }
    }
}
