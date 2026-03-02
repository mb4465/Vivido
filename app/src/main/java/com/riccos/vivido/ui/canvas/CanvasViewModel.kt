package com.riccos.vivido.ui.canvas

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.riccos.vivido.data.model.CanvasComment
import com.riccos.vivido.data.model.CanvasElement
import com.riccos.vivido.data.model.ChatMessage
import com.riccos.vivido.data.model.CursorPosition
import com.riccos.vivido.data.model.DrawingTool
import com.riccos.vivido.data.model.Point
import com.riccos.vivido.data.repository.CanvasRepository
import com.riccos.vivido.data.repository.ChatRepository
import com.riccos.vivido.util.AiUtils
import com.riccos.vivido.util.CollisionUtils
import com.riccos.vivido.util.ExportUtils
import com.riccos.vivido.util.normalize
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.decodeRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CanvasUiState(
    val roomId: String = "",
    val userId: String = "",
    val userName: String = "",
    val currentTool: DrawingTool = DrawingTool.FREEHAND,
    val currentColor: Color = Color.Black,
    val currentStrokeWidth: Float = 5f,
    val isLoading: Boolean = false,
    val isChatVisible: Boolean = false,
    val exportUri: Uri? = null,
    val isFollowMode: Boolean = false,
    val panOffset: Offset = Offset.Zero,
    val laserPointer: CursorPosition? = null,
    val selectedElementIds: Set<String> = emptySet(),
    val selectionRect: Rect? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showGrid: Boolean = true,
    val gridSize: Float = 50f,
    val snapToGrid: Boolean = true,
    val activeHandle: TransformationHandle = TransformationHandle.NONE,
    val isAiAssistantVisible: Boolean = false,
    val aiResponse: String? = null,
    val errorMessage: String? = null
)

fun CanvasUiState.clearError() = copy(errorMessage = null)

enum class TransformationHandle {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, ROTATE, NONE
}

sealed class CanvasAction {
    data class Add(val element: CanvasElement) : CanvasAction()
    data class Update(val before: List<CanvasElement>, val after: List<CanvasElement>) : CanvasAction()
    data class Delete(val elements: List<CanvasElement>) : CanvasAction()
}

class CanvasViewModel(
    private val canvasRepository: CanvasRepository = CanvasRepository(),
    private val chatRepository: ChatRepository = ChatRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CanvasUiState())
    val uiState: StateFlow<CanvasUiState> = _uiState.asStateFlow()

    private val _elements = mutableStateListOf<CanvasElement>()
    val elements: List<CanvasElement> = _elements

    private val _messages = mutableStateListOf<ChatMessage>()
    val messages: List<ChatMessage> = _messages

    private val _comments = mutableStateListOf<CanvasComment>()
    val comments: List<CanvasComment> = _comments

    private val _cursors = mutableStateMapOf<String, CursorPosition>()
    val cursors: Map<String, CursorPosition> = _cursors

    private var currentPathId: String? = null
    private var selectionStartOffset: Offset? = null
    private var initialElementOffsets = mutableMapOf<String, Offset>()
    private var elementsBeforeMove = mutableListOf<CanvasElement>()

    private val undoStack = mutableListOf<CanvasAction>()
    private val redoStack = mutableListOf<CanvasAction>()

    fun initRoom(roomId: String, userId: String, userName: String) {
        _uiState.update { it.copy(roomId = roomId, userId = userId, userName = userName) }
        loadData()
        observeChanges()
        viewModelScope.launch {
            canvasRepository.joinRoomAndTrackPresence(roomId, userId, userName)
            chatRepository.subscribeToChat(roomId)
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val roomId = _uiState.value.roomId
                _elements.clear()
                _elements.addAll(canvasRepository.getElements(roomId))
                _messages.clear()
                _messages.addAll(chatRepository.getMessages(roomId))
                _comments.clear()
                _comments.addAll(chatRepository.getComments(roomId))
            } catch (e: PostgrestRestException) {
                if (e.description?.contains("PGRST205") == true || e.message?.contains("PGRST205") == true) {
                    _uiState.update { it.copy(errorMessage = "Backend tables missing. Please run the SQL schema in Supabase.") }
                } else {
                    _uiState.update { it.copy(errorMessage = "Database error: ${e.message}") }
                }
                e.printStackTrace()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
                e.printStackTrace()
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun observeChanges() {
        val roomId = _uiState.value.roomId
        viewModelScope.launch {
            canvasRepository.observeElements(roomId).collect { action ->
                when (action) {
                    is PostgresAction.Insert -> {
                        val element = action.decodeRecord<CanvasElement>()
                        if (_elements.none { it.id == element.id }) _elements.add(element)
                    }
                    is PostgresAction.Update -> {
                        val element = action.decodeRecord<CanvasElement>()
                        val index = _elements.indexOfFirst { it.id == element.id }
                        if (index != -1) _elements[index] = element
                    }
                    is PostgresAction.Delete -> loadData()
                    else -> {}
                }
            }
        }
        viewModelScope.launch {
            canvasRepository.observeCursors(roomId).collect { cursor ->
                if (cursor.userId != _uiState.value.userId) {
                    _cursors[cursor.userId] = cursor
                    if (_uiState.value.isFollowMode) {
                        _uiState.update { it.copy(panOffset = Offset(-cursor.x + 500f, -cursor.y + 500f)) }
                    }
                }
            }
        }
        viewModelScope.launch {
            chatRepository.observeMessages(roomId).collect { action ->
                if (action is PostgresAction.Insert) {
                    val msg = action.decodeRecord<ChatMessage>()
                    if (_messages.none { it.id == msg.id }) _messages.add(msg)
                }
            }
        }
        viewModelScope.launch {
            chatRepository.observeComments(roomId).collect { action ->
                if (action is PostgresAction.Insert) {
                    val comm = action.decodeRecord<CanvasComment>()
                    if (_comments.none { it.id == comm.id }) _comments.add(comm)
                }
            }
        }
    }

    fun toggleChat() {
        _uiState.update { it.copy(isChatVisible = !it.isChatVisible) }
    }

    fun toggleFollowMode() {
        _uiState.update { it.copy(isFollowMode = !it.isFollowMode) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleSnap() {
        _uiState.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun updatePan(offset: Offset) {
        if (!_uiState.value.isFollowMode) {
            _uiState.update { it.copy(panOffset = it.panOffset + offset) }
        }
    }

    fun sendMessage(content: String) {
        val state = _uiState.value
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            roomId = state.roomId,
            userId = state.userId,
            userName = state.userName,
            content = content
        )
        viewModelScope.launch {
            chatRepository.sendMessage(msg)
        }
    }

    fun addComment(elementId: String, content: String, x: Float, y: Float) {
        val state = _uiState.value
        val comment = CanvasComment(
            id = UUID.randomUUID().toString(),
            roomId = state.roomId,
            userId = state.userId,
            userName = state.userName,
            elementId = elementId,
            content = content,
            x = x,
            y = y
        )
        viewModelScope.launch {
            chatRepository.addComment(comment)
        }
    }

    fun onToolSelected(tool: DrawingTool) {
        _uiState.update { it.copy(currentTool = tool) }
    }

    fun onColorSelected(color: Color) {
        _uiState.update { it.copy(currentColor = color) }
    }

    fun onStrokeWidthChanged(width: Float) {
        _uiState.update { it.copy(currentStrokeWidth = width) }
    }

    private fun pushAction(action: CanvasAction) {
        undoStack.add(action)
        redoStack.clear()
        updateUndoRedoStates()
    }

    private fun updateUndoRedoStates() {
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun undo() {
        val action = undoStack.removeLastOrNull() ?: return
        redoStack.add(action)
        performAction(action, isUndo = true)
        updateUndoRedoStates()
    }

    fun redo() {
        val action = redoStack.removeLastOrNull() ?: return
        undoStack.add(action)
        performAction(action, isUndo = false)
        updateUndoRedoStates()
    }

    private fun performAction(action: CanvasAction, isUndo: Boolean) {
        viewModelScope.launch {
            when (action) {
                is CanvasAction.Add -> {
                    if (isUndo) {
                        _elements.removeIf { it.id == action.element.id }
                        canvasRepository.deleteElement(action.element.id)
                    } else {
                        _elements.add(action.element)
                        canvasRepository.addElement(action.element)
                    }
                }
                is CanvasAction.Update -> {
                    val targets = if (isUndo) action.before else action.after
                    targets.forEach { el ->
                        val index = _elements.indexOfFirst { it.id == el.id }
                        if (index != -1) {
                            _elements[index] = el
                            canvasRepository.updateElement(el)
                        }
                    }
                }
                is CanvasAction.Delete -> {
                    if (isUndo) {
                        action.elements.forEach { el ->
                            _elements.add(el)
                            canvasRepository.addElement(el)
                        }
                    } else {
                        action.elements.forEach { el ->
                            _elements.removeIf { it.id == el.id }
                            canvasRepository.deleteElement(el.id)
                        }
                    }
                }
            }
        }
    }

    fun deleteSelectedElements() {
        val selectedIds = _uiState.value.selectedElementIds
        if (selectedIds.isEmpty()) return

        val elementsToDelete = _elements.filter { it.id in selectedIds }
        pushAction(CanvasAction.Delete(elementsToDelete))

        _elements.removeIf { it.id in selectedIds }
        _uiState.update { it.copy(selectedElementIds = emptySet()) }

        viewModelScope.launch {
            elementsToDelete.forEach {
                canvasRepository.deleteElement(it.id)
            }
        }
    }

    private fun snap(value: Float): Float {
        val state = _uiState.value
        return if (state.snapToGrid) {
            Math.round(value / state.gridSize) * state.gridSize
        } else {
            value
        }
    }

    fun onDrawStart(x: Float, y: Float, isShiftPressed: Boolean = false) {
        val state = _uiState.value
        val snappedX = snap(x)
        val snappedY = snap(y)

        if (state.currentTool == DrawingTool.ERASER_STROKE) {
            val elementToErase = CollisionUtils.findTappedElement(x, y, _elements.toList())
            if (elementToErase != null) {
                pushAction(CanvasAction.Delete(listOf(elementToErase)))
                _elements.remove(elementToErase)
                viewModelScope.launch {
                    canvasRepository.deleteElement(elementToErase.id)
                }
            }
            return
        }

        if (state.currentTool == DrawingTool.SELECT) {
            // Check handle hits first
            if (state.selectedElementIds.size == 1) {
                val id = state.selectedElementIds.first()
                _elements.find { it.id == id }?.let { el ->
                    val handle = CollisionUtils.findHandleHit(x, y, el)
                    if (handle != TransformationHandle.NONE) {
                        _uiState.update { it.copy(activeHandle = handle) }
                        selectionStartOffset = Offset(x, y)
                        elementsBeforeMove.clear()
                        elementsBeforeMove.add(el)
                        return
                    }
                }
            }

            val tappedElement = CollisionUtils.findTappedElement(x, y, _elements.toList())
            if (tappedElement != null) {
                val currentSelection = if (isShiftPressed) state.selectedElementIds else emptySet()
                _uiState.update { it.copy(selectedElementIds = currentSelection + tappedElement.id) }

                // Prepare for moving
                selectionStartOffset = Offset(x, y)
                initialElementOffsets.clear()
                elementsBeforeMove.clear()
                _uiState.value.selectedElementIds.forEach { id ->
                    _elements.find { it.id == id }?.let { el ->
                        elementsBeforeMove.add(el)
                        val elOffset = when(el) {
                            is CanvasElement.Rect -> Offset(el.x, el.y)
                            is CanvasElement.Circle -> Offset(el.centerX, el.centerY)
                            is CanvasElement.StickyNote -> Offset(el.x, el.y)
                            is CanvasElement.Text -> Offset(el.x, el.y)
                            is CanvasElement.Image -> Offset(el.x, el.y)
                            is CanvasElement.Path -> if (el.points.isNotEmpty()) Offset(el.points[0].x, el.points[0].y) else Offset.Zero
                            is CanvasElement.Arrow -> Offset(el.startX, el.startY)
                        }
                        initialElementOffsets[id] = elOffset
                    }
                }

            } else {
                // Start selection box
                _uiState.update { it.copy(selectedElementIds = emptySet()) }
                selectionStartOffset = Offset(x, y)
                _uiState.update { it.copy(selectionRect = Rect(x, y, x, y)) }
            }
            return
        }

        val id = UUID.randomUUID().toString()
        currentPathId = id

        val element: CanvasElement? = when (state.currentTool) {
            DrawingTool.FREEHAND -> CanvasElement.Path(
                id = id,
                roomId = state.roomId,
                userId = state.userId,
                color = state.currentColor.toArgb(),
                strokeWidth = state.currentStrokeWidth,
                zIndex = _elements.size,
                points = listOf(Point(snappedX, snappedY))
            )
            DrawingTool.RECTANGLE -> CanvasElement.Rect(
                id = id,
                roomId = state.roomId,
                userId = state.userId,
                color = state.currentColor.toArgb(),
                strokeWidth = state.currentStrokeWidth,
                zIndex = _elements.size,
                x = snappedX,
                y = snappedY,
                width = 0f,
                height = 0f
            )
            DrawingTool.CIRCLE -> CanvasElement.Circle(
                id = id,
                roomId = state.roomId,
                userId = state.userId,
                color = state.currentColor.toArgb(),
                strokeWidth = state.currentStrokeWidth,
                zIndex = _elements.size,
                centerX = snappedX,
                centerY = snappedY,
                radius = 0f
            )
            DrawingTool.ARROW -> CanvasElement.Arrow(
                id = id,
                roomId = state.roomId,
                userId = state.userId,
                color = state.currentColor.toArgb(),
                strokeWidth = state.currentStrokeWidth,
                zIndex = _elements.size,
                startX = snappedX,
                startY = snappedY,
                endX = snappedX,
                endY = snappedY
            )
            DrawingTool.LASER_POINTER -> {
                viewModelScope.launch {
                    canvasRepository.sendCursor(
                        CursorPosition(state.userId, state.roomId, state.userName, x, y, Color.Red.toArgb())
                    )
                }
                null
            }
            else -> null
        }

        if (element != null) {
            _elements.add(element)
            pushAction(CanvasAction.Add(element))
            viewModelScope.launch {
                canvasRepository.addElement(element)
            }
        }
    }

    fun onDrawMove(x: Float, y: Float) {
        val state = _uiState.value
        val snappedX = snap(x)
        val snappedY = snap(y)

        if (state.currentTool == DrawingTool.ERASER_STROKE) {
            val elementToErase = CollisionUtils.findTappedElement(x, y, _elements.toList())
            if (elementToErase != null) {
                pushAction(CanvasAction.Delete(listOf(elementToErase)))
                _elements.remove(elementToErase)
                viewModelScope.launch {
                    canvasRepository.deleteElement(elementToErase.id)
                }
            }
            return
        }

        if (state.currentTool == DrawingTool.SELECT) {
            val start = selectionStartOffset ?: return

            if (state.activeHandle != TransformationHandle.NONE) {
                val elementBefore = elementsBeforeMove.firstOrNull() ?: return
                val id = elementBefore.id
                val index = _elements.indexOfFirst { it.id == id }
                if (index == -1) return

                val deltaX = x - start.x
                val deltaY = y - start.y

                val updatedElement = when (elementBefore) {
                    is CanvasElement.Rect -> {
                        when (state.activeHandle) {
                            TransformationHandle.BOTTOM_RIGHT -> elementBefore.copy(width = elementBefore.width + deltaX, height = elementBefore.height + deltaY)
                            TransformationHandle.TOP_LEFT -> elementBefore.copy(x = elementBefore.x + deltaX, y = elementBefore.y + deltaY, width = elementBefore.width - deltaX, height = elementBefore.height - deltaY)
                            TransformationHandle.TOP_RIGHT -> elementBefore.copy(y = elementBefore.y + deltaY, width = elementBefore.width + deltaX, height = elementBefore.height - deltaY)
                            TransformationHandle.BOTTOM_LEFT -> elementBefore.copy(x = elementBefore.x + deltaX, width = elementBefore.width - deltaX, height = elementBefore.height + deltaY)
                            else -> elementBefore
                        }
                    }
                    is CanvasElement.Circle -> {
                        val dx = x - elementBefore.centerX
                        val dy = y - elementBefore.centerY
                        val newRadius = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                        elementBefore.copy(radius = newRadius)
                    }
                    is CanvasElement.Image -> {
                         when (state.activeHandle) {
                            TransformationHandle.BOTTOM_RIGHT -> elementBefore.copy(width = elementBefore.width + deltaX, height = elementBefore.height + deltaY)
                            else -> elementBefore
                        }
                    }
                    else -> elementBefore
                }
                _elements[index] = updatedElement
                return
            }

            if (initialElementOffsets.isNotEmpty()) { // We are moving elements
                val dragDelta = Offset(x, y) - start
                state.selectedElementIds.forEach { id ->
                    val initialOffset = initialElementOffsets[id] ?: return@forEach
                    val newOffset = initialOffset + dragDelta
                    val snappedOffset = Offset(snap(newOffset.x), snap(newOffset.y))
                    
                    val index = _elements.indexOfFirst { it.id == id }
                    if (index == -1) return@forEach

                    val oldElement = _elements[index]
                    val updatedElement = when (oldElement) {
                        is CanvasElement.Rect -> oldElement.copy(x = snappedOffset.x, y = snappedOffset.y)
                        is CanvasElement.Circle -> oldElement.copy(centerX = snappedOffset.x, centerY = snappedOffset.y)
                        is CanvasElement.StickyNote -> oldElement.copy(x = snappedOffset.x, y = snappedOffset.y)
                        is CanvasElement.Text -> oldElement.copy(x = snappedOffset.x, y = snappedOffset.y)
                        is CanvasElement.Image -> oldElement.copy(x = snappedOffset.x, y = snappedOffset.y)
                        is CanvasElement.Path -> {
                            val deltaX = snappedOffset.x - initialOffset.x
                            val deltaY = snappedOffset.y - initialOffset.y
                            oldElement.copy(points = oldElement.points.map { Point(it.x + deltaX, it.y + deltaY) })
                        }
                        is CanvasElement.Arrow -> {
                            val deltaX = snappedOffset.x - initialOffset.x
                            val deltaY = snappedOffset.y - initialOffset.y
                            oldElement.copy(
                                startX = snappedOffset.x,
                                startY = snappedOffset.y,
                                endX = oldElement.endX + deltaX,
                                endY = oldElement.endY + deltaY
                            )
                        }
                    }
                    _elements[index] = updatedElement
                }

            } else { // We are drawing a selection box
                 _uiState.update { it.copy(selectionRect = Rect(start.x, start.y, x, y).normalize()) }
            }
            return
        }

        if (state.currentTool == DrawingTool.LASER_POINTER) {
            viewModelScope.launch {
                canvasRepository.sendCursor(
                    CursorPosition(state.userId, state.roomId, state.userName, x, y, Color.Red.toArgb())
                )
            }
            return
        }

        val id = currentPathId ?: return
        val index = _elements.indexOfFirst { it.id == id }
        if (index == -1) return

        val element = _elements[index]
        val updatedElement: CanvasElement? = when (element) {
            is CanvasElement.Path -> element.copy(points = element.points + Point(snappedX, snappedY))
            is CanvasElement.Rect -> element.copy(width = snappedX - element.x, height = snappedY - element.y)
            is CanvasElement.Circle -> {
                val dx = snappedX - element.centerX
                val dy = snappedY - element.centerY
                val radius = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                element.copy(radius = snap(radius))
            }
            is CanvasElement.Arrow -> element.copy(endX = snappedX, endY = snappedY)
            else -> null
        }

        if (updatedElement != null) {
            _elements[index] = updatedElement
            // No action push here, we do it in onDrawEnd to avoid spamming the undo stack
            viewModelScope.launch {
                canvasRepository.updateElement(updatedElement)
            }
        }

        viewModelScope.launch {
            canvasRepository.sendCursor(
                CursorPosition(
                    userId = state.userId,
                    roomId = state.roomId,
                    userName = state.userName,
                    x = x,
                    y = y,
                    color = state.currentColor.toArgb()
                )
            )
        }
    }

    fun onDrawEnd() {
        val state = _uiState.value
        if (state.currentTool == DrawingTool.SELECT) {
            if (state.activeHandle != TransformationHandle.NONE) {
                val after = state.selectedElementIds.mapNotNull { id -> _elements.find { it.id == id } }
                if (elementsBeforeMove != after) {
                    pushAction(CanvasAction.Update(elementsBeforeMove.toList(), after))
                    viewModelScope.launch {
                        after.forEach { canvasRepository.updateElement(it) }
                    }
                }
                _uiState.update { it.copy(activeHandle = TransformationHandle.NONE) }
                selectionStartOffset = null
                elementsBeforeMove.clear()
                return
            }

            if (initialElementOffsets.isNotEmpty()) {
                // Finalize move
                val afterMove = state.selectedElementIds.mapNotNull { id -> _elements.find { it.id == id } }
                if (elementsBeforeMove != afterMove) {
                    pushAction(CanvasAction.Update(elementsBeforeMove.toList(), afterMove))
                }

                viewModelScope.launch {
                    state.selectedElementIds.forEach { id ->
                        _elements.find { it.id == id }?.let { element ->
                            canvasRepository.updateElement(element)
                        }
                    }
                }
            } else if (state.selectionRect != null) {
                // Finalize selection box
                val selectedIds = _elements.filter { CollisionUtils.isElementInsideRect(it, state.selectionRect) }
                    .map { it.id }
                    .toSet()
                _uiState.update { it.copy(selectedElementIds = selectedIds) }
            }

            _uiState.update { it.copy(selectionRect = null) }
            selectionStartOffset = null
            initialElementOffsets.clear()
            elementsBeforeMove.clear()
            return
        }

        if (currentPathId != null) {
            val index = _elements.indexOfFirst { it.id == currentPathId }
            if (index != -1) {
                val element = _elements[index]
                if (element is CanvasElement.Path && element.points.size > 2) {
                    val simplifiedPoints = AiUtils.simplifyPath(element.points, 1.5f)
                    val updated = element.copy(points = simplifiedPoints)
                    _elements[index] = updated
                    viewModelScope.launch {
                        canvasRepository.updateElement(updated)
                    }
                }
            }
        }

        currentPathId = null
    }

    fun addText(x: Float, y: Float, text: String) {
        val state = _uiState.value
        val id = UUID.randomUUID().toString()
        val newText = CanvasElement.Text(
            id = id,
            roomId = state.roomId,
            userId = state.userId,
            color = state.currentColor.toArgb(),
            strokeWidth = state.currentStrokeWidth,
            zIndex = _elements.size,
            x = x,
            y = y,
            text = text,
            fontSize = 20f
        )
        _elements.add(newText)
        pushAction(CanvasAction.Add(newText))
        viewModelScope.launch {
            canvasRepository.addElement(newText)
        }
    }

    fun addStickyNote(x: Float, y: Float, text: String, color: Color) {
        val state = _uiState.value
        val id = UUID.randomUUID().toString()
        val newNote = CanvasElement.StickyNote(
            id = id,
            roomId = state.roomId,
            userId = state.userId,
            color = state.currentColor.toArgb(),
            strokeWidth = 0f,
            zIndex = _elements.size,
            x = x,
            y = y,
            text = text,
            backgroundColor = color.toArgb()
        )
        _elements.add(newNote)
        pushAction(CanvasAction.Add(newNote))
        viewModelScope.launch {
            canvasRepository.addElement(newNote)
        }
    }

    fun uploadImage(byteArray: ByteArray, x: Float, y: Float) {
        val state = _uiState.value
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }
                val url = canvasRepository.uploadImage(state.roomId, state.userId, byteArray)
                val id = UUID.randomUUID().toString()
                val newImage = CanvasElement.Image(
                    id = id,
                    roomId = state.roomId,
                    userId = state.userId,
                    color = 0,
                    strokeWidth = 0f,
                    zIndex = _elements.size,
                    x = x,
                    y = y,
                    url = url,
                    width = 300f,
                    height = 300f
                )
                _elements.add(newImage)
                pushAction(CanvasAction.Add(newImage))
                canvasRepository.addElement(newImage)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportAsPng(context: Context) {
        val uri = ExportUtils.exportToPng(context, _elements.toList(), _uiState.value.roomId)
        _uiState.update { it.copy(exportUri = uri) }
    }

    fun exportAsPdf(context: Context) {
        val uri = ExportUtils.exportToPdf(context, _elements.toList(), _uiState.value.roomId)
        _uiState.update { it.copy(exportUri = uri) }
    }

    fun toggleAiAssistant() {
        _uiState.update { it.copy(isAiAssistantVisible = !it.isAiAssistantVisible) }
    }

    fun generateAiIdeas(prompt: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val response = AiUtils.generateContent(prompt)
            _uiState.update { it.copy(aiResponse = response, isLoading = false) }
        }
    }

    fun clearExportUri() {
        _uiState.update { it.copy(exportUri = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
