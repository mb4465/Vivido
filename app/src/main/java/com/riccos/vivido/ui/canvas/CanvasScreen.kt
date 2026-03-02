package com.riccos.vivido.ui.canvas

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.riccos.vivido.data.model.CanvasComment
import com.riccos.vivido.data.model.CanvasElement
import com.riccos.vivido.data.model.ChatMessage
import com.riccos.vivido.data.model.DrawingTool
import com.riccos.vivido.data.model.CursorPosition
import com.riccos.vivido.ui.theme.*
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CanvasScreen(
    roomId: String,
    userId: String,
    userName: String,
    viewModel: CanvasViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val elements = viewModel.elements
    val cursors = viewModel.cursors
    val messages = viewModel.messages
    val comments = viewModel.comments
    val context = LocalContext.current
    val density = LocalDensity.current
    var showExportMenu by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val byteArray = inputStream?.readBytes()
            if (byteArray != null) {
                viewModel.uploadImage(byteArray, 100f, 100f)
            }
        }
    }

    LaunchedEffect(roomId) {
        viewModel.initRoom(roomId, userId, userName)
    }

    LaunchedEffect(uiState.exportUri) {
        uiState.exportUri?.let { uri ->
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, context.contentResolver.getType(uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Export"))
            viewModel.clearExportUri()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { 
                        Column {
                            Text(
                                "Vivido", 
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                roomId.take(8), 
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleFollowMode() }) {
                            Icon(
                                if (uiState.isFollowMode) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Follow Mode",
                                tint = if (uiState.isFollowMode) VividBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleGrid() }) {
                            Icon(
                                if (uiState.showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                contentDescription = "Grid",
                                tint = if (uiState.showGrid) VividGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleAiAssistant() }) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Assistant",
                                tint = if (uiState.isAiAssistantVisible) VividPurple else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleChat() }) {
                            Icon(
                                if (uiState.isChatVisible) Icons.Rounded.ChatBubble else Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Toggle Chat",
                                tint = if (uiState.isChatVisible) VividOrange else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box {
                            IconButton(onClick = { showExportMenu = true }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export")
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export as PNG") },
                                    onClick = {
                                        viewModel.exportAsPng(context)
                                        showExportMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = VividBlue) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export as PDF") },
                                    onClick = {
                                        viewModel.exportAsPdf(context)
                                        showExportMenu = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.Red) }
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = uiState.canUndo
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = "Undo")
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = uiState.canRedo
                        ) {
                            Icon(Icons.Rounded.Redo, contentDescription = "Redo")
                        }
                    }
                )

                val currentError = uiState.errorMessage
                if (currentError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Error, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = currentError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column {
                if (uiState.currentTool == DrawingTool.TEXT) {
                    var textInput by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Enter text") }
                        )
                        IconButton(onClick = {
                            if (textInput.isNotEmpty()) {
                                viewModel.addText(500f, 500f, textInput)
                                textInput = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Add Text")
                        }
                    }
                }
                CanvasToolbar(
                    currentTool = uiState.currentTool,
                    onToolSelected = { tool: DrawingTool ->
                        if (tool == DrawingTool.IMAGE) {
                            imagePickerLauncher.launch("image/*")
                        } else {
                            viewModel.onToolSelected(tool)
                        }
                    },
                    currentColor = uiState.currentColor,
                    onColorSelected = viewModel::onColorSelected
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, _, _ ->
                            if (!uiState.isFollowMode) {
                                viewModel.updatePan(pan)
                            }
                        }
                    }
                    .graphicsLayer {
                        translationX = uiState.panOffset.x
                        translationY = uiState.panOffset.y
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(uiState.currentTool) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    viewModel.onDrawStart(
                                        offset.x - uiState.panOffset.x,
                                        offset.y - uiState.panOffset.y
                                    )
                                },
                                onDrag = { change, _ ->
                                    viewModel.onDrawMove(
                                        change.position.x - uiState.panOffset.x,
                                        change.position.y - uiState.panOffset.y
                                    )
                                },
                                onDragEnd = {
                                    viewModel.onDrawEnd()
                                }
                            )
                        }
                ) {
                    if (uiState.showGrid) {
                        val gridSize = uiState.gridSize
                        val startX = (-uiState.panOffset.x % gridSize) - gridSize
                        val startY = (-uiState.panOffset.y % gridSize) - gridSize
                        
                        for (x in 0..size.width.toInt() step gridSize.toInt()) {
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.5f),
                                start = Offset(x.toFloat() + startX % gridSize, 0f),
                                end = Offset(x.toFloat() + startX % gridSize, size.height),
                                strokeWidth = 1f
                            )
                        }
                        for (y in 0..size.height.toInt() step gridSize.toInt()) {
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.5f),
                                start = Offset(0f, y.toFloat() + startY % gridSize),
                                end = Offset(size.width, y.toFloat() + startY % gridSize),
                                strokeWidth = 1f
                            )
                        }
                    }

                    elements.forEach { element ->
                        val isSelected = uiState.selectedElementIds.contains(element.id)
                        when (element) {
                            is CanvasElement.Path -> {
                                if (element.points.size > 1) {
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        moveTo(element.points[0].x, element.points[0].y)
                                        for (i in 1 until element.points.size) {
                                            lineTo(element.points[i].x, element.points[i].y)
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
                                    if (isSelected) {
                                        drawPath(
                                            path = path,
                                            color = Color.Blue.copy(alpha = 0.5f),
                                            style = Stroke(
                                                width = element.strokeWidth + 4f,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                            )
                                        )
                                        if (uiState.selectedElementIds.size == 1) {
                                            drawHandles(element)
                                        }
                                    }
                                }
                            }
                            is CanvasElement.Rect -> {
                                val rectColor = Color(element.color)
                                drawRect(
                                    color = rectColor,
                                    topLeft = Offset(element.x, element.y),
                                    size = Size(element.width, element.height),
                                    style = Stroke(width = element.strokeWidth)
                                )
                                if (isSelected) {
                                    drawRect(
                                        color = Color.Blue,
                                        topLeft = Offset(element.x - 4, element.y - 4),
                                        size = Size(element.width + 8, element.height + 8),
                                        style = Stroke(
                                            width = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                        )
                                    )
                                    if (uiState.selectedElementIds.size == 1) {
                                        drawHandles(element)
                                    }
                                }
                            }
                            is CanvasElement.Circle -> {
                                drawCircle(
                                    color = Color(element.color),
                                    center = Offset(element.centerX, element.centerY),
                                    radius = element.radius,
                                    style = Stroke(width = element.strokeWidth)
                                )
                                if (isSelected) {
                                    drawCircle(
                                        color = Color.Blue,
                                        center = Offset(element.centerX, element.centerY),
                                        radius = element.radius + 4,
                                        style = Stroke(
                                            width = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                        )
                                    )
                                    if (uiState.selectedElementIds.size == 1) {
                                        drawHandles(element)
                                    }
                                }
                            }
                            is CanvasElement.Arrow -> {
                                drawArrow(element)
                                if (isSelected) {
                                    drawLine(
                                        color = Color.Blue.copy(alpha = 0.5f),
                                        start = Offset(element.startX, element.startY),
                                        end = Offset(element.endX, element.endY),
                                        strokeWidth = element.strokeWidth + 4f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                    )
                                    if (uiState.selectedElementIds.size == 1) {
                                        drawHandles(element)
                                    }
                                }
                            }
                            is CanvasElement.Text -> {
                                drawContext.canvas.nativeCanvas.drawText(
                                    element.text,
                                    element.x,
                                    element.y,
                                    android.graphics.Paint().apply {
                                        color = element.color
                                        textSize = element.fontSize * density.density
                                    }
                                )
                                if (isSelected) {
                                    drawRect(
                                        color = Color.Blue,
                                        topLeft = Offset(element.x, element.y - element.fontSize * density.density),
                                        size = Size(200f, element.fontSize * density.density),
                                        style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
                                    )
                                    if (uiState.selectedElementIds.size == 1) {
                                        drawHandles(element)
                                    }
                                }
                            }
                            is CanvasElement.StickyNote -> {
                                val sizePx = 150.dp.toPx()
                                drawRect(
                                    color = Color(element.backgroundColor),
                                    topLeft = Offset(element.x, element.y),
                                    size = Size(sizePx, sizePx)
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    element.text,
                                    element.x + 10.dp.toPx(),
                                    element.y + 30.dp.toPx(),
                                    android.graphics.Paint().apply {
                                        color = android.graphics.Color.BLACK
                                        textSize = 14f * density.density
                                    }
                                )
                                if (isSelected) {
                                    drawRect(
                                        color = Color.Blue,
                                        topLeft = Offset(element.x - 2, element.y - 2),
                                        size = Size(sizePx + 4, sizePx + 4),
                                        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                                    )
                                    if (uiState.selectedElementIds.size == 1) {
                                        drawHandles(element)
                                    }
                                }
                            }
                            is CanvasElement.Image -> {
                                // Handled in Composable overlay
                            }
                        }
                    }

                    // Draw selection rectangle
                    uiState.selectionRect?.let { rect ->
                        drawRect(
                            color = Color.Blue.copy(alpha = 0.2f),
                            topLeft = rect.topLeft,
                            size = rect.size
                        )
                        drawRect(
                            color = Color.Blue,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                        )
                    }

                    cursors.forEach { (_, cursor) ->
                        drawCursor(cursor, density.density)
                    }
                }

                elements.filterIsInstance<CanvasElement.Image>().forEach { image ->
                    val isSelected = uiState.selectedElementIds.contains(image.id)
                    AsyncImage(
                        model = image.url,
                        contentDescription = null,
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = image.x
                                translationY = image.y
                            }
                            .size(image.width.dp, image.height.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (isSelected) 4.dp else 2.dp,
                                color = if (isSelected) Color.Blue else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            comments.forEach { comment ->
                CommentOverlay(comment, uiState.panOffset)
            }

            AnimatedVisibility(
                visible = uiState.isAiAssistantVisible,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(300.dp)
                    .padding(end = if (uiState.isChatVisible) 300.dp else 0.dp),
                enter = slideInHorizontally(initialOffsetX = { it }),
                exit = slideOutHorizontally(targetOffsetX = { it })
            ) {
                AiAssistantSidebar(
                    response = uiState.aiResponse,
                    onGenerate = viewModel::generateAiIdeas,
                    onClose = { viewModel.toggleAiAssistant() }
                )
            }

            AnimatedVisibility(
                visible = uiState.isChatVisible,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(300.dp),
                enter = slideInHorizontally(initialOffsetX = { it }),
                exit = slideOutHorizontally(targetOffsetX = { it })
            ) {
                ChatSidebar(
                    currentUserId = uiState.userId,
                    messages = messages,
                    onSendMessage = viewModel::sendMessage,
                    onClose = { viewModel.toggleChat() }
                )
            }
            
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHandles(element: CanvasElement) {
    val bounds = com.riccos.vivido.util.CollisionUtils.getElementBounds(element)
    val handleSize = 8f
    val handleColor = Color.White
    val borderColor = Color.Blue

    val corners = listOf(bounds.topLeft, bounds.topRight, bounds.bottomLeft, bounds.bottomRight)
    corners.forEach { pos ->
        drawCircle(color = borderColor, center = pos, radius = handleSize + 2f)
        drawCircle(color = handleColor, center = pos, radius = handleSize)
    }

    // Rotation handle
    val rotPos = Offset((bounds.left + bounds.right) / 2f, bounds.top - 40f)
    drawLine(color = borderColor, start = Offset((bounds.left + bounds.right) / 2f, bounds.top), end = rotPos, strokeWidth = 2f)
    drawCircle(color = borderColor, center = rotPos, radius = handleSize + 2f)
    drawCircle(color = handleColor, center = rotPos, radius = handleSize)
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrow(arrow: CanvasElement.Arrow) {
    val start = Offset(arrow.startX, arrow.startY)
    val end = Offset(arrow.endX, arrow.endY)
    val color = Color(arrow.color)
    val strokeWidth = arrow.strokeWidth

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

    val path = androidx.compose.ui.graphics.Path().apply {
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

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCursor(cursor: CursorPosition, density: Float) {
    val color = Color(cursor.color)
    val pos = Offset(cursor.x, cursor.y)
    
    drawCircle(
        color = color,
        center = pos,
        radius = 8f
    )
    
    drawContext.canvas.nativeCanvas.drawText(
        cursor.userName,
        pos.x + 15f,
        pos.y + 5f,
        android.graphics.Paint().apply {
            this.color = cursor.color
            textSize = 12f * density
            isFakeBoldText = true
        }
    )
    
    if (cursor.color == android.graphics.Color.RED) {
        drawCircle(
            color = Color.Red.copy(alpha = 0.3f),
            center = pos,
            radius = 20f
        )
    }
}

@Composable
fun CommentOverlay(comment: CanvasComment, panOffset: Offset) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "commentScale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = comment.x + panOffset.x
                translationY = comment.y + panOffset.y
                scaleX = scale
                scaleY = scale
                alpha = scale
            }
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .widthIn(max = 150.dp)
    ) {
        Column {
            Text(
                text = comment.userName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = comment.content,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun AiAssistantSidebar(
    response: String?,
    onGenerate: (String) -> Unit,
    onClose: () -> Unit
) {
    var prompt by remember { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AI Assistant",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("What can I help with?") },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g., Generate mind map for a store app") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onGenerate(prompt) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate")
                }

                if (response != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "AI Suggestions:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Text(
                            text = response,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatSidebar(
    currentUserId: String,
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Chat",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                reverseLayout = true
            ) {
                items(messages.reversed()) { message ->
                    ChatMessageItem(message, message.userId == currentUserId)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            ChatInput(onSendMessage = onSendMessage)
        }
    }
}

@Composable
fun ChatMessageItem(message: ChatMessage, isMe: Boolean) {
    val alignment = if (isMe) Alignment.End else Alignment.Start
    val bgColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val contentColor = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    val shape = if (isMe) {
        RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (!isMe) {
            Text(
                text = message.userName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
        }
        Surface(
            color = bgColor,
            contentColor = contentColor,
            shape = shape,
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 240.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
fun ChatInput(onSendMessage: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Row(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Type a message...") },
            shape = RoundedCornerShape(24.dp),
            trailingIcon = {
                IconButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSendMessage(text)
                            text = ""
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CanvasToolbar(
    currentTool: DrawingTool,
    onToolSelected: (DrawingTool) -> Unit,
    currentColor: Color,
    onColorSelected: (Color) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        tonalElevation = 8.dp,
        modifier = Modifier
            .padding(16.dp)
            .animateContentSize()
            .shadow(12.dp, RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isExpanded) {
                Column(
                    modifier = Modifier.padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolButton(Icons.Rounded.Edit, currentTool == DrawingTool.FREEHAND) { onToolSelected(DrawingTool.FREEHAND) }
                        ToolButton(Icons.Rounded.Square, currentTool == DrawingTool.RECTANGLE) { onToolSelected(DrawingTool.RECTANGLE) }
                        ToolButton(Icons.Rounded.Circle, currentTool == DrawingTool.CIRCLE) { onToolSelected(DrawingTool.CIRCLE) }
                        ToolButton(Icons.Rounded.TrendingFlat, currentTool == DrawingTool.ARROW) { onToolSelected(DrawingTool.ARROW) }
                        ToolButton(Icons.Rounded.TextFields, currentTool == DrawingTool.TEXT) { onToolSelected(DrawingTool.TEXT) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolButton(Icons.Rounded.Note, currentTool == DrawingTool.STICKY_NOTE) { onToolSelected(DrawingTool.STICKY_NOTE) }
                        ToolButton(Icons.Rounded.Image, currentTool == DrawingTool.IMAGE) { onToolSelected(DrawingTool.IMAGE) }
                        ToolButton(Icons.Rounded.FlashlightOn, currentTool == DrawingTool.LASER_POINTER) { onToolSelected(DrawingTool.LASER_POINTER) }
                        ToolButton(Icons.Rounded.AutoFixNormal, currentTool == DrawingTool.ERASER_STROKE) { onToolSelected(DrawingTool.ERASER_STROKE) }
                        ToolButton(Icons.Rounded.PanTool, currentTool == DrawingTool.SELECT) { onToolSelected(DrawingTool.SELECT) }
                    }
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorButton(Color.Black, currentColor == Color.Black) { onColorSelected(Color.Black) }
                        ColorButton(VividBlue, currentColor == VividBlue) { onColorSelected(VividBlue) }
                        ColorButton(VividPurple, currentColor == VividPurple) { onColorSelected(VividPurple) }
                        ColorButton(VividOrange, currentColor == VividOrange) { onColorSelected(VividOrange) }
                        ColorButton(VividGreen, currentColor == VividGreen) { onColorSelected(VividGreen) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorButton(VividYellow, currentColor == VividYellow) { onColorSelected(VividYellow) }
                        ColorButton(Color.White, currentColor == Color.White) { onColorSelected(Color.White) }
                        ColorButton(Color.Red, currentColor == Color.Red) { onColorSelected(Color.Red) }
                        ColorButton(Color.Blue, currentColor == Color.Blue) { onColorSelected(Color.Blue) }
                        ColorButton(Color.Green, currentColor == Color.Green) { onColorSelected(Color.Green) }
                    }
                }
            }
            
            IconButton(onClick = { isExpanded = !isExpanded }) {
                Icon(
                    if (isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Toggle Toolbar"
                )
            }
        }
    }
}

@Composable
fun ToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(icon, contentDescription = null)
    }
}

@Composable
fun ColorButton(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .clickable { onClick() }
    )
}
