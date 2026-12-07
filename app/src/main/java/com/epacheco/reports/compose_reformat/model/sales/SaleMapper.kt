package com.epacheco.reports.compose_reformat.model.sales

import com.epacheco.reports.compose_reformat.model.Finances.PaymentType
import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.epacheco.reports.compose_reformat.utils.DateUtils
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/** DTO -> dominio (para devolver a los casos de uso y a la UI, sin cambios). */
fun SaleDto.toDomain(): Sale = Sale(
    saleId = DateUtils.dateFormatLocal(
        saleDate.toString(),
        DateUtils.FORMAT_DATE1
    ),
    imgProduct = imgProduct,
    productPriceBuy = productPriceBuy,
    productPriceSale = productPriceSale,
    productName = productName,
    productId = productId ?: productLegacyId.orEmpty(),
    idClient = clientId ?: clientLegacyId.orEmpty(),
    nameClient = nameClient,
    auxStock = quantity,
    isCancelSale = isCancelSale,
    saleDate = saleDate.toString(),
    paymentType = paymentType.toPaymentType(),
    saleConcept = saleConcept
)

/** Texto de la columna payment_type -> enum. Valores desconocidos: UNKNOWN. */
fun String.toPaymentType(): PaymentType = try {
    PaymentType.valueOf(this)
} catch (_: IllegalArgumentException) {
    PaymentType.UNKNOWN
}

/**
 * Dominio -> ítem JSON para la función RPC create_sale_cart. Un objeto por
 * producto del carrito; el array completo va en el parámetro p_items.
 */
fun Sale.toRpcItem(): JsonObject {
    val (productUuid, productLegacy) = productId.resolveId()
    val saleMillis = saleDate.toLongOrNull() ?: System.currentTimeMillis()
    return buildJsonObject {
        put("product_id", productUuid)
        put("product_legacy_id", productLegacy)
        put("product_name", productName)
        put("price_buy", productPriceBuy)
        put("price_sale", productPriceSale)
        put("quantity", auxStock)
        put("img_product", imgProduct)
        put("sale_date_millis", saleMillis)
        put("sale_date_display", saleId)
        put("name_client", nameClient)
    }
}

/**
 * Resuelve un id del modelo en (uuid, legacy). Si es un UUID válido va en
 * la primera posición; si es cualquier otro texto no vacío (millis viejo
 * de Firebase, o "Genérico") va en la segunda; si está vacío, ambas null.
 */
fun String.resolveId(): Pair<String?, String?> {
    val value = trim()
    if (value.isEmpty()) return null to null
    return if (isUuid(value)) value to null else null to value
}

private fun isUuid(value: String): Boolean = try {
    UUID.fromString(value)
    true
} catch (_: IllegalArgumentException) {
    false
}
