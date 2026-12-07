package com.epacheco.reports.compose_reformat.model.orders

import com.epacheco.reports.compose_reformat.model.orders.Order
import com.epacheco.reports.compose_reformat.model.orders.OrderMain
import com.epacheco.reports.compose_reformat.model.orders.OrderStatus
import com.epacheco.reports.compose_reformat.model.orders.Season
import java.util.UUID

/**
 * Dominio -> DTO (para crear una lista en Supabase). El [userId] es el uid
 * de Supabase Auth del usuario actual; lo pone el repositorio, no la UI.
 */
fun OrderMain.toMainDto(userId: String): OrderMainDto {
    val incomingId = orderId.trim()
    val isUuid = incomingId.isNotBlank() && isUuid(incomingId)
    return OrderMainDto(
        id = if (isUuid) incomingId else UUID.randomUUID().toString(),
        userId = userId,
        legacyId = incomingId.takeIf { it.isNotBlank() && !isUuid },
        nameOrder = nameOrder,
        orderDate = orderDate,
        dateMillis = orderId.toLongOrNull()
            ?: dateOrder.toLongOrNull()
            ?: System.currentTimeMillis(),
        status = orderStatus.name,
        season = orderSeason?.name
    )
}

/**
 * DTO -> dominio. [orderLists] lo arma el repositorio con los ítems de la
 * lista (clave = id del ítem); si es null, la lista queda sin ítems, igual
 * que una lista recién creada en Firebase.
 */
fun OrderMainDto.toDomain(
    orderLists: HashMap<String?, Order?>? = null
): OrderMain = OrderMain(
    orderId = id,
    nameOrder = nameOrder,
    // dateOrder está @Deprecated en el modelo y en Firebase era el mismo
    // millis que orderId: se reconstruye desde date_millis.
    dateOrder = dateMillis.toString(),
    orderDate = orderDate,
    orderStatus = OrderStatus.entries.find { it.name == status }
        ?: OrderStatus.IN_PROGRESS,
    orderSeason = season?.let { Season.entries.find { s -> s.name == it } },
    orderLists = orderLists
)

/**
 * Dominio -> DTO (para crear un pedido en Supabase). [userId] es el uid de
 * Supabase Auth; [orderMainId] es el uuid de la lista padre (ya resuelto
 * por el repositorio); [position] es el contador de creación dentro de la
 * lista (el repositorio calcula el siguiente).
 */
fun Order.toItemDto(userId: String, orderMainId: String, position: Int): OrderItemDto {
    val incomingId = orderId.trim()
    val isUuid = incomingId.isNotBlank() && isUuid(incomingId)
    return OrderItemDto(
        id = if (isUuid) incomingId else UUID.randomUUID().toString(),
        userId = userId,
        orderMainId = orderMainId,
        legacyId = incomingId.takeIf { it.isNotBlank() && !isUuid },
        position = position,
        // Fecha de creación: si el id es viejo (millis de Firebase), es
        // esa fecha; si es nuevo (uuid), es el momento de creación.
        dateMillis = incomingId.toLongOrNull() ?: System.currentTimeMillis(),
        name = orderName,
        size = orderSize,
        color = orderColor,
        colorCode = orderColorCode,
        gender = orderGender,
        description = orderDescription,
        sizeNumeric = orderSizeNumeric,
        buy = orderBuy,
        season = orderSeason?.name,
        clientName = orderClientName,
        clientId = orderClientId,
        locationLat = locationLat,
        locationLong = locationLong,
        address = address
    )
}

/** DTO -> dominio (para devolver a los casos de uso y a la UI, sin cambios). */
fun OrderItemDto.toDomain(): Order = Order(
    orderListId = orderMainId,
    orderId = id,
    orderName = name,
    orderSize = size,
    orderColor = color,
    orderColorCode = colorCode,
    orderGender = gender,
    orderDescription = description,
    orderSizeNumeric = sizeNumeric,
    orderBuy = buy,
    dateMillis = dateMillis,
    orderSeason = season?.let { Season.entries.find { s -> s.name == it } },
    orderClientName = clientName,
    orderClientId = clientId,
    // Defaults del constructor vacío de Order en Firebase: si la BD trae
    // null, la UI recibe 0.0 / 0.0 / "" como recibía antes.
    locationLat = locationLat ?: 0.0,
    locationLong = locationLong ?: 0.0,
    address = address ?: ""
)

private fun isUuid(value: String): Boolean = try {
    UUID.fromString(value)
    true
} catch (_: IllegalArgumentException) {
    false
}
