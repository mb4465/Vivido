package com.riccos.vivido.util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.riccos.vivido.data.model.CanvasElement
import com.riccos.vivido.ui.canvas.TransformationHandle

object CollisionUtils {
    fun findTappedElement(x: Float, y: Float, elements: List<CanvasElement>): CanvasElement? {
        return elements.sortedByDescending { it.zIndex }.find { element ->
            isPointInsideElement(x, y, element)
        }
    }

    private fun isPointInsideElement(x: Float, y: Float, element: CanvasElement): Boolean {
        return when (element) {
            is CanvasElement.Rect -> {
                val bounds = getElementBounds(element)
                x in bounds.left..bounds.right && y in bounds.top..bounds.bottom
            }
            is CanvasElement.Circle -> {
                val distanceSq = Math.pow((x - element.centerX).toDouble(), 2.0) +
                        Math.pow((y - element.centerY).toDouble(), 2.0)
                distanceSq <= Math.pow(element.radius.toDouble(), 2.0)
            }
            is CanvasElement.StickyNote -> {
                val bounds = getElementBounds(element)
                x in bounds.left..bounds.right && y in bounds.top..bounds.bottom
            }
            is CanvasElement.Image -> {
                val bounds = getElementBounds(element)
                x in bounds.left..bounds.right && y in bounds.top..bounds.bottom
            }
            is CanvasElement.Text -> {
                val bounds = getElementBounds(element)
                x in bounds.left..bounds.right && y in bounds.top..bounds.bottom
            }
            is CanvasElement.Path -> {
                element.points.any { point ->
                    val distanceSq = Math.pow((x - point.x).toDouble(), 2.0) +
                            Math.pow((y - point.y).toDouble(), 2.0)
                    distanceSq <= Math.pow(element.strokeWidth.toDouble() + 10f, 2.0)
                }
            }
            is CanvasElement.Arrow -> {
                val distStart = Math.hypot((x - element.startX).toDouble(), (y - element.startY).toDouble())
                val distEnd = Math.hypot((x - element.endX).toDouble(), (y - element.endY).toDouble())
                distStart < 20f || distEnd < 20f
            }
        }
    }

    fun isElementInsideRect(element: CanvasElement, rect: Rect): Boolean {
        val bounds = getElementBounds(element)
        return rect.contains(bounds.topLeft) && rect.contains(bounds.bottomRight)
    }

    fun findHandleHit(x: Float, y: Float, element: CanvasElement): TransformationHandle {
        val bounds = getElementBounds(element)
        val handleSize = 25f

        if (isInside(x, y, bounds.left, bounds.top, handleSize)) return TransformationHandle.TOP_LEFT
        if (isInside(x, y, bounds.right, bounds.top, handleSize)) return TransformationHandle.TOP_RIGHT
        if (isInside(x, y, bounds.left, bounds.bottom, handleSize)) return TransformationHandle.BOTTOM_LEFT
        if (isInside(x, y, bounds.right, bounds.bottom, handleSize)) return TransformationHandle.BOTTOM_RIGHT

        // Rotation handle (centered top)
        if (isInside(x, y, (bounds.left + bounds.right) / 2f, bounds.top - 40f, handleSize)) return TransformationHandle.ROTATE

        return TransformationHandle.NONE
    }

    private fun isInside(x: Float, y: Float, targetX: Float, targetY: Float, size: Float): Boolean {
        return x in (targetX - size)..(targetX + size) && y in (targetY - size)..(targetY + size)
    }

    fun getElementBounds(element: CanvasElement): Rect {
        return when (element) {
            is CanvasElement.Rect -> Rect(element.x, element.y, element.x + element.width, element.y + element.height).normalize()
            is CanvasElement.Circle -> Rect(element.centerX - element.radius, element.centerY - element.radius, element.centerX + element.radius, element.centerY + element.radius)
            is CanvasElement.Path -> {
                if (element.points.isEmpty()) Rect.Zero
                else {
                    var left = element.points[0].x
                    var top = element.points[0].y
                    var right = element.points[0].x
                    var bottom = element.points[0].y
                    element.points.forEach {
                        left = Math.min(left, it.x)
                        top = Math.min(top, it.y)
                        right = Math.max(right, it.x)
                        bottom = Math.max(bottom, it.y)
                    }
                    Rect(left, top, right, bottom)
                }
            }
            is CanvasElement.Arrow -> Rect(
                Math.min(element.startX, element.endX),
                Math.min(element.startY, element.endY),
                Math.max(element.startX, element.endX),
                Math.max(element.startY, element.endY)
            )
            is CanvasElement.Text -> Rect(element.x, element.y - element.fontSize, element.x + 200f, element.y)
            is CanvasElement.StickyNote -> Rect(element.x, element.y, element.x + 150f, element.y + 150f)
            is CanvasElement.Image -> Rect(element.x, element.y, element.x + element.width, element.y + element.height)
        }
    }
}

fun Rect.normalize(): Rect {
    return Rect(
        left = Math.min(left, right),
        top = Math.min(top, bottom),
        right = Math.max(left, right),
        bottom = Math.max(top, bottom)
    )
}
