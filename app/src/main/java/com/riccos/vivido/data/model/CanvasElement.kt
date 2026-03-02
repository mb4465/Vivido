package com.riccos.vivido.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class CanvasElement {
    abstract val id: String
    @SerialName("room_id")
    abstract val roomId: String
    @SerialName("user_id")
    abstract val userId: String
    abstract val color: Int
    @SerialName("stroke_width")
    abstract val strokeWidth: Float
    @SerialName("z_index")
    abstract val zIndex: Int
    @SerialName("opacity")
    val opacity: Float = 1f
    @SerialName("is_locked")
    val isLocked: Boolean = false
    @SerialName("is_hidden")
    val isHidden: Boolean = false

    @Serializable
    data class Path(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val points: List<Point>,
        @SerialName("path_type")
        val pathType: PathType = PathType.FREEHAND
    ) : CanvasElement()

    @Serializable
    data class Rect(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        @SerialName("corner_radius")
        val cornerRadius: Float = 0f,
        @SerialName("fill_color")
        val fillColor: Int? = null,
        @SerialName("border_style")
        val borderStyle: BorderStyle = BorderStyle.SOLID
    ) : CanvasElement()

    @Serializable
    data class Circle(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        @SerialName("center_x")
        val centerX: Float,
        @SerialName("center_y")
        val centerY: Float,
        val radius: Float,
        @SerialName("fill_color")
        val fillColor: Int? = null
    ) : CanvasElement()

    @Serializable
    data class Text(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val x: Float,
        val y: Float,
        val text: String,
        @SerialName("font_size")
        val fontSize: Float,
        @SerialName("font_family")
        val fontFamily: String = "Default",
        @SerialName("is_bold")
        val isBold: Boolean = false,
        @SerialName("is_italic")
        val isItalic: Boolean = false,
        @SerialName("alignment")
        val alignment: String = "LEFT"
    ) : CanvasElement()

    @Serializable
    data class StickyNote(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val x: Float,
        val y: Float,
        val text: String,
        @SerialName("background_color")
        val backgroundColor: Int
    ) : CanvasElement()

    @Serializable
    data class Arrow(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        @SerialName("arrow_type")
        val arrowType: ArrowType = ArrowType.SINGLE
    ) : CanvasElement()

    @Serializable
    data class Image(
        override val id: String,
        @SerialName("room_id")
        override val roomId: String,
        @SerialName("user_id")
        override val userId: String,
        override val color: Int,
        @SerialName("stroke_width")
        override val strokeWidth: Float,
        @SerialName("z_index")
        override val zIndex: Int,
        val x: Float,
        val y: Float,
        val url: String,
        val width: Float,
        val height: Float,
        val rotation: Float = 0f
    ) : CanvasElement()
}

@Serializable
enum class PathType {
    FREEHAND, HIGHLIGHTER, CALLIGRAPHY, MARKER
}

@Serializable
enum class BorderStyle {
    SOLID, DASHED, DOTTED
}

@Serializable
enum class ArrowType {
    SINGLE, DOUBLE, NONE
}

@Serializable
data class Point(val x: Float, val y: Float)

@Serializable
data class CursorPosition(
    @SerialName("user_id")
    val userId: String,
    @SerialName("room_id")
    val roomId: String,
    @SerialName("user_name")
    val userName: String,
    val x: Float,
    val y: Float,
    val color: Int
)

enum class DrawingTool {
    FREEHAND, HIGHLIGHTER, CALLIGRAPHY, MARKER, 
    RECTANGLE, CIRCLE, ARROW, TEXT, STICKY_NOTE, 
    IMAGE, LASER_POINTER, SELECT, ERASER_STROKE, ERASER_PIXEL
}

enum class CanvasTemplate {
    NONE, MIND_MAP, FLOWCHART
}
