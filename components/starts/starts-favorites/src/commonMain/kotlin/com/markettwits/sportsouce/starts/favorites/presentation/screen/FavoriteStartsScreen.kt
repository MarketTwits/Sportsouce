package com.markettwits.sportsouce.starts.favorites.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.composable.SauceErrorNotice
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.extensions.showUndoSnackbar
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.starts.favorites.presentation.component.StartsFavoritesComponent
import com.markettwits.sportsouce.starts.favorites.presentation.components.StartsFavoritesContent
import com.markettwits.sportsouce.starts.favorites.presentation.store.StartsPopularStore
import kotlinx.coroutines.launch

@Composable
fun FavoriteStartsScreen(component: StartsFavoritesComponent) {

    val state by component.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var previousRemovals by remember(component) { mutableStateOf(state.removedStartIds) }
    LaunchedEffect(state.removedStartIds) {
        val removed = state.removedStartIds - previousRemovals
        previousRemovals = state.removedStartIds
        val start = state.starts.lastOrNull { it.id in removed } ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.showUndoSnackbar("«${start.name}» удалён из избранного") {
                component.obtainEvent(StartsPopularStore.Intent.OnClickAddStart(start))
            }
        }
    }

    Scaffold(
        topBar = {
            TopBarWithClip(title = "Избранное") {
                component.obtainEvent(StartsPopularStore.Intent.OnClickBack)
            }
        },
        snackbarHost = { SauceSnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            val visibleItems = state.starts.filterNot { it.id in state.removedStartIds }
            val error = state.error.takeUnless { state.isLoading }
            val topPadding = paddingValues.calculateTopPadding()

            when {
                error != null && visibleItems.isEmpty() -> {
                    error.SauceErrorScreen(
                        modifier = Modifier.padding(top = topPadding),
                        onClickRetry = {
                            component.obtainEvent(StartsPopularStore.Intent.Retry)
                        }
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        error?.let { refreshError ->
                            refreshError.SauceErrorNotice(
                                modifier = Modifier.padding(
                                    top = topPadding + SauceSpacing.small,
                                    start = SauceSpacing.large,
                                    end = SauceSpacing.large,
                                ),
                                title = "Не удалось обновить избранное",
                                onClickRetry = {
                                    component.obtainEvent(StartsPopularStore.Intent.Retry)
                                },
                                compact = true,
                            )
                        }

                        StartsFavoritesContent(
                            modifier = Modifier.padding(
                                top = if (error != null) SauceSpacing.extraSmall else topPadding,
                            ),
                            isEmpty = visibleItems.isEmpty() && error == null,
                            isLoading = state.isLoading && state.starts.isEmpty(),
                            isRefreshing = state.isLoading && state.starts.isNotEmpty(),
                            items = visibleItems,
                            deletingStartIds = state.deletingStartIds,
                            removedStartIds = state.removedStartIds,
                            onRefresh = {
                                component.obtainEvent(StartsPopularStore.Intent.Retry)
                            },
                            onClick = {
                                component.obtainEvent(StartsPopularStore.Intent.OnClickStart(it))
                            },
                            onFavoriteClick = { start ->
                                component.obtainEvent(StartsPopularStore.Intent.OnClickRemoveStart(start))
                            },
                            onAddToFavorites = {
                                component.obtainEvent(StartsPopularStore.Intent.OnClickAddStart(it))
                            }
                        )
                    }
                }
            }
        }
    }
}
