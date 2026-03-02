package com.riccos.vivido.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    val username: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    val bio: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    val email: String? = null,
    val visibility: ProfileVisibility = ProfileVisibility.PUBLIC,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
enum class ProfileVisibility {
    PUBLIC, FRIENDS_ONLY, PRIVATE
}
