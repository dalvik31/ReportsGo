package com.epacheco.reports.compose_reformat.repository.donation


import android.app.Activity
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import kotlinx.coroutines.flow.SharedFlow

sealed interface DonationEvent {
    data class Thanks(val productId: String?) : DonationEvent
    data class Failed(val message: String?) : DonationEvent
    // [FIX-PENDING 5 dic 2026] El pago se inició pero aún no se confirma
    // (tarjeta lenta / pago pendiente). No es error: hay que avisar al
    // usuario que espere y confirmar la compra para que Play no la cancele.
    data class Pending(val productId: String?) : DonationEvent
}

/**
 * Donaciones de una sola vez por Google Play Billing.
 *
 * Los productos son consumibles: al comprar uno se consume, así el
 * mismo usuario puede donar otra vez cuando quiera.
 */
interface DonationRepository {
    val events: SharedFlow<DonationEvent>

    /** Productos activos de Play Console (solo aparecen los que existen y están activos). */
    suspend fun loadProducts(): Result<List<ProductDetails>>

    /** Abre la pantalla de pago de Play. El resultado llega por [events]. */
    fun launchDonation(activity: Activity, product: ProductDetails): BillingResult

    /** Consume compras que quedaron sin consumir (por ejemplo, la app se cerró a mitad del pago). */
    suspend fun consumePendingPurchases()
}
