package com.markettwits.sportsouce.shop.domain.model

import com.markettwits.buildkonfig.SportsauceRuntime
import kotlinx.serialization.Serializable


@Serializable
data class ShopItem(
    val id: String,
    val code: String,
    val quantity : Int,
    val price: Price,
    val visual: Visual,
    val options: List<Option>,
    val categories: List<Category> = emptyList(),
) {
    // Older carts store an absolute URL. Resolve the current route from the selected variant instead.
    val fullPathUrl: String
        get() = if (id.isBlank()) "" else SportsauceRuntime.environment.shopProductUrl(id)

    @Serializable
    data class Category(
        val id: Int,
        val title: String,
    )
    @Serializable
    data class Price(
        val currentPrice: String,
        val previousPrice: String?,
        val discount: Int?,
    )

    @Serializable
    data class Visual(
        val imageUrl: List<String>,
        val description: String,
        val displayName: String,
    )

    @Serializable
    data class Option(
        val id: String,
        val optionTitle: String,
        val optionValue: String
    )
}
