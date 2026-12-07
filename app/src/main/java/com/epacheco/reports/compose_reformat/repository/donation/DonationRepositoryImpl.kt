package com.epacheco.reports.compose_reformat.repository.donation

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * FIX 5 dic 2026 — compras PENDING (pago lento):
 *
 * La prueba de $99 con "Tarjeta de prueba lenta" quedó en PENDING y Google
 * la canceló a los 5 minutos ("no se confirmó"). Causa: el listener y
 * consumePendingPurchases() solo atendían PURCHASED e ignoraban PENDING.
 * Sin confirmar (acknowledge) la compra, Play la cancela/reembolsa: en
 * pruebas a los pocos minutos, en producción a los 3 días.
 *
 * Cambios marcados con [FIX-PENDING]:
 * 1. El listener ahora confirma (acknowledge) las compras PENDING y avisa
 *    con DonationEvent.Pending para que la UI diga "pago pendiente".
 * 2. consumePendingPurchases() también confirma las PENDING que encuentra
 *    al re-consultar (por si el pago se completó con la app cerrada).
 * 3. Al volverse PURCHASED se consume como antes (eso también confirma).
 *
 * Cómo aplicar: reemplaza el DonationRepositoryImpl.kt de tu proyecto con
 * este archivo, agrega DonationEvent.Pending en DonationRepository.kt
 * (ver DonationRepository-PENDING-FIX.kt) y la rama Pending en el
 * ProfileViewModel (ver nota al final de este archivo). Luego re-prueba
 * la donación de $99 con la tarjeta lenta, con la app abierta, y verifica
 * que llegue el diálogo de "pago pendiente" y después el de gracias.
 */
@Singleton
class DonationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DonationRepository {

    private val _events = MutableSharedFlow<DonationEvent>(extraBufferCapacity = 1)
    override val events: SharedFlow<DonationEvent> = _events.asSharedFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            consumePurchase(purchase)
                        }
                        // [FIX-PENDING] Antes se ignoraba: sin acknowledge,
                        // Play cancela la compra pendiente.
                        Purchase.PurchaseState.PENDING -> {
                            acknowledgePendingPurchase(purchase)
                        }
                        else -> Unit
                    }
                }
            }
            // El usuario cerró la pantalla de pago: no es error, no se avisa.
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _events.tryEmit(DonationEvent.Failed(billingResult.debugMessage))
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    private val connectionMutex = Mutex()
    private var connectionDeferred: CompletableDeferred<BillingResult>? = null

    private suspend fun ensureConnected(): BillingResult {
        if (billingClient.isReady) {
            return okResult()
        }
        return connectionMutex.withLock {
            if (billingClient.isReady) {
                return@withLock okResult()
            }
            val deferred = connectionDeferred ?: CompletableDeferred<BillingResult>().also {
                connectionDeferred = it
                billingClient.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        connectionDeferred?.complete(billingResult)
                        connectionDeferred = null
                    }

                    override fun onBillingServiceDisconnected() {
                        connectionDeferred?.complete(
                            BillingResult.newBuilder()
                                .setResponseCode(BillingClient.BillingResponseCode.SERVICE_DISCONNECTED)
                                .build()
                        )
                        connectionDeferred = null
                    }
                })
            }
            deferred.await()
        }
    }

    private fun okResult(): BillingResult =
        BillingResult.newBuilder()
            .setResponseCode(BillingClient.BillingResponseCode.OK)
            .build()

    override suspend fun loadProducts(): Result<List<ProductDetails>> {
        val connection = ensureConnected()
        if (connection.responseCode != BillingClient.BillingResponseCode.OK) {
            return Result.failure(Exception(connection.debugMessage))
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                PRODUCT_IDS.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()
        return suspendCoroutine { continuation ->
            billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    // En Billing 9 el listener ya no entrega la lista directo:
                    // viene dentro de QueryProductDetailsResult.
                    continuation.resume(Result.success(queryProductDetailsResult.productDetailsList))
                } else {
                    continuation.resume(Result.failure(Exception(billingResult.debugMessage)))
                }
            }
        }
    }

    override fun launchDonation(activity: Activity, product: ProductDetails): BillingResult {
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product)
            .build()
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        return billingClient.launchBillingFlow(activity, params)
    }

    override suspend fun consumePendingPurchases() {
        val connection = ensureConnected()
        if (connection.responseCode != BillingClient.BillingResponseCode.OK) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        suspendCoroutine<Unit> { continuation ->
            billingClient.queryPurchasesAsync(params) { _, purchases ->
                purchases.forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> consumePurchase(purchase)
                        // [FIX-PENDING] También al re-consultar: si el pago
                        // lento se aprobó con la app cerrada, la compra
                        // llega aquí como PENDING y hay que confirmarla.
                        Purchase.PurchaseState.PENDING -> acknowledgePendingPurchase(purchase)
                        else -> Unit
                    }
                }
                continuation.resume(Unit)
            }
        }
    }

    private fun consumePurchase(purchase: Purchase) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.consumeAsync(params) { billingResult, _ ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _events.tryEmit(DonationEvent.Thanks(purchase.products.firstOrNull()))
            } else {
                _events.tryEmit(DonationEvent.Failed(billingResult.debugMessage))
            }
        }
    }

    // [FIX-PENDING] Confirmar una compra pendiente evita que Play la
    // cancele/reembolse por falta de confirmación. No otorga nada todavía:
    // el gracias y el consumo llegan cuando pase a PURCHASED.
    private fun acknowledgePendingPurchase(purchase: Purchase) {
        if (purchase.isAcknowledged) {
            _events.tryEmit(DonationEvent.Pending(purchase.products.firstOrNull()))
            return
        }
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { billingResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _events.tryEmit(DonationEvent.Pending(purchase.products.firstOrNull()))
            } else {
                _events.tryEmit(DonationEvent.Failed(billingResult.debugMessage))
            }
        }
    }

    companion object {
        /**
         * IDs tal cual se crean en Play Console (productos de una sola vez).
         * El precio y el nombre se ponen en Play Console; la app muestra
         * el precio localizado que devuelve Play.
         */
        val PRODUCT_IDS = listOf("donacion_29", "donacion_59", "donacion_99")
    }
}

/*
 * Rama que falta en ProfileViewModel (init, junto a Thanks/Failed):
 *
 *   is DonationEvent.Pending -> {
 *       _uiState.update {
 *           it.copy(successMsg = "Tu pago está pendiente de confirmación, te avisamos cuando se complete.")
 *       }
 *   }
 *
 * ProfileUiState ya tiene successMsg (se usa en setErrorMsg), así que no
 * hace falta agregar campo nuevo. Si prefieres un texto aparte, agrega un
 * campo donationPending en ProfileUiState y muéstralo en DonateDialog.
 */
