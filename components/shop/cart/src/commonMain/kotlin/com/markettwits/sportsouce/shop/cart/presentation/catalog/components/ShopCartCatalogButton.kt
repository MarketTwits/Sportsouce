package com.markettwits.sportsouce.shop.cart.presentation.catalog.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun ShopCartCatalogButton(
    modifier: Modifier = Modifier,
    price: String,
    count: Int,
    onClick: () -> Unit,
) {
    val colors = SauceTheme.colors
    FloatingActionButton(
        modifier = modifier,
        onClick = onClick,
        shape = SauceShapes.field,
        containerColor = colors.actionSoft,
        contentColor = colors.action,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        ) {
            val pulse = rememberSaucePulse(count)
            Box(contentAlignment = Alignment.CenterStart) {
                Icon(Icons.Default.ShoppingCart, "Корзина", Modifier.size(SauceSizes.icon))
                if (count > 0) {
                    // Measure the badge inside the button so wider counts cannot overlap the price.
                    Box(
                        Modifier.padding(start = SauceSizes.icon - SauceSpacing.small, bottom = SauceSpacing.large)
                            .then(pulse)
                            .background(colors.actionSoft, SauceShapes.button)
                            .padding(SauceSpacing.extraSmall / 2)
                            .background(colors.action, SauceShapes.button)
                            .sizeIn(minWidth = SauceSpacing.large + SauceSpacing.extraSmall,
                                minHeight = SauceSpacing.large + SauceSpacing.extraSmall)
                            .padding(horizontal = SauceSpacing.extraSmall),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (count > 99) "99+" else count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onAction,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = "$price ₽",
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
