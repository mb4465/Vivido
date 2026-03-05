package com.riccos.vivido.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.riccos.vivido.data.model.CanvasElement
import kotlin.math.*

/**
 * Extension to draw any CanvasElement efficiently.
 */
fun DrawScope.drawElement(
    element: CanvasElement,
    pathCache: MutableMap<String, Path>,
    density: Float
) {
    when (element) {
        is CanvasElement.Path -> {
            if (element.points.size > 1) {
                // Use a composite key to detect changes in points (e.g., during drawing or moving)
                val cacheKey = "${element.id}_${element.points.size}_${element.points.firstOrNull()?.x}"
                val path = pathCache.getOrPut(cacheKey) {
                    // Cleanup old versions of this path from cache to prevent leaks
                    pathCache.keys.filter { it.startsWith("${element.id}_") && it != cacheKey }
                        .forEach { pathCache.remove(it) }

                    Path().apply {
                        moveTo(element.points[0].x, element.points[0].y)
                        for (i in 1 until element.points.size) {
                            lineTo(element.points[i].x, element.points[i].y)
                        }
                    }
                }
                drawPath(
                    path = path,
                    color = Color(element.color),
                    style = Stroke(
                        width = element.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
        is CanvasElement.Rect -> {
            drawRect(
                color = Color(element.color),
                topLeft = Offset(element.x, element.y),
                size = Size(element.width, element.height),
                style = Stroke(width = element.strokeWidth)
            )
        }
        is CanvasElement.Circle -> {
            drawCircle(
                color = Color(element.color),
                center = Offset(element.centerX, element.centerY),
                radius = element.radius,
                style = Stroke(width = element.strokeWidth)
            )
        }
        is CanvasElement.Arrow -> {
            drawArrow(
                start = Offset(element.startX, element.startY),
                end = Offset(element.endX, element.endY),
                color = Color(element.color),
                strokeWidth = element.strokeWidth
            )
        }
        is CanvasElement.Text -> {
            drawContext.canvas.nativeCanvas.drawText(
                element.text,
                element.x,
                element.y,
                android.graphics.Paint().apply {
                    color = element.color
                    textSize = element.fontSize * density
                }
            )
        }
        is CanvasElement.StickyNote -> {
            val sizePx = 150f * density // Assuming 150dp
            drawRect(
                color = Color(element.backgroundColor),
                topLeft = Offset(element.x, element.y),
                size = Size(sizePx, sizePx)
            )
            drawContext.canvas.nativeCanvas.drawText(
                element.text,
                element.x + 10f * density,
                element.y + 30f * density,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 14f * density
                }
            )
        }
        is CanvasElement.Image -> {
            // Images are usually handled by AsyncImage composables in the overlay
        }
    }
}

private fun DrawScope.drawArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    val angle = atan2(end.y - start.y, end.x - start.x)
    val headLen = 20f
    val headAngle = PI / 6

    val path = Path().apply {
        moveTo(end.x, end.y)
        lineTo(
            (end.x - headLen * cos(angle - headAngle)).toFloat(),
            (end.y - headLen * sin(angle - headAngle)).toFloat()
        )
        moveTo(end.x, end.y)
        lineTo(
            (end.x - headLen * cos(angle + headAngle)).toFloat(),
            (end.y - headLen * sin(angle + headAngle)).toFloat()
        )
    }
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

fun DrawScope.drawSelectionUI(element: CanvasElement) {
    val bounds = com.riccos.vivido.util.CollisionUtils.getElementBounds(element)
    
    // Selection highlight
    drawRect(
        color = Color.Blue.copy(alpha = 0.3f),
        topLeft = bounds.topLeft,
        size = bounds.size,
        style = Stroke(
            width = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    )

    // Handles
    val handleSize = 8f
    val corners = listOf(bounds.topLeft, bounds.topRight, bounds.bottomLeft, bounds.bottomRight)
    corners.forEach { pos ->
        drawCircle(color = Color.Blue, center = pos, radius = handleSize + 2f)
        drawCircle(color = Color.White, center = pos, radius = handleSize)
    }
}
