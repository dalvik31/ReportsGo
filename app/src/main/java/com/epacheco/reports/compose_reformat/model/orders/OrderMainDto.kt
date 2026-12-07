package com.epacheco.reports.compose_reformat.model.orders

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrderMainDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("legacy_id")
    val legacyId: String? = null,
    @SerialName("name_order")
    val nameOrder: String = "",
    @SerialName("order_date")
    val orderDate: String = "",
    @SerialName("date_millis")
    val dateMillis: Long,
    @SerialName("status")
    val status: String = "IN_PROGRESS",
    @SerialName("season")
    val season: String? = null
)