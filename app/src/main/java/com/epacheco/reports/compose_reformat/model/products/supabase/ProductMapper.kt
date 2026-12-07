package com.epacheco.reports.compose_reformat.model.products.supabase

import com.epacheco.reports.compose_reformat.model.products.Product
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.UUID

/**
 * Dominio -> DTO (para crear en Supabase). El [userId] es el uid de Supabase
 * Auth del usuario actual; lo pone el repositorio, no la UI.
 */
fun Product.toDto(userId: String): ProductDto {
    val incomingId = productId.trim()
    val isUuid = incomingId.isNotBlank() && isUuid(incomingId)
    return ProductDto(
        id = if (isUuid) incomingId else UUID.randomUUID().toString(),
        userId = userId,
        name = productName.lowercase(),
        description = productDescription,
        type = productType,
        priceBuy = productPriceBuy,
        price = productPriceSale,
        code = productCode,
        size = getSize(),
        sizeNumeric = productSizeNumeric,
        color = productColor.ifEmpty { color },
        colorCode = productColorCode,
        stock = inStock,
        image = urlImage.ifEmpty { null },
        date = productDate.toLongOrNull()
            ?.let(Instant::fromEpochMilliseconds)
            ?: Clock.System.now(),
        // Si el id que trae el producto NO es UUID, es el id viejo de
        // Firebase (millis): se guarda como legacy_id.
        legacyId = incomingId.takeIf { it.isNotBlank() && !isUuid }
    )
}

/** DTO -> dominio (para devolver a los casos de uso y a la UI, sin cambios). */
fun ProductDto.toDomain(): Product = Product(
    productId = id,
    productDate = date.toEpochMilliseconds().toString(),
    urlImage = image.orEmpty(),
    productName = name,
    productDescription = description,
    productType = type,
    productPriceBuy = priceBuy,
    productPriceSale = price,
    productCode = code,
    productSize = size,
    productSizeNumeric = sizeNumeric,
    productColor = color,
    productColorCode = colorCode,
    inStock = stock,
    // Duplicados legacy: se escriben los dos con el mismo valor para que
    // getSize() y la UI se comporten igual que con Firebase.
    talla = size,
    color = color
)

private fun isUuid(value: String): Boolean = try {
    UUID.fromString(value)
    true
} catch (_: IllegalArgumentException) {
    false
}