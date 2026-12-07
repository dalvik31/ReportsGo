package com.epacheco.reports.compose_reformat.repository.orders

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.orders.Order
import com.epacheco.reports.compose_reformat.model.orders.OrderMain
import com.epacheco.reports.compose_reformat.model.orders.OrderStatus
import com.epacheco.reports.compose_reformat.model.orders.OrderItemDto
import com.epacheco.reports.compose_reformat.model.orders.OrderMainDto
import com.epacheco.reports.compose_reformat.model.orders.toDomain
import com.epacheco.reports.compose_reformat.model.orders.toItemDto
import com.epacheco.reports.compose_reformat.model.orders.toMainDto
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order as PostgrestOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
class OrdersRepositoryImpl @Inject constructor(
private val postgrest: Postgrest,
private val auth: Auth
) : OrdersRepository {

    companion object {
        private const val TABLE_MAINS = "order_mains"
        private const val TABLE_ITEMS = "order_items"
    }

    private suspend fun currentUserId(): String =
        auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No hay sesión activa en Supabase")

    // -- Resolución de ids (uuid o legacy millis) ---------------------------

    private suspend fun resolveMainUuid(mainId: String, uid: String): String? {
        val trimmed = mainId.trim()
        if (trimmed.isBlank()) return null
        if (isUuid(trimmed)) return trimmed
        val dto = withContext(Dispatchers.IO) {
            postgrest.from(TABLE_MAINS).select {
                filter {
                    eq("legacy_id", trimmed)
                    eq("user_id", uid)
                }
                limit(1)
            }.decodeSingleOrNull<OrderMainDto>()
        }
        return dto?.id
    }

    private suspend fun resolveItemUuid(mainUuid: String, orderId: String, uid: String): String? {
        val trimmed = orderId.trim()
        if (trimmed.isBlank()) return null
        if (isUuid(trimmed)) return trimmed
        val dto = withContext(Dispatchers.IO) {
            postgrest.from(TABLE_ITEMS).select {
                filter {
                    eq("legacy_id", trimmed)
                    eq("order_main_id", mainUuid)
                    eq("user_id", uid)
                }
                limit(1)
            }.decodeSingleOrNull<OrderItemDto>()
        }
        return dto?.id
    }

    private suspend fun nextPosition(mainUuid: String, uid: String): Int {
        val top = withContext(Dispatchers.IO) {
            postgrest.from(TABLE_ITEMS).select {
                filter {
                    eq("order_main_id", mainUuid)
                    eq("user_id", uid)
                }
                order("position", PostgrestOrder.DESCENDING)
                limit(1)
            }.decodeSingleOrNull<OrderItemDto>()
        }
        return (top?.position ?: -1) + 1
    }

    // -- Pedidos individuales ------------------------------------------------

    override suspend fun getOrders(mainOrderId: String): Resource<List<Order>> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(mainOrderId, uid)
            // Paridad con Firebase: leer una lista inexistente devolvía
            // lista vacía, no error.
            if (mainUuid == null) return Resource.Success(emptyList())
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_ITEMS).select {
                    filter {
                        eq("order_main_id", mainUuid)
                        eq("user_id", uid)
                    }
                    // (buy ASC, position DESC) = orden de Firebase:
                    // primero los no comprados, dentro de cada grupo el
                    // más reciente primero.
                    order("buy", PostgrestOrder.ASCENDING)
                    order("position", PostgrestOrder.DESCENDING)
                }.decodeList<OrderItemDto>()
            }
            Resource.Success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun getOrderById(mainOrderId: String, orderId: String): Resource<Order?> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(mainOrderId, uid)
            if (mainUuid == null) return Resource.Success(null)
            val itemUuid = resolveItemUuid(mainUuid, orderId, uid)
            if (itemUuid == null) return Resource.Success(null)
            val dto = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_ITEMS).select {
                    filter {
                        eq("id", itemUuid)
                        eq("user_id", uid)
                    }
                }.decodeSingleOrNull<OrderItemDto>()
            }
            Resource.Success(dto?.toDomain())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun createOrder(order: Order): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(order.orderListId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Lista no encontrada: ${order.orderListId}")
                )
            val position = nextPosition(mainUuid, uid)
            val dto = order.toItemDto(uid, mainUuid, position)
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_ITEMS).insert(dto)
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteOrder(orderId: String, mainOrderId: String): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(mainOrderId, uid)
            if (mainUuid != null) {
                val itemUuid = resolveItemUuid(mainUuid, orderId, uid)
                if (itemUuid != null) {
                    withContext(Dispatchers.IO) {
                        postgrest.from(TABLE_ITEMS).delete {
                            filter {
                                eq("id", itemUuid)
                                eq("user_id", uid)
                            }
                        }
                    }
                }
            }
            // Paridad con Firebase: borrar algo inexistente no es error.
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateOrder(order: Order): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(order.orderListId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Lista no encontrada: ${order.orderListId}")
                )
            val itemUuid = resolveItemUuid(mainUuid, order.orderId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Pedido no encontrado: ${order.orderId}")
                )
            // El DTO se usa para los valores; su id y su position NO se
            // tocan en el update (el id es el filtro y la position se
            // conserva).
            val dto = order.toItemDto(uid, mainUuid, position = 0)
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_ITEMS).update({
                    set("order_main_id", dto.orderMainId)
                    set("name", dto.name)
                    set("size", dto.size)
                    set("color", dto.color)
                    set("color_code", dto.colorCode)
                    set("gender", dto.gender)
                    set("description", dto.description)
                    set("size_numeric", dto.sizeNumeric)
                    set("buy", dto.buy)
                    set("season", dto.season)
                    set("client_name", dto.clientName)
                    set("client_id", dto.clientId)
                    set("location_lat", dto.locationLat)
                    set("location_long", dto.locationLong)
                    set("address", dto.address)
                }) {
                    filter {
                        eq("id", itemUuid)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateStatusOrder(
        orderId: String,
        mainOrderId: String,
        orderBuy: Boolean,
        locationLat: Double?,
        locationLong: Double?,
        address: String?
    ): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(mainOrderId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Lista no encontrada: $mainOrderId")
                )
            val itemUuid = resolveItemUuid(mainUuid, orderId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Pedido no encontrado: $orderId")
                )
            withContext(Dispatchers.IO) {
                // Igual que Firebase: null -> 0.0 / 0.0 / "".
                postgrest.from(TABLE_ITEMS).update({
                    set("buy", orderBuy)
                    set("location_lat", locationLat ?: 0.0)
                    set("location_long", locationLong ?: 0.0)
                    set("address", address ?: "")
                }) {
                    filter {
                        eq("id", itemUuid)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun moveOrders(order: List<Order>, orderMainId: String): Resource<Any> {
        return try {
            val uid = currentUserId()
            val destUuid = resolveMainUuid(orderMainId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Lista destino no encontrada: $orderMainId")
                )
            var position = nextPosition(destUuid, uid)
            withContext(Dispatchers.IO) {
                for (item in order) {
                    // El ítem puede venir con el id uuid (lo normal, la UI
                    // lo cargó de getOrders) o con el id viejo millis.
                    val sourceMainUuid = resolveMainUuid(item.orderListId, uid)
                    val itemUuid = if (sourceMainUuid != null) {
                        resolveItemUuid(sourceMainUuid, item.orderId, uid)
                    } else if (isUuid(item.orderId.trim())) {
                        item.orderId.trim()
                    } else {
                        null
                    }
                    if (itemUuid != null) {
                        postgrest.from(TABLE_ITEMS).update({
                            set("order_main_id", destUuid)
                            set("position", position++)
                        }) {
                            filter {
                                eq("id", itemUuid)
                                eq("user_id", uid)
                            }
                        }
                    }
                    // Si un ítem no se encuentra, se salta (no se aborta
                    // el resto del traslado).
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    // -- Listas principales ---------------------------------------------------

    override suspend fun getMainOrders(): Resource<List<OrderMain>> {
        return try {
            val uid = currentUserId()
            val mainDtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_MAINS).select {
                    filter {
                        eq("user_id", uid)
                    }
                    order("date_millis", PostgrestOrder.DESCENDING)
                }.decodeList<OrderMainDto>()
            }
            if (mainDtos.isEmpty()) return Resource.Success(emptyList())

            // Los ítems de todas las listas en una sola consulta (como
            // Firebase leía el nodo completo) para poblar orderLists, que
            // la pantalla necesita para geProgressList().
            val mainIds = mainDtos.map { it.id }
            val itemDtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_ITEMS).select {
                    filter {
                        eq("user_id", uid)
                        isIn("order_main_id", mainIds)
                    }
                    order("buy", PostgrestOrder.ASCENDING)
                    order("position", PostgrestOrder.DESCENDING)
                }.decodeList<OrderItemDto>()
            }
            val itemsByMain = itemDtos.groupBy { it.orderMainId }
            val result = mainDtos.map { mainDto ->
                val items = itemsByMain[mainDto.id].orEmpty()
                val orderLists = if (items.isEmpty()) {
                    null
                } else {
                    HashMap<String?, Order?>().apply {
                        items.forEach { itemDto ->
                            put(itemDto.id, itemDto.toDomain())
                        }
                    }
                }
                mainDto.toDomain(orderLists)
            }
            Resource.Success(result)
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteMainOrder(mainOrderId: String): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(mainOrderId, uid)
            if (mainUuid != null) {
                withContext(Dispatchers.IO) {
                    // Los ítems se borran por el ON DELETE CASCADE de la FK.
                    postgrest.from(TABLE_MAINS).delete {
                        filter {
                            eq("id", mainUuid)
                            eq("user_id", uid)
                        }
                    }
                }
            }
            // Paridad con Firebase: borrar algo inexistente no es error.
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun createMainOrder(
        newOrderMain: OrderMain,
        addCreateRestriction: Boolean
    ): Resource<Any> {
        return try {
            // addCreateRestriction se ignora a propósito: la restricción
            // "una lista por fecha" hoy es código muerto (ningún llamador
            // la activa) y así se decidió no reimplementarla.
            val uid = currentUserId()
            val dto = newOrderMain.toMainDto(uid)
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_MAINS).insert(dto)
                // La UI crea listas vacías, pero si el objeto trae ítems
                // (p. ej. al migrar datos), se insertan con positions
                // 0..n en orden de creación (por orderId millis asc).
                val lists = newOrderMain.orderLists
                    ?.values
                    ?.filterNotNull()
                    ?.sortedBy { it.orderId }
                    .orEmpty()
                if (lists.isNotEmpty()) {
                    val itemDtos = lists.mapIndexed { index, item ->
                        item.toItemDto(uid, dto.id, index)
                    }
                    postgrest.from(TABLE_ITEMS).insert(itemDtos)
                }
            }
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateStatusMainOrder(
        orderId: String,
        orderStatus: OrderStatus
    ): Resource<Any> {
        return try {
            val uid = currentUserId()
            val mainUuid = resolveMainUuid(orderId, uid)
                ?: return Resource.Failure(
                    NoSuchElementException("Lista no encontrada: $orderId")
                )
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_MAINS).update({
                    set("status", orderStatus.name)
                }) {
                    filter {
                        eq("id", mainUuid)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    private fun isUuid(value: String): Boolean = try {
        UUID.fromString(value)
        true
    } catch (_: IllegalArgumentException) {
        false
    }
}
