package com.epacheco.reports.compose_reformat.repository.donation


import android.app.Activity
import android.content.Context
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
import com.epacheco.reports.compose_reformat.model.donation.DonationEvent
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
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        consumePurchase(purchase)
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
                purchases
                    .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { consumePurchase(it) }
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

    companion object {
        /**
         * IDs tal cual se crean en Play Console (productos de una sola vez).
         * El precio y el nombre se ponen en Play Console; la app muestra
         * el precio localizado que devuelve Play.
         */
        val PRODUCT_IDS = listOf("donacion_29", "donacion_59", "donacion_99")
    }
}