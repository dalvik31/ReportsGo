package com.epacheco.reports.compose_reformat.repository.finances

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.epacheco.reports.compose_reformat.model.sales.SaleDto
import com.epacheco.reports.compose_reformat.model.sales.resolveId
import com.epacheco.reports.compose_reformat.model.sales.toDomain
import com.epacheco.reports.compose_reformat.repository.finances.FinancesRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
class FinancesRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val auth: Auth
) : FinancesRepository {

    companion object {
        private const val TABLE_SALES = "sales"
    }

    private suspend fun currentUserId(): String =
        auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No hay sesión activa en Supabase")

    override suspend fun getFinances(
        initialDate: String,
        finalDate: String
    ): Resource<List<Sale>> {
        return try {
            val uid = currentUserId()
            val initialMillis = initialDate.toLongOrNull()
                ?: return Resource.Failure(
                    IllegalArgumentException("Fecha inicial inválida: $initialDate")
                )
            val finalMillis = finalDate.toLongOrNull()
                ?: return Resource.Failure(
                    IllegalArgumentException("Fecha final inválida: $finalDate")
                )
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_SALES).select {
                    filter {
                        eq("user_id", uid)
                        gte("sale_date", initialMillis)
                        lt("sale_date", finalMillis)
                    }
                    order("sale_date", Order.ASCENDING)
                }.decodeList<SaleDto>()
            }
            Resource.Success(
                dtos.filter { it.saleDate in initialMillis..<finalMillis }
                    .map { it.toDomain() }
            )        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun getFinancesByClientId(clientId: String): Resource<List<Sale>> {
        return try {
            val uid = currentUserId()
            // El id puede ser el uuid nuevo o el millis viejo de Firebase
            // (datos migrados). Se filtra por la columna que corresponda.
            // Id vacío: no hay ventas de ese cliente (sin consultar: un
            // eq sobre la columna uuid con un texto no-uuid daría error
            // en Postgres).
            val (clientUuid, clientLegacy) = clientId.resolveId()
            if (clientUuid == null && clientLegacy == null) {
                return Resource.Success(emptyList())
            }
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_SALES).select {
                    filter {
                        eq("user_id", uid)
                        if (clientUuid != null) {
                            eq("client_id", clientUuid)
                        } else {
                            eq("client_legacy_id", clientLegacy!!)
                        }
                    }
                    order("sale_date", Order.DESCENDING)
                }.decodeList<SaleDto>()
            }
            Resource.Success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            // Paridad con Firebase: en este método los errores se silencian
            // y se devuelve lista vacía.
            Resource.Success(emptyList())
        }
    }
}
