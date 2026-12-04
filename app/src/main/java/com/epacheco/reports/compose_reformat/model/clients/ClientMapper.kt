package com.epacheco.reports.compose_reformat.model.clients

import com.epacheco.reports.compose_reformat.model.clients.Client
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.UUID

/**
 * Dominio -> DTO (para crear en Supabase). El [userId] es el uid de Supabase
 * Auth del usuario actual; lo pone el repositorio, no la UI.
 */
fun Client.toDto(userId: String): ClientDto {
    val incomingId = id.trim()
    val isUuid = incomingId.isNotBlank() && isUuid(incomingId)
    return ClientDto(
        id = if (isUuid) incomingId else UUID.randomUUID().toString(),
        userId = userId,
        name = name,
        lastName = lastNanme,
        detail = detail,
        phone = phone,
        debt = debt,
        creditLimit = limit,
        limitUsed = 0.0,
        dateClient = dateClient.toLongOrNull()
            ?.let(Instant::fromEpochMilliseconds)
            ?: Clock.System.now(),
        // Si el id que trae el cliente NO es UUID, es el id viejo de
        // Firebase (millis): se guarda como legacy_id.
        legacyId = incomingId.takeIf { it.isNotBlank() && !isUuid }
    )
}

/** DTO -> dominio (para devolver a los casos de uso y a la UI, sin cambios). */
fun ClientDto.toDomain(): Client = Client(
    id = id,
    name = name,
    lastNanme = lastName,
    detail = detail,
    phone = phone,
    debt = debt,
    limit = creditLimit,
    dateClient = dateClient.toEpochMilliseconds().toString()
)

private fun isUuid(value: String): Boolean = try {
    UUID.fromString(value)
    true
} catch (_: IllegalArgumentException) {
    false
}
