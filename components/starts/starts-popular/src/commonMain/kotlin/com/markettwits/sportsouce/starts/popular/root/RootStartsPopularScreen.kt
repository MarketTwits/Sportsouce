package com.markettwits.sportsouce.starts.popular.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.starts.popular.presentation.screen.PopularStartsScreen

@Composable
fun RootStartsPopularScreen(component: RootStartsPopularComponent) {
    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = component.childStack,
        animation = sauceStackAnimation(component, component::popBackStack),
    ) {
        when (val child = it.instance) {
            is RootStartsPopularComponent.Child.Popular -> PopularStartsScreen(component = child.component)
            is RootStartsPopularComponent.Child.Start -> RootStartScreen(child.component)
        }
    }
}