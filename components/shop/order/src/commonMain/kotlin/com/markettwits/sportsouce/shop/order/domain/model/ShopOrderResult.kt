package com.markettwits.sportsouce.shop.order.domain.model


data class ShopOrderResult(
    val errors: List<Error>,
    val order: ShopOrder? = null,
    val payment: Payment? = null
) {

    data class Payment(
        val formUrl: String,
        val orderId: String
    )

    data class Error(
        val existingQuantity: Int,
        val requestedQuantity: Int,
        val partlyExists: Boolean,
        val message: String,
        val productId: String,
    )

}

internal fun ShopOrderResult.getUrlAfterCreateOrder() : String {
    return if (order != null){
            if (order.paidOnline)
                 payment?.formUrl?.takeIf { it.isNotBlank() } ?: order.getOrderDetailUrl()
            else
                 order.getOrderDetailUrl()
    } else errors.firstOrNull()?.message ?: "Что то пошло не так"
}
