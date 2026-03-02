package com.riccos.vivido.ui.rooms

import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riccos.vivido.data.model.Room
import com.riccos.vivido.ui.auth.AuthViewModel
import com.riccos.vivido.ui.theme.*

import com.riccos.vivido.data.model.CanvasTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomListScreen(
    onRoomClick: (String) -> Unit,
    onLogout: () -> Unit,
    roomViewModel: RoomViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    val rooms by roomViewModel.rooms.collectAsState()
    val workspaces by roomViewModel.workspaces.collectAsState()
    val isLoading by roomViewModel.isLoading.collectAsState()
    val error by roomViewModel.error.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateWorkspaceDialog by remember { mutableStateOf(false) }
    var selectedWorkspaceId by remember { mutableStateOf<String?>(null) }
    var showRoomOptionsForId by remember { mutableStateOf<String?>(null) }

    val authState by authViewModel.authState.collectAsState()
    val ownerId = (authState as? io.github.jan.supabase.auth.status.SessionStatus.Authenticated)?.session?.user?.id

    LaunchedEffect(ownerId, selectedWorkspaceId) {
        if (ownerId != null) {
            roomViewModel.fetchWorkspaces(ownerId)
            roomViewModel.fetchRooms(ownerId = ownerId, workspaceId = selectedWorkspaceId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                Icons.Default.Draw,
                                contentDescription = null,
                                modifier = Modifier.padding(6.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Vivido",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.headlineMedium,
                            letterSpacing = 1.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateWorkspaceDialog = true }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "New Workspace", tint = VividPurple)
                    }
                    IconButton(onClick = { roomViewModel.fetchRooms(ownerId = ownerId, workspaceId = selectedWorkspaceId) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = {
                        authViewModel.signOut()
                        onLogout()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            LargeFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Room", modifier = Modifier.size(36.dp))
            }
        }
    ) { padding ->
        Column(modifier = Modifier
            .padding(padding)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)) {
            
            // Welcome Section
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    "Creative Workspaces",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (workspaces.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = workspaces.indexOfFirst { it.id == selectedWorkspaceId }.let { if (it == -1) 0 else it + 1 },
                    edgePadding = 16.dp,
                    divider = {},
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[workspaces.indexOfFirst { it.id == selectedWorkspaceId }.let { if (it == -1) 0 else it + 1 }]),
                            color = MaterialTheme.colorScheme.primary,
                            height = 3.dp
                        )
                    },
                    containerColor = Color.Transparent
                ) {
                    Tab(
                        selected = selectedWorkspaceId == null,
                        onClick = { selectedWorkspaceId = null },
                        text = { Text("All Scenes", fontWeight = if (selectedWorkspaceId == null) FontWeight.Bold else FontWeight.Normal) }
                    )
                    workspaces.forEach { workspace ->
                        Tab(
                            selected = selectedWorkspaceId == workspace.id,
                            onClick = { selectedWorkspaceId = workspace.id },
                            text = { Text(workspace.name, fontWeight = if (selectedWorkspaceId == workspace.id) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
            }

            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth()) {
                if (isLoading && rooms.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (error != null && rooms.isEmpty()) {
                    Text(
                        text = error ?: "Unknown error",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (rooms.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.DashboardCustomize,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No rooms available. Create one!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(rooms) { index, room ->
                            val cardColor = when (index % 5) {
                                0 -> VividBlue.copy(alpha = 0.15f)
                                1 -> VividPurple.copy(alpha = 0.15f)
                                2 -> VividOrange.copy(alpha = 0.15f)
                                3 -> VividGreen.copy(alpha = 0.15f)
                                else -> VividYellow.copy(alpha = 0.15f)
                            }
                            val accentColor = when (index % 5) {
                                0 -> VividBlue
                                1 -> VividPurple
                                2 -> VividOrange
                                3 -> VividGreen
                                else -> VividYellow
                            }

                            var visible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { visible = true }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = visible,
                                enter = slideInHorizontally(
                                    initialOffsetX = { it },
                                    animationSpec = tween(durationMillis = 300, delayMillis = index * 50)
                                ) + fadeIn(animationSpec = tween(300, delayMillis = index * 50))
                            ) {
                                RoomItem(
                                    room = room,
                                    onClick = { onRoomClick(room.id!!) },
                                    onOptionsClick = { showRoomOptionsForId = room.id },
                                    backgroundColor = cardColor,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoomOptionsForId != null) {
        val room = rooms.find { it.id == showRoomOptionsForId }
        if (room != null) {
            AlertDialog(
                onDismissRequest = { showRoomOptionsForId = null },
                title = { Text(room.name) },
                text = { Text("What would you like to do with this room?") },
                confirmButton = {
                    Button(
                        onClick = {
                            roomViewModel.archiveRoom(room.id!!, ownerId)
                            showRoomOptionsForId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Archive Room")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRoomOptionsForId = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (showCreateWorkspaceDialog) {
        var wsName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateWorkspaceDialog = false },
            title = { Text("Create Workspace") },
            text = {
                OutlinedTextField(
                    value = wsName,
                    onValueChange = { wsName = it },
                    label = { Text("Workspace Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (ownerId != null) {
                        roomViewModel.createWorkspace(wsName, ownerId)
                        showCreateWorkspaceDialog = false
                    }
                }) {
                    Text("Create")
                }
            }
        )
    }
    
    if (showCreateDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, description, isPublic, template, isPasswordProtected, password ->
                if (ownerId != null) {
                    roomViewModel.createRoom(
                        name = name,
                        description = description,
                        ownerId = ownerId,
                        isPublic = isPublic,
                        template = template,
                        workspaceId = selectedWorkspaceId,
                        isPasswordProtected = isPasswordProtected,
                        password = password
                    )
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
fun RoomItem(
    room: Room,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.2f)
            ) {
                Icon(
                    imageVector = when(room.template) {
                        CanvasTemplate.MIND_MAP -> Icons.Default.Hub
                        CanvasTemplate.FLOWCHART -> Icons.Default.AccountTree
                        else -> Icons.Default.Brush
                    },
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp),
                    tint = accentColor
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!room.description.isNullOrBlank()) {
                    Text(
                        text = room.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (room.isPasswordProtected) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (room.isPublic) "Collaborative" else "Private Workspace",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }
            IconButton(onClick = onOptionsClick) {
                Icon(Icons.Default.MoreVert, contentDescription = "Options")
            }
        }
    }
}

@Composable
fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String?, Boolean, CanvasTemplate, Boolean, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var isPasswordProtected by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(CanvasTemplate.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Room") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Room Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Text("Select Template", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TemplateChip("None", selectedTemplate == CanvasTemplate.NONE) { selectedTemplate = CanvasTemplate.NONE }
                    TemplateChip("Mind Map", selectedTemplate == CanvasTemplate.MIND_MAP) { selectedTemplate = CanvasTemplate.MIND_MAP }
                    TemplateChip("Flowchart", selectedTemplate == CanvasTemplate.FLOWCHART) { selectedTemplate = CanvasTemplate.FLOWCHART }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPublic, onCheckedChange = { isPublic = it })
                    Text("Public Room")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPasswordProtected, onCheckedChange = { isPasswordProtected = it })
                    Text("Password Protected")
                }

                if (isPasswordProtected) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        description.ifBlank { null },
                        isPublic,
                        selectedTemplate,
                        isPasswordProtected,
                        if (isPasswordProtected) password else null
                    )
                },
                enabled = name.isNotBlank() && (!isPasswordProtected || password.isNotBlank())
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) }
    )
}
