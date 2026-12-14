package com.markettwits.sportsouce.starts.starts.presentation.screen

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffold
import com.markettwits.core_ui.items.components.toolbar.ScrollStrategy
import com.markettwits.core_ui.items.components.toolbar.rememberCollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.screens.PullToRefreshScreen
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.search.presentation.components.publish.StartsSearchBarPublic
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsScreen
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsTabUiState
import com.markettwits.sportsouce.starts.starts.presentation.component.StartsUiState
import com.markettwits.sportsouce.starts.starts.presentation.components.StartsScreenList
import com.markettwits.sportsouce.starts.starts.presentation.components.TabBar


@Composable
fun StartsScreen(
    component: StartsScreen,
    toolbarActions: @Composable () -> Unit = {},
) {
    val state by component.starts.subscribeAsState()
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val colors = SauceTheme.colors

    CollapsingToolbarScaffold(
        modifier = Modifier.background(colors.background).sauceKeyboardShortcuts(onSearch = component::onSearchClick),
        scrollStrategy = ScrollStrategy.EnterAlwaysCollapsed,
        state = rememberCollapsingToolbarScaffoldState(),
        toolbarGlassColor = colors.background,
        toolbarGlassAlpha = 1f,
        toolbarFloatingGlass = true,
        toolbar = {
            StartsSearchBarPublic(
                onClickSearchPanel = component::onSearchClick,
                onClickSettings = component::onSettingsClick,
                actions = { toolbarActions() }
            )
        }
    ) {
        PullToRefreshScreen(
            isRefreshing = (state as? StartsUiState.Success)?.isRefreshing == true,
            indicatorCenterY = 76.dp,
            onRefresh = {
                component.retry(currentPage)
            }) {
            TabBar(
                onPageChanged = {
                    currentPage = it
                    component.onPageSelected(it)
                },
                content = { page, topContentPadding ->
                    val tabState = (state as? StartsUiState.Success)?.tabs?.getOrNull(page)
                    StartsScreenList(
                        page = page,
                        topContentPadding = topContentPadding,
                        isActiveTab = page == currentPage,
                        state = tabState ?: when (state) {
                            is StartsUiState.Failed -> StartsTabUiState(
                                error = (state as StartsUiState.Failed).error,
                                isInitialized = true,
                            )

                            is StartsUiState.Loading -> StartsTabUiState(
                                isLoading = true
                            )

                            is StartsUiState.Success -> error("Unexpected tab state")
                        },
                        onClickRetry = { component.retry(page) },
                        onClickItem = component::onItemClick,
                        onLoadNext = { component.onLoadNext(page) }
                    )
                },
            )
        }
    }
}
