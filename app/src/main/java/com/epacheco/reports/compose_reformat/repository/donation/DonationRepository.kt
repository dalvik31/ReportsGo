package com.epacheco.reports.compose_reformat.repository.donation


import android.app.Activity
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.epacheco.reports.compose_reformat.model.donation.DonationEvent
import kotlinx.coroutines.flow.SharedFlow


interface DonationRepository {
    val events: SharedFlow<DonationEvent>

    /** Productos activos de Play Console (solo aparecen los que existen y están activos). */
    suspend fun loadProducts(): Result<List<ProductDetails>>

    /** Abre la pantalla de pago de Play. El resultado llega por [events]. */
    fun launchDonation(activity: Activity, product: ProductDetails): BillingResult

    /** Consume compras que quedaron sin consumir (por ejemplo, la app se cerró a mitad del pago). */
    suspend fun consumePendingPurchases()
}
