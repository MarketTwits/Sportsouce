package com.markettwits.sportsouce.shop.cloud.model.orders

import com.markettwits.sportsouce.shop.cloud.model.common.Image
import kotlinx.serialization.Serializable

@Serializable
data class OrderItemCompact(
    val brand: String? = null,
    val code: String,
    val description: String? = null,
    val discountPrice: Int? = null,
    val id: String,
    val images: List<Image>,
    val model: String? = null,
    val name: String,
    val orderProduct: OrderProductCostWithCount,
    val price: Int,
)
