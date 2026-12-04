package com.epacheco.reports.compose_reformat.model.orders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrderItemDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("order_main_id")
    val orderMainId: String,
    @SerialName("legacy_id")
    val legacyId: String? = null,
    @SerialName("position")
    val position: Int = 0,
    @SerialName("date_millis")
    val dateMillis: Long = 0L,
    @SerialName("name")
    val name: String = "",
    @SerialName("size")
    val size: String = "",
    @SerialName("color")
    val color: String = "",
    @SerialName("color_code")
    val colorCode: String? = null,
    @SerialName("gender")
    val gender: String = "",
    @SerialName("description")
    val description: String = "",
    @SerialName("size_numeric")
    val sizeNumeric: Boolean = false,
    @SerialName("buy")
    val buy: Boolean = false,
    @SerialName("season")
    val season: String? = null,
    @SerialName("client_name")
    val clientName: String? = null,
    @SerialName("client_id")
    val clientId: String? = null,
    @SerialName("location_lat")
    val locationLat: Double? = null,
    @SerialName("location_long")
    val locationLong: Double? = null,
    @SerialName("address")
    val address: String? = null
)
