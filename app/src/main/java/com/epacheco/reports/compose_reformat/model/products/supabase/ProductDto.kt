package com.epacheco.reports.compose_reformat.model.products.supabase

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("name")
    val name: String,
    @SerialName("description")
    val description: String = "",
    @SerialName("type")
    val type: String = "",
    @SerialName("pricebuy")
    val priceBuy: Double = 0.0,
    @SerialName("price")
    val price: Double = 0.0,
    @SerialName("code")
    val code: String = "",
    @SerialName("size")
    val size: String = "",
    @SerialName("size_numeric")
    val sizeNumeric: Boolean = false,
    @SerialName("color")
    val color: String = "",
    @SerialName("color_code")
    val colorCode: String = "",
    @SerialName("stock")
    val stock: Int = 0,
    @SerialName("image")
    val image: String? = null,
    @SerialName("date")
    val date: Instant,
    @SerialName("legacy_id")
    val legacyId: String? = null
)

