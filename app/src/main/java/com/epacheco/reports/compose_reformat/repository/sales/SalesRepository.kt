package com.epacheco.reports.compose_reformat.repository.sales

import com.epacheco.reports.compose_reformat.firebase.Resource
import com.epacheco.reports.compose_reformat.model.sales.Sale
import com.google.firebase.database.DatabaseReference

interface SalesRepository {
    /**
     * Crea una venta completa (todo el carrito) en una sola operación
     * transaccional (RPC create_sale_cart). [items] es una fila Sale por
     * producto del carrito, tal como las construye SalesViewModel con
     * getSaleDetail(); [isCreditSale] indica si es a crédito (entonces la
     * función actualiza deuda y límite del cliente una sola vez al final).
     */
    suspend fun createSale(items: List<Sale>, isCreditSale: Boolean): Resource<Any>

    /**
     * Registra un abono (pago de deuda) en una sola operación transaccional
     * (RPC register_abono): baja la deuda del cliente y crea la fila de
     * venta con paymentType PAY y concepto [concept].
     */
    suspend fun createAbono(clientId: String, amount: Double, concept: String): Resource<Any>

    /**
     * Ventas del usuario entre [initialDateMillis] y [finalDateMillis]
     * (millis, ambos incluidos), ordenadas por fecha ascendente, igual que
     * las devolvía orderByChild("saleDate") en Firebase.
     */
    suspend fun getSalesByDateRange(
        initialDateMillis: Long,
        finalDateMillis: Long
    ): Resource<List<Sale>>

}