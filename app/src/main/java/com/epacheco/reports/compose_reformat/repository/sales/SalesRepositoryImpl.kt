package com.epacheco.reports.compose_reformat.repository.sales

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.Finances.PaymentType
import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.epacheco.reports.compose_reformat.model.sales.SaleDto
import com.epacheco.reports.compose_reformat.model.sales.resolveId
import com.epacheco.reports.compose_reformat.model.sales.toDomain
import com.epacheco.reports.compose_reformat.model.sales.toRpcItem
import com.epacheco.reports.compose_reformat.repository.sales.SalesRepository
import com.epacheco.reports.compose_reformat.utils.DateUtils
import com.epacheco.reports.compose_reformat.utils.DateUtils.FORMAT_DATE1
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
class SalesRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val auth: Auth
) : SalesRepository {
    companion object {
        private const val TABLE_SALES = "sales"
        private const val FN_CREATE_SALE_CART = "create_sale_cart"
        private const val FN_REGISTER_ABONO = "register_abono"
    }

    /** Respuesta de create_sale_cart (jsonb). */
    @Serializable
    private data class RpcSaleResult(
        @SerialName("sale_ids")
        val saleIds: List<String> = emptyList(),
        @SerialName("total")
        val total: Double = 0.0,
        @SerialName("new_debt")
        val newDebt: Double? = null
    )

    /** Respuesta de register_abono (jsonb). */
    @Serializable
    private data class RpcAbonoResult(
        @SerialName("sale_id")
        val saleId: String? = null,
        @SerialName("new_debt")
        val newDebt: Double = 0.0
    )

    private suspend fun currentUserId(): String =
        auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No hay sesión activa en Supabase")

    override suspend fun createSale(items: List<Sale>, isCreditSale: Boolean): Resource<Any> {
        return try {
            if (items.isEmpty()) {
                return Resource.Failure(IllegalArgumentException("La venta no tiene productos"))
            }
            currentUserId()
            val paymentType = if (isCreditSale) PaymentType.CREDIT else PaymentType.CASH
            // El cliente es el mismo en todos los ítems del carrito.
            val (clientUuid, clientLegacy) = items.first().idClient.resolveId()
            val params = buildJsonObject {
                put("p_items", JsonArray(items.map { it.toRpcItem() }))
                put("p_payment_type", paymentType.name)
                put("p_client_id", clientUuid)
                put("p_client_legacy_id", clientLegacy)
            }
            withContext(Dispatchers.IO) {
                // Si la RPC falla (stock insuficiente, cliente inválido...),
                // Postgres hace rollback de TODO y PostgREST devuelve el
                // mensaje del error: nada queda a medias.
                postgrest.rpc(FN_CREATE_SALE_CART, params).decodeAs<RpcSaleResult>()
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun createAbono(
        clientId: String,
        amount: Double,
        concept: String
    ): Resource<Any> {
        return try {
            currentUserId()
            val (clientUuid, clientLegacy) = clientId.resolveId()
            val nowMillis = System.currentTimeMillis()
            val params = buildJsonObject {
                put("p_client_id", clientUuid)
                put("p_client_legacy_id", clientLegacy)
                put("p_amount", amount)
                put("p_concept", concept)
                put("p_sale_date_millis", nowMillis)
                put(
                    "p_sale_date_display",
                    DateUtils.dateFormat(nowMillis.toString(), FORMAT_DATE1)
                )
            }
            withContext(Dispatchers.IO) {
                postgrest.rpc(FN_REGISTER_ABONO, params).decodeAs<RpcAbonoResult>()
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun getSalesByDateRange(
        initialDateMillis: Long,
        finalDateMillis: Long
    ): Resource<List<Sale>> {
        return try {
            val uid = currentUserId()
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_SALES).select {
                    filter {
                        eq("user_id", uid)
                        gte("sale_date", initialDateMillis)
                        lte("sale_date", finalDateMillis)
                    }
                    // Igual que Firebase (orderByChild("saleDate")): las
                    // ventas más viejas primero.
                    order("sale_date", Order.ASCENDING)
                }.decodeList<SaleDto>()
            }
            Resource.Success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

}
