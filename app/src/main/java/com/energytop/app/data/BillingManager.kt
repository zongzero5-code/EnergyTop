package com.energytop.app.data

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Преміум = одноразова покупка (INAPP) з ID "premium_lifetime".
 * Створи такий товар у Play Console: Монетизація -> Продукти в застосунку.
 * Це Google Play Billing (він і веде на оплату через Google Pay).
 */
class BillingManager(
    context: Context,
    private val prefs: Prefs,
    private val scope: CoroutineScope
) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_ID = "premium_lifetime"
    }

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private var details: ProductDetails? = null

    private val _price = MutableStateFlow<String?>(null)
    /** Ціна у валюті користувача; null = покупка зараз недоступна. */
    val price: StateFlow<String?> = _price

    fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch {
                        loadDetails()
                        restore()
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                // Підключимось знову при наступному запуску / виклику connect()
            }
        })
    }

    private suspend fun loadDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        val result = client.queryProductDetails(params)
        details = result.productDetailsList?.firstOrNull()
        _price.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
    }

    /** Перевіряє покупки акаунта (відновлення після перевстановлення). */
    suspend fun restore() {
        if (!client.isReady) return
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            handle(result.purchasesList, authoritative = true)
        }
    }

    fun buy(activity: Activity) {
        val d = details ?: return
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(d)
            .build()
        client.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams)).build()
        )
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            scope.launch { handle(purchases, authoritative = false) }
        }
    }

    private suspend fun handle(list: List<Purchase>, authoritative: Boolean) {
        val owned = list.filter {
            it.products.contains(PRODUCT_ID) && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        for (purchase in owned) {
            if (!purchase.isAcknowledged) {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                )
            }
        }
        if (owned.isNotEmpty()) prefs.setPremium(true)
        else if (authoritative) prefs.setPremium(false)
    }
}
