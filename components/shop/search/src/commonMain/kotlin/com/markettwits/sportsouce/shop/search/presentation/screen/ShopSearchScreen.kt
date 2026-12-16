package com.markettwits.sportsouce.shop.search.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.search.presentation.component.ShopSearchComponent
import com.markettwits.sportsouce.shop.search.presentation.components.inner.SearchHistoryColumn
import com.markettwits.sportsouce.shop.search.presentation.components.inner.ShopSearchBarInner
import com.markettwits.sportsouce.shop.search.presentation.store.ShopSearchStore

@Composable
fun ShopSearchScreen(modifier: Modifier = Modifier, component: ShopSearchComponent) {
    val state by component.state.collectAsState()
    Scaffold(
        modifier = modifier,
        topBar = {
            ShopSearchBarInner(
                query = state.query,
                onQueryChanged = {
                    component.obtainEvent(ShopSearchStore.Intent.OnUpdateQuery(it))
                },
                onBrushClicked = {
                    component.obtainEvent(ShopSearchStore.Intent.OnClearQuery)
                },
                onClickBack = {
                    component.obtainEvent(ShopSearchStore.Intent.OnClickGoBack)
                },
                onApplyQuery = {
                    component.obtainEvent(ShopSearchStore.Intent.OnApplyQuery)
                },
            )
        },
    ) { paddingValues ->
        AdaptivePane {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .imePadding()
                    .background(SauceTheme.colors.background),
            ) {
                if (state.historyItems.isNotEmpty()) {
                    SearchHistoryColumn(
                        items = state.historyItems,
                        onClick = { value ->
                            component.obtainEvent(ShopSearchStore.Intent.OnClickHistoryItem(value))
                        },
                    )
                } else {
                    SauceEmptyState(
                        modifier = Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
                        title = "Поиск по магазину",
                        description = "Введите название товара или бренда.",
                        illustration = SauceEmptyIllustration.Search,
                    )
                }
            }
        }
    }
}
