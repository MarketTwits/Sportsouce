package com.markettwits.sportsouce.shop.catalog.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.bottomNavigationOverlap
import com.markettwits.core_ui.items.components.navigation.excludeReservedBottomInset
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.SauceTopBarSection
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.cart.presentation.catalog.component.ShopCartCatalogComponent
import com.markettwits.sportsouce.shop.cart.presentation.catalog.components.ShopCartCatalogWidget
import com.markettwits.sportsouce.shop.catalog.presentation.component.ShopCatalogComponent
import com.markettwits.sportsouce.shop.catalog.presentation.components.ShopItemsContent
import com.markettwits.sportsouce.shop.catalog.presentation.store.ShopCatalogStore
import com.markettwits.sportsouce.shop.filter.presentation.component.ShopFilterComponent
import com.markettwits.sportsouce.shop.filter.presentation.components.api.SelectedFilterParams
import com.markettwits.sportsouce.shop.filter.presentation.screen.ShopFilterScreen
import com.markettwits.sportsouce.shop.search.presentation.components.publish.ShopSearchBar
import kotlinx.coroutines.launch

@Composable
fun ShopCatalogScreen(
    modifier: Modifier = Modifier,
    catalogComponent: ShopCatalogComponent,
    cartComponent: ShopCartCatalogComponent,
    filterComponent: ShopFilterComponent,
) {
    val state by catalogComponent.state.collectAsState()
    val shopItems = state.shopItems.collectAsLazyPagingItems()
    val colors = SauceTheme.colors
    val systemBottomInset = WindowInsets.safeDrawing.excludeReservedBottomInset().asPaddingValues().calculateBottomPadding()
    val dockOverlap = bottomNavigationOverlap()
    val dockCleared = dockOverlap <= systemBottomInset
    // SauceLazyVerticalGrid already adds the dock overlap, even during the exit animation.
    val remainingInset = (systemBottomInset - dockOverlap).coerceAtLeast(0.dp)
    val openSearch = { catalogComponent.obtainEvent(ShopCatalogStore.Intent.OnClickSearch) }
    val toggleFilter = { catalogComponent.obtainEvent(ShopCatalogStore.Intent.OnClickFilter) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= SauceSizes.wideFilterBreakpoint
        val compactFilter = !wide && state.isShowFilter && maxHeight < 480.dp
        val catalogue: @Composable BoxScope.() -> Unit = {
            var cartHeight by remember { mutableIntStateOf(0) }
            val clearance = if (dockCleared && cartHeight > 0) {
                with(LocalDensity.current) { cartHeight.toDp() } + SauceSpacing.large
            } else 0.dp
            AdaptivePane(backgroundColor = colors.background) {
                Column {
                    SauceTopBarSection { SelectedFilterParams(component = filterComponent) }
                    CompositionLocalProvider(
                        LocalScrollContentBottomPadding provides LocalScrollContentBottomPadding.current + remainingInset + clearance,
                    ) {
                        ShopItemsContent(items = shopItems, onClickItem = {
                            catalogComponent.obtainEvent(ShopCatalogStore.Intent.OnClickItem(it))
                        })
                    }
                }
            }
            // The shop hides the root dock. Wait for it to clear before showing the fixed cart.
            if (dockCleared) {
                AnimatedVisibility(
                    visible = wide || !state.isShowFilter,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(
                        end = SauceSpacing.large,
                        bottom = systemBottomInset + SauceSpacing.large,
                    ),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    // The wrapper shrinks to zero when the last item leaves the cart.
                    Box(Modifier.onSizeChanged { cartHeight = it.height }) {
                        ShopCartCatalogWidget(component = cartComponent)
                    }
                }
            }
        }

        SauceScaffold(
            modifier = Modifier.sauceKeyboardShortcuts(onSearch = openSearch.takeUnless { state.isShowFilter }),
            containerColor = colors.background,
            topBar = {
                if (!compactFilter) ShopSearchBar(
                    query = state.queryState,
                    isShowFilter = true,
                    onClickSearchPanel = openSearch,
                    onClickFilter = toggleFilter,
                    onBrushClicked = { catalogComponent.obtainEvent(ShopCatalogStore.Intent.ApplyQuery("")) },
                    onClickBack = { catalogComponent.obtainEvent(ShopCatalogStore.Intent.OnClickGoBack) },
                )
            },
        ) { paddingValues ->
            Box(Modifier.fillMaxSize().padding(top = paddingValues.calculateTopPadding())) {
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxHeight(), content = catalogue)
                        if (state.isShowFilter) {
                            ShopFilterScreen(
                                component = filterComponent,
                                onClickGoBack = toggleFilter,
                                onClickApplyFilter = {},
                                sidePanel = true,
                            )
                        }
                    }
                } else {
                    ShopFilterDrawer(
                        visible = state.isShowFilter,
                        filterComponent = filterComponent,
                        onToggleFilter = toggleFilter,
                        content = { Box(Modifier.fillMaxSize(), content = catalogue) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopFilterDrawer(
    visible: Boolean,
    filterComponent: ShopFilterComponent,
    onToggleFilter: () -> Unit,
    content: @Composable () -> Unit,
) {
    val drawerState = rememberDrawerState(if (visible) DrawerValue.Open else DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val latestVisible by rememberUpdatedState(visible)
    var wasOpen by remember { mutableStateOf(drawerState.isOpen) }
    LaunchedEffect(drawerState.currentValue) {
        val open = drawerState.isOpen
        if (open != wasOpen) {
            wasOpen = open
            if (open != latestVisible) onToggleFilter()
        }
    }
    LaunchedEffect(visible) {
        if (visible) drawerState.open() else drawerState.close()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerState = drawerState,
                modifier = Modifier.width(SauceSizes.filterPanelWidth),
                drawerShape = SauceShapes.drawer,
                drawerContainerColor = SauceTheme.colors.surface,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                ShopFilterScreen(
                    component = filterComponent,
                    onClickGoBack = onToggleFilter,
                    onClickApplyFilter = { scope.launch { drawerState.close() } },
                    keyboardActive = visible || drawerState.isOpen,
                )
            }
        },
        content = content,
    )
}
