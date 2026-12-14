package com.markettwits.sportsouce.news.news_event.screen

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.SauceLoadingScreen
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.news_event.component.NewsEventComponent
import com.markettwits.sportsouce.news.news_event.components.NewsEventContent
import com.markettwits.sportsouce.news.news_event.store.NewsEventStore

@Composable
fun NewsEventScreen(component: NewsEventComponent) {
    val state by component.state.collectAsState()
    val goBack = { component.obtainEvent(NewsEventStore.Intent.Pop) }
    val news = state.news
    val error = state.error
    if (news == null && state.isLoading) {
        SauceLoadingScreen(onClickBack = goBack)
        return
    }
    val scroll = rememberScrollState()
    val coverGap = with(LocalDensity.current) { SauceSpacing.large.toPx() }
    SauceScaffold(
        containerColor = SauceTheme.colors.background,
        topBar = { TopBarBase(title = "Новости", goBack = goBack) },
        // The tint fills the expanded header. Restore the glass before the headline reaches the controls.
        topBarGlassAlpha = if (news != null && news.imageUrl.isNotBlank()) ({ scroll.value / coverGap }) else null,
    ) { padding ->
        val direction = LocalLayoutDirection.current
        val top = padding.calculateTopPadding()
        AdaptivePane(Modifier.fillMaxSize().padding(
            start = padding.calculateStartPadding(direction),
            end = padding.calculateEndPadding(direction),
            top = if (news != null) 0.dp else top,
            bottom = padding.calculateBottomPadding(),
        )) {
            when {
                news != null -> NewsEventContent(news = news, scroll = scroll, coverInset = top)
                error != null -> error.rememberSauceError().SauceErrorScreen(
                    onClickRetry = { component.obtainEvent(NewsEventStore.Intent.Retry) },
                )
            }
        }
    }
}
