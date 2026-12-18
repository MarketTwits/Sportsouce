package com.markettwits.sportsouce.shop.order.domain.model

import com.markettwits.buildkonfig.SportsauceRuntime

data class ShopOrder(
    val cost: String,
    val status : ShopOrderStatus,
    val externalId: String? = null,
    val id: Int,
    val internalId: String,
    val paidOnline: Boolean,
    val createAt : String,
    val paymentMethod: ShopPaymentType,
    val shippingMethod: ShopDeliveryType,
)

fun ShopOrder.getOrderDetailUrl() : String =
    SportsauceRuntime.environment.websiteUrl("order/success?orderId=$internalId")
