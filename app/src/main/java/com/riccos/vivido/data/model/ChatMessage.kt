package com.riccos.vivido.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val id: String = "",
    @SerialName("room_id")
    val roomId: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("user_name")
    val userName: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class CanvasComment(
    val id: String = "",
    @SerialName("room_id")
    val roomId: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("user_name")
    val userName: String,
    @SerialName("element_id")
    val elementId: String, // ID of the canvas element it's attached to
    val content: String,
    val x: Float,
    val y: Float,
    val timestamp: Long = System.currentTimeMillis()
)
