package com.riccos.vivido.data.repository

import com.riccos.vivido.data.model.CanvasComment
import com.riccos.vivido.data.model.ChatMessage
import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class ChatRepository {

    suspend fun getMessages(roomId: String): List<ChatMessage> {
        return try {
            supabaseClient.from("chat_messages")
                .select {
                    filter {
                        eq("room_id", roomId)
                    }
                }
                .decodeList<ChatMessage>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun observeMessages(roomId: String): Flow<PostgresAction> {
        val channel = supabaseClient.realtime.channel("chat_room_$roomId")
        return channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "chat_messages"
            filter("room_id", FilterOperator.EQ, roomId)
        }
    }

    suspend fun sendMessage(message: ChatMessage) {
        try {
            supabaseClient.from("chat_messages").insert(message)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun getComments(roomId: String): List<CanvasComment> {
        return try {
            supabaseClient.from("canvas_comments")
                .select {
                    filter {
                        eq("room_id", roomId)
                    }
                }
                .decodeList<CanvasComment>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun observeComments(roomId: String): Flow<PostgresAction> {
        val channel = supabaseClient.realtime.channel("comments_room_$roomId")
        return channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "canvas_comments"
            filter("room_id", FilterOperator.EQ, roomId)
        }
    }

    suspend fun addComment(comment: CanvasComment) {
        try {
            supabaseClient.from("canvas_comments").insert(comment)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun subscribeToChat(roomId: String) {
        try {
            val chatChannel = supabaseClient.realtime.channel("chat_room_$roomId")
            val commentChannel = supabaseClient.realtime.channel("comments_room_$roomId")
            chatChannel.subscribe()
            commentChannel.subscribe()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
