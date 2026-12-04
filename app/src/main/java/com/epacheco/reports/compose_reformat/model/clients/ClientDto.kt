package com.epacheco.reports.compose_reformat.model.clients

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClientDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("name")
    val name: String,
    @SerialName("last_name")
    val lastName: String = "",
    @SerialName("detail")
    val detail: String = "",
    @SerialName("phone")
    val phone: String = "",
    @SerialName("debt")
    val debt: Double = 0.0,
    @SerialName("credit_limit")
    val creditLimit: Double = 1500.0,
    @SerialName("limit_used")
    val limitUsed: Double = 0.0,
    @SerialName("date_client")
    val dateClient: Instant,
    @SerialName("legacy_id")
    val legacyId: String? = null
)