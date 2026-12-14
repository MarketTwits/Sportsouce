package com.markettwits.sportsouce.news.news_event.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.screens.SauceLoadingScreen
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
    SauceScaffold(
        containerColor = SauceTheme.colors.background,
        topBar = { TopBarBase(title = "Новости", goBack = goBack) },
    ) { padding ->
        AdaptivePane(Modifier.fillMaxSize().padding(padding)) {
            when {
                news != null -> NewsEventContent(news = news)
                error != null -> error.rememberSauceError().SauceErrorScreen(
                    onClickRetry = { component.obtainEvent(NewsEventStore.Intent.Retry) },
                )
            }
        }
    }
}
