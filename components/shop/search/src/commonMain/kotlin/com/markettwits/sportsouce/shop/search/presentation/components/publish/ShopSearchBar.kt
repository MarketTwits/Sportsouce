package com.markettwits.sportsouce.shop.search.presentation.components.publish

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.SauceSearchBarRow
import com.markettwits.core_ui.items.components.topbar.SauceSearchLink
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton

@Composable
fun ShopSearchBar(
    modifier: Modifier = Modifier,
    query: String,
    isShowFilter: Boolean,
    onClickBack: () -> Unit,
    onClickSearchPanel: () -> Unit,
    onClickFilter: () -> Unit,
    onBrushClicked: () -> Unit,
) {
    SauceSearchBarRow(modifier, onBack = onClickBack) {
        SauceSearchLink(query.ifBlank { "Поиск товара" }, onClickSearchPanel, Modifier.weight(1f), maxLines = 2)
        if (query.isNotBlank()) {
            SauceGlassIconButton(onBrushClicked, contentDescription = "Очистить поиск", visualSize = 40.dp, shadowElevation = 2.dp) {
                Icon(Icons.Default.Close, contentDescription = null)
            }
        }
        if (isShowFilter) SauceTopBarFilterButton(onClick = onClickFilter)
    }
}
