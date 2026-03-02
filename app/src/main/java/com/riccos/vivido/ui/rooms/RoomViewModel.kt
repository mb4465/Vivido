package com.riccos.vivido.ui.rooms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.riccos.vivido.data.model.CanvasTemplate
import com.riccos.vivido.data.model.Room
import com.riccos.vivido.data.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RoomViewModel(private val repository: RoomRepository = RoomRepository()) : ViewModel() {

    private val _rooms = MutableStateFlow<List<Room>>(emptyList())
    val rooms: StateFlow<List<Room>> = _rooms.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _workspaces = MutableStateFlow<List<com.riccos.vivido.data.model.Workspace>>(emptyList())
    val workspaces: StateFlow<List<com.riccos.vivido.data.model.Workspace>> = _workspaces.asStateFlow()

    fun fetchRooms(ownerId: String? = null, workspaceId: String? = null, isArchived: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val fetchedRooms = repository.getRooms(ownerId = ownerId, workspaceId = workspaceId, isArchived = isArchived)
                if (fetchedRooms.isEmpty() && ownerId != null) {
                    _rooms.value = getDummyRooms(ownerId)
                } else {
                    _rooms.value = fetchedRooms
                }
            } catch (e: Exception) {
                _error.value = e.message
                if (ownerId != null) _rooms.value = getDummyRooms(ownerId)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun getDummyRooms(ownerId: String): List<Room> {
        return listOf(
            Room(id = "1", name = "Project Phoenix", description = "Next-gen architecture brainstorming", ownerId = ownerId, template = CanvasTemplate.MIND_MAP, isPublic = true),
            Room(id = "2", name = "User Flow v2", description = "Onboarding experience redesign", ownerId = ownerId, template = CanvasTemplate.FLOWCHART, isPublic = false),
            Room(id = "3", name = "Daily Standup", description = "Notes and blockers for the week", ownerId = ownerId, template = CanvasTemplate.NONE, isPublic = true),
            Room(id = "4", name = "Brand Guidelines", description = "Color palette and logo variations", ownerId = ownerId, template = CanvasTemplate.NONE, isPublic = true, isPasswordProtected = true),
            Room(id = "5", name = "Marketing Strategy", description = "Q4 Campaign planning", ownerId = ownerId, template = CanvasTemplate.MIND_MAP, isPublic = false)
        )
    }

    fun fetchWorkspaces(ownerId: String) {
        viewModelScope.launch {
            try {
                val fetchedWorkspaces = repository.getWorkspaces(ownerId)
                if (fetchedWorkspaces.isEmpty()) {
                    _workspaces.value = listOf(
                        com.riccos.vivido.data.model.Workspace(id = "ws1", name = "Engineering", ownerId = ownerId),
                        com.riccos.vivido.data.model.Workspace(id = "ws2", name = "Design", ownerId = ownerId),
                        com.riccos.vivido.data.model.Workspace(id = "ws3", name = "Personal", ownerId = ownerId)
                    )
                } else {
                    _workspaces.value = fetchedWorkspaces
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun createWorkspace(name: String, ownerId: String) {
        viewModelScope.launch {
            try {
                repository.createWorkspace(name, ownerId)
                fetchWorkspaces(ownerId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun createRoom(
        name: String, 
        description: String?, 
        ownerId: String, 
        isPublic: Boolean, 
        template: CanvasTemplate = CanvasTemplate.NONE,
        workspaceId: String? = null,
        isPasswordProtected: Boolean = false,
        password: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                repository.createRoom(
                    name = name,
                    description = description,
                    ownerId = ownerId,
                    isPublic = isPublic,
                    template = template,
                    workspaceId = workspaceId,
                    isPasswordProtected = isPasswordProtected,
                    password = password
                )
                fetchRooms(ownerId = ownerId, workspaceId = workspaceId) // Refresh list
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun archiveRoom(roomId: String, ownerId: String?) {
        viewModelScope.launch {
            try {
                repository.archiveRoom(roomId)
                fetchRooms(ownerId = ownerId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
}
