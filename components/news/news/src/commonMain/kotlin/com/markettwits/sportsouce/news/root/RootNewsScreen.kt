package com.markettwits.sportsouce.news.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.news.news_event.screen.NewsEventScreen
import com.markettwits.sportsouce.news.news_list.screen.NewsScreen

@Composable
fun RootNewsScreen(component: RootNewsComponent) {
    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = component.childStack,
        animation = sauceStackAnimation(component, component::onBack),
    ) {
        when (val child = it.instance) {
            is RootNewsComponent.Child.News -> NewsScreen(
                component = child.component,
                onBack = component::onBack
            )
            is RootNewsComponent.Child.NewsEvent -> NewsEventScreen(child.component)
        }
    }
}
