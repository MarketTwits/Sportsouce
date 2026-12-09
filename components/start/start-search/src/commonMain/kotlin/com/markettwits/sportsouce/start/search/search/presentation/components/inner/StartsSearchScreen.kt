package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarTone
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core_ui.items.screens.LoadingFullScreen
import com.markettwits.sportsouce.start.search.search.presentation.component.StartsSearchComponent
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore
import kotlinx.coroutines.launch
import com.markettwits.core_ui.items.extensions.showSauceSnackbar

@Composable
fun StartsSearchScreen(component: StartsSearchComponent) {
    val state by component.model.collectAsState()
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
            StartsSearchBarInner(
                query = state.query,
                isWithFilter = !state.filter.filterIsEmpty(),
                onQueryChanged = {
                    component.obtainEvent(StartsSearchStore.Intent.ChangeTextFiled(it))
                },
                onBrushClicked = {
                    component.obtainEvent(StartsSearchStore.Intent.OnClickBrushText)
                },
                onFilterClicked = {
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
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !state.filter.filterIsEmpty(),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(300)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(300))
            ) {
                SearchFilterContent(
                    filter = state.filter,
                    onClickPanel = {
                        component.obtainEvent(StartsSearchStore.Intent.OnClickFilter)
                    },
                    onClickRemoveFilter = {
                        component.obtainEvent(StartsSearchStore.Intent.OnClickRemoveFilter)
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val error = state.error
            val screenState = when {
                state.isLoading -> ScreenState.LOADING
                error != null -> ScreenState.Error(error)
                state.query.isEmpty() && state.filter.filterIsEmpty() -> ScreenState.HISTORY
                else -> ScreenState.RESULTS
            }
            AnimatedContent(
                targetState = screenState,
                contentKey = { it::class },
                transitionSpec = {
                    fadeIn(
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    ) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    ) togetherWith fadeOut(
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    ) + slideOutVertically(
                        targetOffsetY = { -it / 4 },
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                },
                label = "screen_state_animation"
            ) { currentState ->
                when (currentState) {
                    ScreenState.LOADING -> {
                        LoadingFullScreen()
                    }

                    is ScreenState.Error -> currentState.error.SauceErrorScreen(
                        onClickRetry = { component.obtainEvent(StartsSearchStore.Intent.OnClickRetry) },
                    )

                    ScreenState.HISTORY -> {
                        if (state.searchHistory.isNotEmpty()) {
                            SearchHistoryColumn(
                                items = state.searchHistory,
                                onClick = {
                                    component.obtainEvent(StartsSearchStore.Intent.OnClickHistoryItem(it))
                                },
                                onDelete = {
                                    component.obtainEvent(StartsSearchStore.Intent.OnDeleteHistoryItem(it))
                                }
                            )
                        } else {
                            SearchHistoryEmptyCard()
                        }
                    }

                    ScreenState.RESULTS -> {
                        SearchResultColumn(
                            starts = state.starts,
                            onClickStart = { startItem, startTitle ->
                                component.obtainEvent(
                                    StartsSearchStore.Intent.OnClickStart(startItem)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private sealed interface ScreenState {
    data object LOADING : ScreenState
    data class Error(val error: SauceError) : ScreenState
    data object HISTORY : ScreenState
    data object RESULTS : ScreenState
}
