package com.riccos.vivido.data.repository

import com.riccos.vivido.data.model.Profile
import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileRepository {
    private val postgrest = supabaseClient.postgrest
    private val storage = supabaseClient.storage

    suspend fun getProfile(userId: String): Profile? = withContext(Dispatchers.IO) {
        postgrest.from("profiles").select {
            filter {
                eq("id", userId)
            }
        }.decodeSingleOrNull<Profile>()
    }

    suspend fun updateProfile(profile: Profile) = withContext(Dispatchers.IO) {
        postgrest.from("profiles").upsert(profile)
    }

    suspend fun uploadAvatar(userId: String, byteArray: ByteArray): String = withContext(Dispatchers.IO) {
        val bucket = storage.from("avatars")
        val fileName = "$userId-avatar.png"
        bucket.upload(fileName, byteArray) {
            upsert = true
        }
        bucket.publicUrl(fileName)
    }

    suspend fun deleteAccount(userId: String) = withContext(Dispatchers.IO) {
        // In a real app, this might be a edge function or multiple deletes
        // Supabase auth user deletion usually requires admin privileges or a trigger
        postgrest.from("profiles").delete {
            filter {
                eq("id", userId)
            }
        }
    }
}
