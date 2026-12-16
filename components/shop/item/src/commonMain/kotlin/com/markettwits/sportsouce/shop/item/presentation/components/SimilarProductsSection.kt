package com.markettwits.sportsouce.shop.item.presentation.components

import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.presentation.components.similar.ShopItemSimilarShimmerCard

fun LazyListScope.similarProductsItems(
    items: LazyPagingItems<ShopItem>,
    columns: Int,
    onClickItem: (ShopItem) -> Unit,
) {
    val isInitialLoading = items.loadState.refresh is LoadState.Loading && items.itemCount == 0

    if (!isInitialLoading && items.itemCount == 0) return

    item {
        Text(
            modifier = Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
            text = "Похожие товары",
            style = MaterialTheme.typography.titleMedium,
            color = SauceTheme.colors.textPrimary,
        )
    }

    if (isInitialLoading) {
        item(key = "similar-loading") {
            SauceSkeletonGroup(contentDescription = "Загрузка похожих товаров") {
                Column {
                    repeat(2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium / 2),
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)
                        ) {
                            repeat(columns) {
                                ShopItemSimilarShimmerCard(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    } else if (items.itemCount > 0) {
        items(
            count = (items.itemCount + columns - 1) / columns,
        ) { rowIndex ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium / 2),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)
            ) {
                for (columnIndex in 0 until columns) {
                    val itemIndex = rowIndex * columns + columnIndex
                    if (itemIndex < items.itemCount) {
                        items[itemIndex]?.let { shopItem ->
                            ShopProductCard(
                                modifier = Modifier.weight(1f),
                                shopItem = shopItem,
                                onItemClick = { onClickItem(it) }
                            )
                        } ?: Spacer(Modifier.weight(1f))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

    }
}
