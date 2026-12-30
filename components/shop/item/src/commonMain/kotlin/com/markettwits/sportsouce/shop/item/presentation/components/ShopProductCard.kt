package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.commerce.SauceProductCard
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.shop.domain.model.ShopItem

// Only the space for the price and label needs to scale with the font.
fun shopProductColumns(width: Dp, fontScale: Float, maxColumns: Int): Int {
    val gap = SauceSpacing.medium
    val available = width - SauceSpacing.large * 2
    val minimum = maxOf(152.dp, 92.dp * fontScale + SauceSpacing.small * 2)
    return ((available + gap) / (minimum + gap)).toInt().coerceIn(1, maxColumns)
}

@Composable
fun ShopProductCard(modifier: Modifier = Modifier, shopItem: ShopItem, onItemClick: (ShopItem) -> Unit) {
    SauceProductCard(
        title = shopItem.visual.displayName.trim(),
        variant = remember(shopItem.visual.displayName, shopItem.options) { shopItem.variantLabel() },
        images = shopItem.visual.imageUrl,
        current = shopItem.price.currentPrice,
        previous = shopItem.price.previousPrice,
        discount = shopItem.price.discount,
        modifier = modifier,
        onClick = { onItemClick(shopItem) },
    )
}

// The server sometimes supplies a short model name for several distinct SKUs.
// A full name with a parenthesized variant already uses the second line.
private fun ShopItem.variantLabel(): String? {
    val title = visual.displayName
    if ('(' in title) return null
    fun option(name: String) = options.firstOrNull { it.optionTitle.trim().equals(name, ignoreCase = true) }
        ?.optionValue?.trim()?.takeIf { it.isNotEmpty() }

    val size = option("Размер") ?: return null
    if (title.split(' ', ',', '/').any { it.equals(size, ignoreCase = true) }) return null
    val color = option("Цвет")?.takeUnless { title.contains(it, ignoreCase = true) }
    return if (color == null) "Размер $size" else "Размер $size · $color"
}
