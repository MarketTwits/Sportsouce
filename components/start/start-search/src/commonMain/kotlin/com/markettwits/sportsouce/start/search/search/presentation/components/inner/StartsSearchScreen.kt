package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import com.markettwits.core_ui.items.theme.LocalWebRendering
import androidx.compose.runtime.key
import com.markettwits.sportsouce.starts.common.presentation.StartCardSkeleton
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarTone
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.extensions.showUndoSnackbar
import com.markettwits.sportsouce.start.search.search.presentation.component.StartsSearchComponent
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore
import com.markettwits.core_ui.items.theme.SauceMotion
import kotlinx.coroutines.launch

@Composable
fun StartsSearchScreen(component: StartsSearchComponent) {
    val state by component.model.collectAsState()
    val filterSummary = remember(state.filter) { state.filter.summaryValues() }
    val focusManager = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val launchVoiceInput = rememberStartVoiceInput(
        onRecognized = { component.obtainEvent(StartsSearchStore.Intent.ChangeTextFiled(it)) },
        onError = { message ->
            scope.launch {
                snackbar.showSauceSnackbar(message, tone = SauceSnackbarTone.Error, duration = SnackbarDuration.Short)
            }
        },
    )

    Scaffold(
        modifier = Modifier,
        snackbarHost = { SauceSnackbarHost(snackbar) },
        topBar = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StartsSearchBarInner(
                    modifier = Modifier.widthIn(max = 1350.dp),
                    query = state.query,
                    isWithFilter = !state.filter.filterIsEmpty(),
                    filterCount = state.filter.activeCount,
                    onQueryChanged = {
                        component.obtainEvent(StartsSearchStore.Intent.ChangeTextFiled(it))
                    },
                    onBrushClicked = {
                        component.obtainEvent(StartsSearchStore.Intent.OnClickBrushText)
                    },
                    onFilterClicked = {
                        focusManager.clearFocus()
                        component.obtainEvent(StartsSearchStore.Intent.OnClickFilter)
                    },
                    onClickBack = {
                        component.obtainEvent(StartsSearchStore.Intent.OnClickBack)
                    },
                    onClickVoiceSearch = launchVoiceInput?.let { launch ->
                        {
                            focusManager.clearFocus()
                            launch()
                        }
                    },
                )
                AnimatedVisibility(
                    visible = filterSummary.isNotEmpty(),
                    enter = expandVertically(SauceMotion.resize()) + fadeIn(SauceMotion.feedback()),
                    exit = shrinkVertically(SauceMotion.feedback()) + fadeOut(SauceMotion.exit()),
                ) {
                    SearchFilterContent(
                        modifier = Modifier.widthIn(max = 1350.dp),
                        summary = filterSummary,
                        onClickRemoveFilter = {
                            component.obtainEvent(StartsSearchStore.Intent.OnClickRemoveFilter)
                        },
                    )
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 1350.dp).fillMaxSize()) {
                val error = state.error
                val screenState = when {
                    state.query.isBlank() && state.filter.filterIsEmpty() -> {
                        if (state.searchHistory.isEmpty()) ScreenState.EmptyHistory else ScreenState.History(state.searchHistory)
                    }
                    state.isLoading && state.starts.isEmpty() && error == null -> ScreenState.LOADING
                    error != null && state.starts.isEmpty() -> ScreenState.Error(error)
                    else -> ScreenState.RESULTS
                }
                if (screenState == ScreenState.LOADING) {
                    // Preserve the loading branch during typing without creating a skeleton timer per key.
                    if (!state.isDebouncing || !LocalWebRendering.current) {
                        key(state.query, state.filter, state.sorted) { StartsSearchSkeletonList() }
                    }
                } else AnimatedContent(
                    targetState = screenState,
                    contentKey = { it::class },
                    transitionSpec = {
                        fadeIn(
                            animationSpec = tween(300, easing = FastOutSlowInEasing),
                        ) togetherWith fadeOut(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                        )
                    },
                    label = "screen_state_animation",
                ) { currentState ->
                    when (currentState) {
                        ScreenState.LOADING -> Unit

                        is ScreenState.Error -> currentState.error.SauceErrorScreen(
                            onClickRetry = { component.obtainEvent(StartsSearchStore.Intent.OnClickRetry) },
                        )

                        is ScreenState.History -> SearchHistoryColumn(
                            items = currentState.items,
                            onClick = { component.obtainEvent(StartsSearchStore.Intent.OnClickHistoryItem(it)) },
                            onDelete = { historyItem ->
                                component.obtainEvent(StartsSearchStore.Intent.OnDeleteHistoryItem(historyItem))
                                scope.launch {
                                    snackbar.showUndoSnackbar("Запрос удалён") {
                                        component.obtainEvent(StartsSearchStore.Intent.OnRestoreHistoryItem(historyItem))
                                    }
                                }
                            },
                        )

                        ScreenState.EmptyHistory -> SearchHistoryEmptyCard(
                            onOpenFilters = {
                                focusManager.clearFocus()
                                component.obtainEvent(StartsSearchStore.Intent.OnClickFilter)
                            },
                        )

                        ScreenState.RESULTS -> {
                            SearchResultColumn(
                                starts = state.starts,
                                isRefreshing = state.isLoading && state.starts.isNotEmpty(),
                                refreshError = state.error,
                                query = state.query,
                                hasFilters = !state.filter.filterIsEmpty(),
                                onRefresh = { component.obtainEvent(StartsSearchStore.Intent.OnClickRetry) },
                                onResetFilters = { component.obtainEvent(StartsSearchStore.Intent.OnClickRemoveFilter) },
                                onOpenFilters = {
                                    focusManager.clearFocus()
                                    component.obtainEvent(StartsSearchStore.Intent.OnClickFilter)
                                },
                                onClearQuery = { component.obtainEvent(StartsSearchStore.Intent.OnClickBrushText) },
                                onClickStart = { startItem, _ ->
                                    component.obtainEvent(
                                        StartsSearchStore.Intent.OnClickStart(startItem),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartsSearchSkeletonList() {
    SauceSkeletonGroup(
        modifier = Modifier.fillMaxSize(),
        contentDescription = "Загрузка стартов",
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 680.dp) 2 else 1
            SauceLazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(12, key = { "start-skeleton-$it" }) {
                    StartCardSkeleton()
                }
            }
        }
    }
}

private sealed interface ScreenState {
    data object LOADING : ScreenState
    data class Error(val error: SauceError) : ScreenState
    data class History(val items: List<String>) : ScreenState
    data object EmptyHistory : ScreenState
    data object RESULTS : ScreenState
}
