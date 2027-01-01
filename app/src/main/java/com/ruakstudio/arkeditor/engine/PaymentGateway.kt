package com.ruakstudio.arkeditor.engine

/** Result of attempting to purchase ARK Editor Pro through a [PaymentGateway]. */
sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object Cancelled : PurchaseResult
    data class Failed(val reason: String? = null) : PurchaseResult
    data object Unavailable : PurchaseResult
}

/**
 * Payment provider abstraction for ARK Editor Pro (₹49).
 * Plug in Google Play Billing / backend verification when ready; only
 * [PurchaseResult.Success] may unlock Pro entitlements.
 */
interface PaymentGateway {
    suspend fun purchasePro(): PurchaseResult
}

/** Default gateway while the real payment backend is not yet connected. */
object UnavailablePaymentGateway : PaymentGateway {
    override suspend fun purchasePro(): PurchaseResult = PurchaseResult.Unavailable
}
