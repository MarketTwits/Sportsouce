package com.markettwits.sportsouce.shop.search.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceSpacing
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(SauceSpacing.large),
                        contentAlignment = Alignment.Center,
                    ) {
                        SauceListStateCard(
                            title = "История поиска пуста",
                            description = "Недавние поисковые запросы появятся здесь после первого поиска по каталогу.",
                            icon = Icons.Default.Search,
                        )
                    }
                }
            }
        }
    }
}
