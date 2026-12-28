package dev.flondy.snapchronik.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.i18n.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BillingState(
    val available: Boolean = false,
    val owned: Set<String> = emptySet(),
    val prices: Map<String, String> = emptyMap(),   // Produkt-/Plan-ID -> formatierter Preis aus Google Play
    val trialYearly: Boolean = false,
    val pending: Boolean = false,
    val message: String? = null,
    /** 1.4.0: zählt erfolgreiche Danke-Kaffee-Käufe (für die Danke-Animation). */
    val thanks: Int = 0,
)

/**
 * Google Play Billing (Vorlage: Screenshot Sorting Pro). Produkte in der Play Console:
 *  - premium_unlock (Einmalkauf), pack_retro, pack_neon, pack_natur, pack_alle (Einmalkäufe)
 *  - premium_abo (Abo) mit Basis-Abos „monatlich“ und „jaehrlich“
 * Käufe werden bestätigt (sonst erstattet Google nach 3 Tagen) und lokal gemerkt, damit sie offline gelten.
 */
class BillingManager(context: Context, initiallyOwned: Set<String>, private val onOwnedChanged: (Set<String>) -> Unit) {
    private val _state = MutableStateFlow(BillingState(owned = initiallyOwned))
    val state: StateFlow<BillingState> = _state.asStateFlow()
    private val details = HashMap<String, ProductDetails>()
    private val INAPP = listOf(Entitlements.PREMIUM_UNLOCK, Entitlements.PACK_RETRO, Entitlements.PACK_NEON, Entitlements.PACK_NATUR, Entitlements.PACK_ALLE)
    private val ALL = INAPP + Entitlements.PREMIUM_SUB
    /** 1.4.0: Danke-Kaffee – verbrauchbar, schaltet nichts frei (Preise aus Google Play). */
    companion object { val TIPS = listOf("tip_small", "tip_medium", "tip_large") }

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { r, p -> onPurchases(r, p) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build())
        .enableAutoServiceReconnection()
        .build()

    fun connect() {
        if (client.isReady) { refresh(); return }
        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(r: BillingResult) { if (r.responseCode == BillingClient.BillingResponseCode.OK) refresh() else _state.update { it.copy(available = false) } }
                override fun onBillingServiceDisconnected() { _state.update { it.copy(available = false) } }
            })
        } catch (_: Exception) { _state.update { it.copy(available = false) } }
    }

    fun refresh() {
        if (!client.isReady) { connect(); return }
        val inapp = QueryProductDetailsParams.newBuilder().setProductList((INAPP + TIPS).map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.INAPP).build() }).build()
        client.queryProductDetailsAsync(inapp) { r, res ->
            res.productDetailsList.forEach { details[it.productId] = it }
            _state.update { s -> s.copy(available = s.available || (r.responseCode == BillingClient.BillingResponseCode.OK && res.productDetailsList.isNotEmpty()),
                prices = s.prices + res.productDetailsList.mapNotNull { d -> d.oneTimePurchaseOfferDetails?.formattedPrice?.let { d.productId to it } }) }
        }
        val subs = QueryProductDetailsParams.newBuilder().setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(Entitlements.PREMIUM_SUB).setProductType(BillingClient.ProductType.SUBS).build())).build()
        client.queryProductDetailsAsync(subs) { r, res ->
            val d = res.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
            details[d.productId] = d
            val m = offer(d, Entitlements.SUB_MONTHLY); val y = offer(d, Entitlements.SUB_YEARLY)
            _state.update { s -> s.copy(available = s.available || r.responseCode == BillingClient.BillingResponseCode.OK,
                prices = s.prices + listOfNotNull(m?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice?.let { Entitlements.SUB_MONTHLY to it }, y?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice?.let { Entitlements.SUB_YEARLY to it }),
                trialYearly = (y?.pricingPhases?.pricingPhaseList?.size ?: 0) > 1) }
        }
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { r1, a ->
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()) { r2, b ->
                if (r1.responseCode == BillingClient.BillingResponseCode.OK && r2.responseCode == BillingClient.BillingResponseCode.OK) handle(a + b, restore = true)
            }
        }
    }

    private fun offer(d: ProductDetails, plan: String) = d.subscriptionOfferDetails?.filter { it.basePlanId == plan }?.let { l -> l.firstOrNull { it.offerId != null } ?: l.firstOrNull() }

    /** productOrPlan: premium_unlock | pack_retro | pack_neon | pack_natur | pack_alle | monatlich | jaehrlich */
    fun purchase(activity: Activity, productOrPlan: String): Boolean {
        val isSub = productOrPlan == Entitlements.SUB_MONTHLY || productOrPlan == Entitlements.SUB_YEARLY
        val d = details[if (isSub) Entitlements.PREMIUM_SUB else productOrPlan]
        val o = if (isSub && d != null) offer(d, productOrPlan) else null
        if (!client.isReady || d == null || (isSub && o == null)) {
            _state.update { it.copy(message = tr("Google Play ist gerade nicht erreichbar. Bitte später erneut versuchen.")) }; connect(); return false
        }
        val pp = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d); if (o != null) pp.setOfferToken(o.offerToken)
        return client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(pp.build())).build()).responseCode == BillingClient.BillingResponseCode.OK
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    private fun onPurchases(r: BillingResult, p: List<Purchase>?) {
        when (r.responseCode) {
            BillingClient.BillingResponseCode.OK -> handle(p.orEmpty(), restore = false)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _state.update { it.copy(message = tr("Kauf nicht abgeschlossen (Code {0}).", r.responseCode)) }
        }
    }

    private fun handle(purchases: List<Purchase>, restore: Boolean) {
        val bought = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        // Danke-Kaffee sofort verbrauchen (kann erneut gekauft werden), danach Danke-Animation
        bought.filter { p -> p.products.any { it in TIPS } }.forEach { p ->
            client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { r, _ ->
                if (r.responseCode == BillingClient.BillingResponseCode.OK) _state.update { it.copy(thanks = it.thanks + 1, message = tr("Danke für deine Unterstützung! ☕")) }
            }
        }
        bought.filter { !it.isAcknowledged && it.products.any { id -> id in ALL } }.forEach { client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()) { } }
        val ids = bought.flatMap { it.products }.filter { it in ALL }.toSet()
        val pending = purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        val newOwned = if (restore) ids else _state.value.owned + ids
        _state.update { it.copy(owned = newOwned, pending = pending, message = when { ids.isNotEmpty() && !restore -> tr("Danke! Freigeschaltet."); pending && !restore -> tr("Zahlung ausstehend – wird nach Abschluss freigeschaltet."); else -> it.message }) }
        onOwnedChanged(newOwned)
    }

    fun end() = try { client.endConnection() } catch (_: Exception) { }
}
