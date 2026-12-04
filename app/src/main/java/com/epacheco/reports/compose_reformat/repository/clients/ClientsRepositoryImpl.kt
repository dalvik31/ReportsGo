package com.epacheco.reports.compose_reformat.repository.clients

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.clients.Client
import com.epacheco.reports.compose_reformat.model.clients.ClientDto
import com.epacheco.reports.compose_reformat.model.clients.toDomain
import com.epacheco.reports.compose_reformat.model.clients.toDto
import com.epacheco.reports.compose_reformat.repository.clients.ClientsRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ClientsRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val auth: Auth
) : ClientsRepository {

    companion object {
        private const val TABLE_CLIENTS = "clients"
    }

    private suspend fun currentUserId(): String =
        auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No hay sesión activa en Supabase")

    override suspend fun getClient(id: String): Resource<Client> {
        return try {
            val uid = currentUserId()
            val dto = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).select {
                    filter {
                        eq("id", id)
                        eq("user_id", uid)
                    }
                }.decodeSingleOrNull<ClientDto>()
            }
            // Paridad con Firebase: si no existe, era un Failure con mensaje.
            if (dto != null) Resource.Success(dto.toDomain())
            else Resource.Failure(NoSuchElementException("Cliente no encontrado: $id"))
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun getClientByName(clientName: String?): Resource<List<Client>> {
        return try {
            val uid = currentUserId()
            val query = (clientName ?: "").trim()
            val dtos = withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).select {
                    filter {
                        eq("user_id", uid)
                        if (query.isNotEmpty()) {
                            // Búsqueda por prefijo, SENSIBLE a mayúsculas
                            // (igual que en Firebase: los nombres se guardan
                            // tal cual, sin lowercase). Con query vacío lista
                            // todo, como hace ClientsViewModel.
                            like("name", "$query%")
                        }
                    }
                    order("name", Order.ASCENDING)
                }.decodeList<ClientDto>()
            }
            Resource.Success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            // Paridad con Firebase: las búsquedas por nombre no propagan el
            // error, devuelven lista vacía.
            Resource.Success(emptyList())
        }
    }

    override suspend fun createClient(client: Client): Resource<Any> {
        return try {
            val uid = currentUserId()
            // toDto genera el UUID del id y guarda el id viejo (millis) en
            // legacy_id. user_id se pone siempre desde la sesión.
            // limit_used queda en 0.0 (cliente nuevo).
            val dto = client.toDto(uid)
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).insert(dto)
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateClient(client: Client): Resource<Any> {
        return try {
            val uid = currentUserId()
            val dto = client.toDto(uid)
            withContext(Dispatchers.IO) {
                // Update con sets explícitos (no se serializa el DTO entero)
                // para no tocar id, user_id ni legacy_id. Tampoco se toca
                // limit_used: el modelo no tiene ese campo y solo
                // updateClientLimit() lo escribe (en Firebase, el setValue()
                // completo lo BORRABA; aquí se conserva a propósito).
                postgrest.from(TABLE_CLIENTS).update({
                    set("name", dto.name)
                    set("last_name", dto.lastName)
                    set("detail", dto.detail)
                    set("phone", dto.phone)
                    set("debt", dto.debt)
                    set("credit_limit", dto.creditLimit)
                    set("date_client", dto.dateClient.toString())
                }) {
                    filter {
                        eq("id", client.id)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateClientLimit(
        clientId: String,
        newLimit: Double,
        newLimitUsed: Double
    ): Resource<Any> {
        return try {
            val uid = currentUserId()
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).update({
                    set("credit_limit", newLimit)
                    set("limit_used", newLimitUsed)
                }) {
                    filter {
                        eq("id", clientId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun updateClientBalance(
        clientId: String,
        newDebt: Double
    ): Resource<Any> {
        return try {
            val uid = currentUserId()
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).update({
                    set("debt", newDebt)
                }) {
                    filter {
                        eq("id", clientId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

    override suspend fun deleteClient(clientId: String): Resource<Any> {
        return try {
            val uid = currentUserId()
            withContext(Dispatchers.IO) {
                postgrest.from(TABLE_CLIENTS).delete {
                    filter {
                        eq("id", clientId)
                        eq("user_id", uid)
                    }
                }
            }
            Resource.Success(Any())
        } catch (e: Exception) {
            Resource.Failure(e)
        }
    }

}
