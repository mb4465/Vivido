package com.riccos.vivido.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.riccos.vivido.data.model.CanvasElement
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object ExportUtils {

    fun exportToPng(context: Context, elements: List<CanvasElement>, roomId: String): Uri? {
        val bitmap = createBitmapFromElements(elements)
        val filename = "Vivido_${roomId}_${System.currentTimeMillis()}.png"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
        }

        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let {
            val outputStream: OutputStream? = context.contentResolver.openOutputStream(it)
            outputStream?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
        }
        return uri
    }

    fun exportToPdf(context: Context, elements: List<CanvasElement>, roomId: String): Uri? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(1080, 1920, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        drawElementsToCanvas(page.canvas, elements)
        
        pdfDocument.finishPage(page)

        val filename = "Vivido_${roomId}_${System.currentTimeMillis()}.pdf"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS)
        }

        val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        uri?.let {
            val outputStream: OutputStream? = context.contentResolver.openOutputStream(it)
            outputStream?.use { stream ->
                pdfDocument.writeTo(stream)
            }
        }
        pdfDocument.close()
        return uri
    }

    private fun createBitmapFromElements(elements: List<CanvasElement>): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        drawElementsToCanvas(canvas, elements)
        return bitmap
    }

    private fun drawElementsToCanvas(canvas: Canvas, elements: List<CanvasElement>) {
        val paint = Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        elements.sortedBy { it.zIndex }.forEach { element ->
            paint.color = element.color
            paint.strokeWidth = element.strokeWidth

            when (element) {
                is CanvasElement.Path -> {
                    paint.style = Paint.Style.STROKE
                    val path = android.graphics.Path()
                    if (element.points.isNotEmpty()) {
                        path.moveTo(element.points[0].x, element.points[0].y)
                        for (i in 1 until element.points.size) {
                            path.lineTo(element.points[i].x, element.points[i].y)
                        }
                    }
                    canvas.drawPath(path, paint)
                }
                is CanvasElement.Rect -> {
                    paint.style = Paint.Style.STROKE
                    canvas.drawRect(element.x, element.y, element.x + element.width, element.y + element.height, paint)
                }
                is CanvasElement.Circle -> {
                    paint.style = Paint.Style.STROKE
                    canvas.drawCircle(element.centerX, element.centerY, element.radius, paint)
                }
                is CanvasElement.Arrow -> {
                    paint.style = Paint.Style.STROKE
                    canvas.drawLine(element.startX, element.startY, element.endX, element.endY, paint)
                    val angle = atan2(element.endY - element.startY, element.endX - element.startX)
                    val headLen = 40f
                    val headAngle = PI / 6
                    val path = android.graphics.Path()
                    path.moveTo(element.endX, element.endY)
                    path.lineTo(
                        (element.endX - headLen * cos(angle - headAngle)).toFloat(),
                        (element.endY - headLen * sin(angle - headAngle)).toFloat()
                    )
                    path.moveTo(element.endX, element.endY)
                    path.lineTo(
                        (element.endX - headLen * cos(angle + headAngle)).toFloat(),
                        (element.endY - headLen * sin(angle + headAngle)).toFloat()
                    )
                    canvas.drawPath(path, paint)
                }
                is CanvasElement.Text -> {
                    paint.style = Paint.Style.FILL
                    paint.textSize = element.fontSize * 3 // Scaling for export
                    canvas.drawText(element.text, element.x, element.y, paint)
                }
                is CanvasElement.StickyNote -> {
                    val oldColor = paint.color
                    paint.style = Paint.Style.FILL
                    paint.color = element.backgroundColor
                    canvas.drawRect(element.x, element.y, element.x + 400f, element.y + 400f, paint)
                    paint.color = android.graphics.Color.BLACK
                    paint.textSize = 40f
                    canvas.drawText(element.text, element.x + 20f, element.y + 60f, paint)
                    paint.color = oldColor
                }
                is CanvasElement.Image -> {
                    // Skip image export for now as it requires downloading bitmaps
                }
            }
        }
    }
}
