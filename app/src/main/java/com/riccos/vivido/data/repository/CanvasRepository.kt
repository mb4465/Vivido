package com.riccos.vivido.data.repository

import com.riccos.vivido.data.model.CanvasElement
import com.riccos.vivido.data.model.CursorPosition
import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

class CanvasRepository {

    private var presenceChannel: RealtimeChannel? = null
    private var elementsChannel: RealtimeChannel? = null

    suspend fun getElements(roomId: String): List<CanvasElement> {
        return try {
            supabaseClient.from("canvas_elements")
                .select {
                    filter {
                        eq("room_id", roomId)
                    }
                }
                .decodeList<CanvasElement>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun observeElements(roomId: String): Flow<PostgresAction> {
        val channel = elementsChannel ?: supabaseClient.realtime.channel("canvas_elements_$roomId")
        return channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "canvas_elements"
            filter("room_id", FilterOperator.EQ, roomId)
        }
    }

    suspend fun addElement(element: CanvasElement) {
        try {
            supabaseClient.from("canvas_elements").insert(element)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun updateElement(element: CanvasElement) {
        try {
            supabaseClient.from("canvas_elements").update(element) {
                filter {
                    eq("id", element.id)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun deleteElement(elementId: String) {
        try {
            supabaseClient.from("canvas_elements").delete {
                filter {
                    eq("id", elementId)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun uploadImage(roomId: String, userId: String, byteArray: ByteArray): String {
        return try {
            val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.png"
            val path = "${roomId}/$fileName"
            
            val bucket = supabaseClient.storage.from("canvas_images")
            bucket.upload(path, byteArray) {
                upsert = true
            }
            bucket.publicUrl(path)
        } catch (e: Exception) {
            e.printStackTrace()
            throw Exception("Failed to upload image: ${e.localizedMessage}")
        }
    }

    // Realtime Cursors using Broadcast
    fun observeCursors(roomId: String): Flow<CursorPosition> {
        val channel = presenceChannel ?: supabaseClient.realtime.channel("room_presence_$roomId")
        return channel.broadcastFlow<CursorPosition>("cursor")
    }

    suspend fun sendCursor(cursor: CursorPosition) {
        try {
            val channel = presenceChannel ?: supabaseClient.realtime.channel("room_presence_${cursor.roomId}")
            if (channel.status.value == RealtimeChannel.Status.SUBSCRIBED) {
                channel.broadcast("cursor", buildJsonObject {
                    put("userId", cursor.userId)
                    put("roomId", cursor.roomId)
                    put("userName", cursor.userName)
                    put("x", cursor.x)
                    put("y", cursor.y)
                    put("color", cursor.color)
                })
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun joinRoomAndTrackPresence(roomId: String, userId: String, userName: String) {
        try {
            presenceChannel = supabaseClient.realtime.channel("room_presence_$roomId")
            elementsChannel = supabaseClient.realtime.channel("canvas_elements_$roomId")

            // Subscribe
            presenceChannel?.subscribe()
            elementsChannel?.subscribe()

            // Wait for subscription to be confirmed
            presenceChannel?.status?.filter { it == RealtimeChannel.Status.SUBSCRIBED }?.first()

            // Now that we are confirmed subscribed, we can track presence.
            presenceChannel?.track(buildJsonObject {
                put("user_id", userId)
                put("user_name", userName)
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
