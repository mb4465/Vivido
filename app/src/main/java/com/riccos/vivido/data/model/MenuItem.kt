package com.riccos.vivido.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ModifierGroup(
    val id: String,
    val title: String,
    val description: String = "",
    val options: List<ModifierOption> = emptyList()
)

@Serializable
data class ModifierOption(
    val id: String,
    val title: String,
    val description: String = "",
    val price: Double = 0.0,
    @SerialName("image_url")
    val imageUrl: String = "",
    @SerialName("max_quantity")
    val maxQuantity: Int = 1
)

fun ModifierOption.copyWith(
    id: String? = null,
    title: String? = null,
    description: String? = null,
    price: Double? = null,
    imageUrl: String? = null,
    maxQuantity: Int? = null
) = ModifierOption(
    id = id ?: this.id,
    title = title ?: this.title,
    description = description ?: this.description,
    price = price ?: this.price,
    imageUrl = imageUrl ?: this.imageUrl,
    maxQuantity = maxQuantity ?: this.maxQuantity
)
