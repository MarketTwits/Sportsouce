package com.markettwits.sportsouce.starts.random.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.random.presentation.store.StartRandomStore

@Composable
fun StartRandomScreen(component: StartRandomComponent) {
    val state by component.value.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SauceTheme.colors.background),
        contentAlignment = Alignment.Center,
    ) {
        if (state.isLoading && state.error == null) {
            SauceSkeletonGroup(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(SauceSpacing.large),
                contentDescription = "Подбор случайного старта",
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    SauceListPlaceholder(
                        variant = SauceSkeletonVariant.HorizontalItem,
                        showSecondaryLine = true,
                    )
                }
            }
        }
        state.error?.SauceErrorScreen(
            onClickGoBack = { component.obtainEvent(StartRandomStore.Intent.GoBack) },
            onClickRetry = { component.obtainEvent(StartRandomStore.Intent.Retry) },
        )
    }
}
