package com.markettwits.sportsouce.shop.item.presentation.components.panes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.commerce.rememberProductPhotos
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemDescriptionOrOptions
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemExtraOptions
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemImagePager
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemPriceRow
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemTitle

@Composable
internal fun ShopItemLargePane(
    modifier: Modifier = Modifier,
    item: ShopItem,
    options: List<ShopExtraOptions>,
    cartContent: @Composable (Modifier) -> Unit,
    onClickOption: (String) -> Unit,
) {
    Row(modifier = modifier.padding(top = SauceSpacing.extraLarge)) {
        ShopItemImagePager(
            modifier = Modifier
                .weight(1.5f),
            imageUrl = rememberProductPhotos(item.visual.imageUrl)
        )
        Column(
            modifier = Modifier
                .weight(2f)
                .padding(horizontal = SauceSpacing.large)
        ) {
            ShopItemTitle(title = item.visual.displayName)
            ShopItemPriceRow(price = item.price)
            ShopItemExtraOptions(
                extraOption = options,
                onClickOption = onClickOption
            )
            ShopItemDescriptionOrOptions(
                description = item.visual.description,
                options = item.options,
                variants = options,
            )
            cartContent(
                Modifier
                    .padding(top = SauceSpacing.large)
                    .fillMaxWidth()
            )
        }
    }
}