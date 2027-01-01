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
    HIGHLIGHT("Mark"),
    RECT("Box"),
    LINE("Line"),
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

    data class Shape(
        val start: NormalizedPoint,
        val end: NormalizedPoint,
        val colorArgb: Int,
        val widthFraction: Float,
        val isRect: Boolean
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
                renderPageUnlocked(r, pageIndex, targetWidthPx, rotationDegrees, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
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
                try {
                    val r = renderer
                    var written = 0

                    pages.forEachIndexed { idx, spec ->
                        val isQuarterTurn = spec.rotationDegrees % 180 != 0
                        val (rawW, rawH) = if (spec.sourcePageIndex != null && r != null && spec.sourcePageIndex in 0 until r.pageCount) {
                            r.openPage(spec.sourcePageIndex).use { page ->
                                val scale = 1240f / page.width.coerceAtLeast(1)
                                (page.width * scale).toInt().coerceAtLeast(595) to (page.height * scale).toInt().coerceAtLeast(842)
                            }
                        } else {
                            1240 to 1754
                        }
                        val pageW = if (isQuarterTurn) rawH else rawW
                        val pageH = if (isQuarterTurn) rawW else rawH

                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                        val pdfPage = doc.startPage(pageInfo)
                        val canvas = pdfPage.canvas
                        canvas.drawColor(Color.WHITE)

                        if (spec.sourcePageIndex != null && r != null && spec.sourcePageIndex in 0 until r.pageCount) {
                            val baseBitmap = renderPageUnlocked(r, spec.sourcePageIndex, rawW, spec.rotationDegrees, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            if (baseBitmap != null) {
                                val dest = android.graphics.Rect(0, 0, pageW, pageH)
                                canvas.drawBitmap(baseBitmap, null, dest, null)
                                baseBitmap.recycle()
                            }
                        }

                        drawAnnotationsOnCanvas(canvas, pageW.toFloat(), pageH.toFloat(), spec.annotations)
                        doc.finishPage(pdfPage)
                        written++
                    }

                    if (extraMergeUri != null) {
                        val temp = File(context.cacheDir, "lumora_merge_${System.currentTimeMillis()}.pdf")
                        try {
                            context.contentResolver.openInputStream(extraMergeUri)?.use { input ->
                                temp.outputStream().use { out -> input.copyTo(out) }
                            }
                            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { mergeRenderer ->
                                    for (i in 0 until mergeRenderer.pageCount) {
                                        val bmp = renderPageUnlocked(mergeRenderer, i, 1240, 0, PdfRenderer.Page.RENDER_MODE_FOR_PRINT) ?: continue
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
                    written
                } finally {
                    runCatching { doc.close() }
                }
            }
        }
    }

    private fun renderPageUnlocked(r: PdfRenderer, index: Int, width: Int, rotation: Int, mode: Int): Bitmap? {
        return runCatching {
            r.openPage(index).use { page ->
                val safeW = width.coerceIn(300, 1600)
                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val safeH = (safeW * ratio).toInt().coerceIn(300, 2400)
                val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(Color.WHITE)
                page.render(bmp, null, null, mode)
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
                is PdfAnnotation.Shape -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.colorArgb
                        style = Paint.Style.STROKE
                        strokeWidth = (ann.widthFraction * width).coerceAtLeast(3f)
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    val x1 = ann.start.x * width
                    val y1 = ann.start.y * height
                    val x2 = ann.end.x * width
                    val y2 = ann.end.y * height
                    if (ann.isRect) {
                        canvas.drawRect(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2), maxOf(y1, y2), paint)
                    } else {
                        canvas.drawLine(x1, y1, x2, y2, paint)
                    }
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
