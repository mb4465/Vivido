package com.riccos.vivido.data.repository

import com.riccos.vivido.data.model.ModifierGroup
import com.riccos.vivido.data.model.ModifierOption
import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class MenuRepository {
    private val postgrest = supabaseClient.from("modifier_groups")
    private val optionsPostgrest = supabaseClient.from("modifier_options")
    private val storage = supabaseClient.storage

    suspend fun getModifierGroups(): List<ModifierGroup> = withContext(Dispatchers.IO) {
        try {
            // In a real app, we might want to join or fetch options separately
            val groups = postgrest.select().decodeList<ModifierGroup>()
            groups.map { group ->
                val options = optionsPostgrest.select {
                    filter {
                        eq("group_id", group.id)
                    }
                }.decodeList<ModifierOption>()
                group.copy(options = options)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun saveModifierGroup(group: ModifierGroup) = withContext(Dispatchers.IO) {
        try {
            // Upsert the group
            postgrest.upsert(group)
            
            // Handle options: this is a simple implementation, ideally you'd sync them
            group.options.forEach { option ->
                // We need to ensure group_id is set in the DB
                // Since our Kotlin model doesn't have group_id, we might need a DTO or map
                // For now, let's assume we use a map for the insert to include group_id
                val optionData = mapOf(
                    "id" to option.id,
                    "group_id" to group.id,
                    "title" to option.title,
                    "description" to option.description,
                    "price" to option.price,
                    "image_url" to option.imageUrl,
                    "max_quantity" to option.maxQuantity
                )
                optionsPostgrest.upsert(optionData)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteModifierGroup(groupId: String) = withContext(Dispatchers.IO) {
        try {
            postgrest.delete {
                filter {
                    eq("id", groupId)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun uploadModifierImage(byteArray: ByteArray): String = withContext(Dispatchers.IO) {
        val bucket = storage.from("modifier_images")
        val fileName = "mod_${UUID.randomUUID()}.png"
        bucket.upload(fileName, byteArray)
        bucket.publicUrl(fileName)
    }
}
