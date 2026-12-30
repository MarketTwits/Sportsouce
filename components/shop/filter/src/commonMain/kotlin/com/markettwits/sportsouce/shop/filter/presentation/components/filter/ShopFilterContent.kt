package com.markettwits.sportsouce.shop.filter.presentation.components.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.filter.SauceFilterSidePanel
import com.markettwits.core_ui.items.components.navigation.SauceActionFooter
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.filter.domain.models.ShopCategoryItem
import com.markettwits.sportsouce.shop.filter.domain.models.ShopOptionInfo
import com.markettwits.sportsouce.shop.filter.presentation.store.ShopFilterStore

@Composable
internal fun ShopFilterContent(
    modifier: Modifier = Modifier,
    state: ShopFilterStore.State,
    sidePanel: Boolean,
    keyboardActive: Boolean,
    onClickGoBack: () -> Unit,
    onClickRetry: () -> Unit,
    onClickReset: () -> Unit,
    onMaxPriceChange: (String) -> Unit,
    onMinPriceChange: (String) -> Unit,
    onOptionClick: (ShopOptionInfo.Value) -> Unit,
    onClickCategory: (ShopCategoryItem?) -> Unit,
    onClickApplyFilter: () -> Unit,
) {
    val haptics = rememberSauceHaptics()
    val body: @Composable (Modifier, Boolean) -> Unit = { contentModifier, scrollActions ->
        val error = state.error
        when {
            state.isLoading && error == null && state.categories.isEmpty() && state.options.isEmpty() -> SauceSkeletonGroup(
                modifier = contentModifier
                    .fillMaxSize()
                    .padding(SauceSpacing.large),
                contentDescription = "Загрузка фильтров",
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                ) {
                    repeat(4) {
                        SauceSkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(SauceSizes.fieldMinHeight),
                            shape = SauceShapes.field,
                        )
                    }
                }
            }

            error != null -> error.SauceErrorScreen(
                modifier = contentModifier,
                onClickRetry = onClickRetry,
            )

            else -> Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .sauceVerticalScroll(rememberScrollState(), scrollUnderTopBar = false)
                    .padding(SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
            ) {
                ShopFilterCategories(
                    categories = state.categories,
                    currentPath = state.selectedCategoryPath,
                    onClickCategory = {
                        haptics.selection()
                        onClickCategory(it)
                    },
                )
                ShopFilterPriceSlider(
                    shopFilterPrice = state.selectedPrice,
                    onMaxPriceChange = onMaxPriceChange,
                    onMinPriceChange = onMinPriceChange,
                )
                ShopFilterOptions(
                    options = state.options,
                    selectedOptions = state.selectedOptionUID,
                    onOptionClick = {
                        haptics.selection()
                        onOptionClick(it)
                    },
                )
                if (scrollActions && !state.isLoading) {
                    ShopFilterApplyButton(onClickReset = onClickReset, onClickApply = onClickApplyFilter)
                }
            }
        }
    }

    val form: @Composable (Modifier) -> Unit = { viewport ->
        BoxWithConstraints(viewport.fillMaxSize().imePadding()) {
            // The footer can contain two rows. Pin it only if a labelled price editor still fits.
            val scrollActions = maxHeight < 280.dp
            Column(Modifier.fillMaxSize()) {
                body(Modifier.weight(1f).clipToBounds(), scrollActions)
                if (!scrollActions && !state.isLoading && state.error == null) {
                    SauceActionFooter {
                        HorizontalDivider(color = SauceTheme.colors.border)
                        ShopFilterApplyButton(onClickReset = onClickReset, onClickApply = onClickApplyFilter)
                    }
                }
            }
        }
    }

    if (sidePanel) {
        SauceFilterSidePanel(onDismissRequest = onClickGoBack, modifier = modifier) {
            form(Modifier.weight(1f))
        }
    } else {
        Scaffold(
            modifier = modifier.sauceKeyboardShortcuts(onEscape = onClickGoBack.takeIf { keyboardActive }),
            containerColor = SauceTheme.colors.surface,
            topBar = { ShopFilterTopBar(onClickBack = onClickGoBack) },
        ) { paddingValues ->
            form(Modifier.padding(paddingValues).consumeWindowInsets(paddingValues))
        }
    }
}
