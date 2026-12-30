package com.markettwits.sportsouce.shop.cart.presentation.cart.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.commerce.*
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.intent.composable.rememberIntentActionByPlatform
import com.markettwits.sportsouce.shop.cart.domain.ShopItemCart

@Composable
internal fun ShopCartItem(modifier: Modifier = Modifier, shopCartItemCart: ShopItemCart,
    onClickIncrease: (ShopItemCart) -> Unit, onClickDecrease: (ShopItemCart) -> Unit,
    onClickDelete: (ShopItemCart) -> Unit, onItemClick: (ShopItemCart) -> Unit) {
    val item = shopCartItemCart.item
    var expanded by rememberSaveable { mutableStateOf(false) }
    val intent = rememberIntentActionByPlatform()
    OnBackgroundCard(modifier, onClick = { onItemClick(shopCartItemCart) }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val menu: @Composable () -> Unit = {
                Box {
                    IconButton({ expanded = true }, Modifier.size(SauceSizes.touchTarget)) {
                        Icon(SauceIcons.More, "Действия с товаром", tint = SauceTheme.colors.textSecondary)
                    }
                    ShopCartDropDownMenu(expanded = expanded, onClickDismiss = { expanded = false },
                        onClickDeleteItem = { expanded = false; onClickDelete(shopCartItemCart) },
                        onClickShare = item.fullPathUrl.takeIf(String::isNotBlank)?.let { url ->
                            { intent.sharePlainText(url) }
                        },
                        onClickCopyArticul = { expanded = false; intent.copyToSystemBuffer(item.code) })
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val imageWidth = 72.dp
                val gap = 12.dp
                val titleWidth = maxWidth - imageWidth - SauceSizes.touchTarget - gap * 2
                val titleStyle = MaterialTheme.typography.bodyMedium
                val title = item.visual.displayName
                val measurer = rememberTextMeasurer()
                val inline = titleWidth > 0.dp && !measurer.measure(
                    text = title,
                    style = titleStyle,
                    maxLines = 3,
                    constraints = Constraints(maxWidth = with(LocalDensity.current) { titleWidth.roundToPx() }),
                ).hasVisualOverflow
                if (!inline) Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(Modifier.fillMaxWidth()) {
                        SauceProductImage(item.visual.imageUrl.firstOrNull(), Modifier.size(imageWidth, 96.dp).clip(SauceShapes.field))
                        Spacer(Modifier.weight(1f))
                        menu()
                    }
                    Text(title, style = titleStyle,
                        color = SauceTheme.colors.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                } else Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    SauceProductImage(item.visual.imageUrl.firstOrNull(), Modifier.size(imageWidth, 96.dp).clip(SauceShapes.field))
                    Text(title, Modifier.weight(1f), style = titleStyle,
                        color = SauceTheme.colors.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    menu()
                }
            }
            SaucePrice(item.price.currentPrice, item.price.previousPrice, item.price.discount)
            ShopItemCounter(itemCount = shopCartItemCart.count, isIncreaseAvailable = shopCartItemCart.isIncreaseAvailable(),
                onClickDecrease = { onClickDecrease(shopCartItemCart) }, onClickIncrease = { onClickIncrease(shopCartItemCart) })
        }
    }
}

@Composable
internal fun ShopItemCounter(modifier: Modifier = Modifier, itemCount: Int, isIncreaseAvailable: Boolean,
    onClickDecrease: () -> Unit, onClickIncrease: () -> Unit) {
    SauceQuantityStepper(itemCount, onClickDecrease, onClickIncrease, modifier, canIncrease = isIncreaseAvailable)
}
