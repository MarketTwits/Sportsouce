package com.markettwits.sportsouce.starts.popular.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.progress.SauceListPlaceholder
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.progress.SauceSkeletonVariant
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.starts.popular.presentation.component.StartsPopularComponent
import com.markettwits.sportsouce.starts.popular.presentation.components.StartsPopularContent
import com.markettwits.sportsouce.starts.popular.presentation.store.StartsPopularStore

@Composable
internal fun PopularStartsScreen(component: StartsPopularComponent) {

    val state by component.state.collectAsState()

    Scaffold(
        topBar = {
            TopBarWithClip(title = "Популярное") {
                component.obtainEvent(StartsPopularStore.Intent.OnClickBack)
            }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                state.isLoading && state.starts.isEmpty() -> {
                    SauceSkeletonGroup(
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Загрузка популярных стартов",
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(SauceSpacing.large),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                        ) {
                            repeat(4) {
                                SauceListPlaceholder(
                                    variant = SauceSkeletonVariant.HorizontalItem,
                                    showSecondaryLine = true,
                                )
                            }
                        }
                    }
                }

                state.error != null && state.starts.isEmpty() -> {
                    state.error?.SauceErrorScreen(
                        modifier = Modifier.fillMaxSize(),
                        onClickRetry = { component.obtainEvent(StartsPopularStore.Intent.Retry) },
                    )
                }

                state.starts.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(SauceSpacing.large),
                    ) {
                        SauceListStateCard(
                            title = "Популярных стартов пока нет",
                            description = "Список обновится, как только появятся старты с просмотрами.",
                            icon = Icons.Default.EventBusy,
                            primaryAction = SauceStateAction(
                                label = "Обновить",
                                onClick = { component.obtainEvent(StartsPopularStore.Intent.Retry) },
                            ),
                        )
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        state.error?.let { refreshError ->
                            refreshError.SauceErrorNotice(
                                modifier = Modifier.padding(
                                    horizontal = SauceSpacing.large,
                                    vertical = SauceSpacing.small,
                                ),
                                title = "Не удалось обновить популярные старты",
                                onClickRetry = { component.obtainEvent(StartsPopularStore.Intent.Retry) },
                                compact = true,
                            )
                        }

                        StartsPopularContent(
                            isRefreshing = state.isLoading && state.starts.isNotEmpty(),
                            items = state.starts,
                            onRefresh = {
                                component.obtainEvent(StartsPopularStore.Intent.Retry)
                            },
                            onClick = {
                                component.obtainEvent(StartsPopularStore.Intent.OnClickStart(it))
                            }
                        )
                    }
                }
            }
        }
    }
}