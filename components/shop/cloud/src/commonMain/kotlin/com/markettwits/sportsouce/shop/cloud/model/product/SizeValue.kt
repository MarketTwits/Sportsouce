package com.markettwits.sportsouce.shop.cloud.model.product

import kotlinx.serialization.Serializable

@Serializable
data class SizeValue(
    val createdAt: String? = null,
    val imageId: Int?,
    val name: String,
    val product_option_uuid: String,
    val updatedAt: String? = null,
    val uuid: String
)
