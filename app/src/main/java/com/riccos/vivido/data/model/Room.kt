package com.riccos.vivido.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Room(
    val id: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("owner_id")
    val ownerId: String,
    @SerialName("is_public")
    val isPublic: Boolean = true,
    @SerialName("is_password_protected")
    val isPasswordProtected: Boolean = false,
    val password: String? = null,
    val type: RoomType = RoomType.DEFAULT,
    val tags: List<String> = emptyList(),
    @SerialName("member_limit")
    val memberLimit: Int = 100,
    @SerialName("is_archived")
    val isArchived: Boolean = false,
    @SerialName("is_read_only")
    val isReadOnly: Boolean = false,
    @SerialName("workspace_id")
    val workspaceId: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("cover_image")
    val coverImage: String? = null,
    val template: CanvasTemplate = CanvasTemplate.NONE
)

@Serializable
data class Workspace(
    val id: String? = null,
    val name: String,
    @SerialName("owner_id")
    val ownerId: String,
    @SerialName("is_personal")
    val isPersonal: Boolean = true,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
enum class RoomType {
    DEFAULT, PRIVATE, PUBLIC, PASSWORD_PROTECTED
}

@Serializable
data class Participant(
    @SerialName("room_id")
    val roomId: String,
    @SerialName("user_id")
    val userId: String,
    val role: String, // "owner", "editor", "viewer"
    @SerialName("joined_at")
    val joinedAt: String? = null
)
