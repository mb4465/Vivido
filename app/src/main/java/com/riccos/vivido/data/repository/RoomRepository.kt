package com.riccos.vivido.data.repository

import com.riccos.vivido.data.model.Participant
import com.riccos.vivido.data.model.Room
import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import com.riccos.vivido.data.model.CanvasElement
import com.riccos.vivido.data.model.CanvasTemplate
import com.riccos.vivido.data.model.Point
import java.util.UUID
import android.graphics.Color as AndroidColor

class RoomRepository {
    private val postgrest = supabaseClient.postgrest

    suspend fun createRoom(
        name: String, 
        description: String?, 
        ownerId: String, 
        isPublic: Boolean,
        template: CanvasTemplate = CanvasTemplate.NONE,
        workspaceId: String? = null,
        isPasswordProtected: Boolean = false,
        password: String? = null
    ): Room? = withContext(Dispatchers.IO) {
        try {
            val room = Room(
                name = name,
                description = description,
                ownerId = ownerId,
                isPublic = isPublic,
                workspaceId = workspaceId,
                isPasswordProtected = isPasswordProtected,
                password = password,
                template = template
            )
            val insertedRoom = postgrest.from("rooms").insert(room) {
                select()
            }.decodeSingle<Room>()

            val roomId = insertedRoom.id!!

            // Add owner as participant
            val participant = Participant(
                roomId = roomId,
                userId = ownerId,
                role = "owner"
            )
            postgrest.from("room_members").insert(participant)

            // Apply Template
            applyTemplate(roomId, ownerId, template)

            insertedRoom
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private suspend fun applyTemplate(roomId: String, userId: String, template: CanvasTemplate) {
        val elements = when (template) {
            CanvasTemplate.MIND_MAP -> createMindMapTemplate(roomId, userId)
            CanvasTemplate.FLOWCHART -> createFlowchartTemplate(roomId, userId)
            CanvasTemplate.NONE -> emptyList()
        }
        
        if (elements.isNotEmpty()) {
            postgrest.from("canvas_elements").insert(elements)
        }
    }

    private fun createMindMapTemplate(roomId: String, userId: String): List<CanvasElement> {
        val centerX = 540f
        val centerY = 800f
        val list = mutableListOf<CanvasElement>()
        
        // Central Node
        list.add(CanvasElement.Circle(
            id = UUID.randomUUID().toString(),
            roomId = roomId,
            userId = userId,
            color = AndroidColor.BLUE,
            strokeWidth = 5f,
            zIndex = 0,
            centerX = centerX,
            centerY = centerY,
            radius = 100f
        ))
        list.add(CanvasElement.Text(
            id = UUID.randomUUID().toString(),
            roomId = roomId,
            userId = userId,
            color = AndroidColor.WHITE,
            strokeWidth = 0f,
            zIndex = 1,
            x = centerX - 40f,
            y = centerY + 10f,
            text = "Idea",
            fontSize = 24f
        ))

        // Branches
        val branches = listOf(
            Point(centerX - 300f, centerY - 200f),
            Point(centerX + 300f, centerY - 200f),
            Point(centerX - 300f, centerY + 200f),
            Point(centerX + 300f, centerY + 200f)
        )

        branches.forEachIndexed { index, point ->
            list.add(CanvasElement.Arrow(
                id = UUID.randomUUID().toString(),
                roomId = roomId,
                userId = userId,
                color = AndroidColor.GRAY,
                strokeWidth = 3f,
                zIndex = 2,
                startX = centerX,
                startY = centerY,
                endX = point.x,
                endY = point.y
            ))
            list.add(CanvasElement.Rect(
                id = UUID.randomUUID().toString(),
                roomId = roomId,
                userId = userId,
                color = AndroidColor.DKGRAY,
                strokeWidth = 2f,
                zIndex = 3,
                x = point.x - 50f,
                y = point.y - 30f,
                width = 100f,
                height = 60f
            ))
        }

        return list
    }

    private fun createFlowchartTemplate(roomId: String, userId: String): List<CanvasElement> {
        val startX = 540f
        val startY = 200f
        val list = mutableListOf<CanvasElement>()

        // Start Node
        list.add(CanvasElement.Rect(
            id = UUID.randomUUID().toString(),
            roomId = roomId,
            userId = userId,
            color = AndroidColor.GREEN,
            strokeWidth = 4f,
            zIndex = 0,
            x = startX - 80f,
            y = startY,
            width = 160f,
            height = 80f
        ))
        
        // Process Node
        val processY = startY + 250f
        list.add(CanvasElement.Arrow(
            id = UUID.randomUUID().toString(),
            roomId = roomId,
            userId = userId,
            color = AndroidColor.BLACK,
            strokeWidth = 3f,
            zIndex = 1,
            startX = startX,
            startY = startY + 80f,
            endX = startX,
            endY = processY
        ))
        list.add(CanvasElement.Rect(
            id = UUID.randomUUID().toString(),
            roomId = roomId,
            userId = userId,
            color = AndroidColor.CYAN,
            strokeWidth = 4f,
            zIndex = 2,
            x = startX - 100f,
            y = processY,
            width = 200f,
            height = 100f
        ))

        return list
    }

    suspend fun getRooms(
        ownerId: String? = null,
        isPublic: Boolean? = null,
        isArchived: Boolean? = null,
        workspaceId: String? = null
    ): List<Room> = withContext(Dispatchers.IO) {
        try {
            postgrest.from("rooms").select {
                filter {
                    if (ownerId != null) eq("owner_id", ownerId)
                    if (isPublic != null) eq("is_public", isPublic)
                    if (workspaceId != null) eq("workspace_id", workspaceId)
                    if (isArchived != null) eq("is_archived", isArchived)
                }
            }.decodeList<Room>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun createWorkspace(name: String, ownerId: String, isPersonal: Boolean = false): com.riccos.vivido.data.model.Workspace? = withContext(Dispatchers.IO) {
        try {
            val workspace = com.riccos.vivido.data.model.Workspace(name = name, ownerId = ownerId, isPersonal = isPersonal)
            postgrest.from("workspaces").insert(workspace) {
                select()
            }.decodeSingle<com.riccos.vivido.data.model.Workspace>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getWorkspaces(ownerId: String): List<com.riccos.vivido.data.model.Workspace> = withContext(Dispatchers.IO) {
        try {
            postgrest.from("workspaces").select {
                filter {
                    eq("owner_id", ownerId)
                }
            }.decodeList<com.riccos.vivido.data.model.Workspace>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun updateRoom(room: Room) = withContext(Dispatchers.IO) {
        postgrest.from("rooms").update(room) {
            filter {
                eq("id", room.id!!)
            }
        }
    }

    suspend fun archiveRoom(roomId: String) = withContext(Dispatchers.IO) {
        postgrest.from("rooms").update(mapOf("is_archived" to true)) {
            filter {
                eq("id", roomId)
            }
        }
    }

    suspend fun deleteRoom(roomId: String) = withContext(Dispatchers.IO) {
        postgrest.from("rooms").delete {
            filter {
                eq("id", roomId)
            }
        }
    }

    suspend fun joinRoom(roomId: String, userId: String): Unit = withContext(Dispatchers.IO) {
        val participant = Participant(
            roomId = roomId,
            userId = userId,
            role = "editor"
        )
        postgrest.from("room_members").insert(participant)
    }

    suspend fun getRoomParticipants(roomId: String): List<Participant> = withContext(Dispatchers.IO) {
        postgrest.from("room_members").select {
            filter {
                eq("room_id", roomId)
            }
        }.decodeList<Participant>()
    }
}
