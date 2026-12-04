package com.epacheco.reports.compose_reformat.model.sales

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SaleDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("legacy_id")
    val legacyId: String? = null,
    @SerialName("sale_date")
    val saleDate: Long,
    @SerialName("sale_date_display")
    val saleDateDisplay: String = "",
    @SerialName("product_id")
    val productId: String? = null,
    @SerialName("product_legacy_id")
    val productLegacyId: String? = null,
    @SerialName("product_name")
    val productName: String = "",
    @SerialName("product_price_buy")
    val productPriceBuy: Double = 0.0,
    @SerialName("product_price_sale")
    val productPriceSale: Double = 0.0,
    @SerialName("img_product")
    val imgProduct: String = "",
    @SerialName("client_id")
    val clientId: String? = null,
    @SerialName("client_legacy_id")
    val clientLegacyId: String? = null,
    @SerialName("name_client")
    val nameClient: String = "",
    @SerialName("quantity")
    val quantity: Int = 0,
    @SerialName("is_cancel_sale")
    val isCancelSale: Boolean = false,
    @SerialName("payment_type")
    val paymentType: String = "UNKNOWN",
    @SerialName("sale_concept")
    val saleConcept: String = "",
    @SerialName("created_at")
    val createdAt: Instant
)
