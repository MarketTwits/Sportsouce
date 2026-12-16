package com.markettwits.sportsouce.shop.search.presentation.components.inner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar

@Composable
internal fun ShopSearchBarInner(
    modifier: Modifier = Modifier,
    query: String = "",
    onQueryChanged: (String) -> Unit,
    onBrushClicked: () -> Unit,
    onClickBack: () -> Unit,
    onApplyQuery: () -> Unit,
) {
    SauceSearchBar(
        modifier = modifier,
        query = query,
        placeholder = "Поиск товара",
        autoFocus = true,
        onQueryChange = onQueryChanged,
        onBack = onClickBack,
        onClear = onBrushClicked,
        onSearch = { onApplyQuery() },
    )
}
