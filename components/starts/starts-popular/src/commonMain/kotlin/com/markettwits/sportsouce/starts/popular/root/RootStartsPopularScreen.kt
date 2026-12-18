package com.markettwits.sportsouce.starts.popular.root

import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.starts.popular.presentation.screen.PopularStartsScreen

@Composable
fun RootStartsPopularScreen(component: RootStartsPopularComponent) {
    PosterStackChildren(
        stack = component.childStack,
        owner = component,
        onBack = component::popBackStack,
        isList = { it is RootStartsPopularComponent.Child.Popular },
        isDetail = { it is RootStartsPopularComponent.Child.Start },
    ) {
        when (val child = it.instance) {
            is RootStartsPopularComponent.Child.Popular -> PopularStartsScreen(component = child.component)
            is RootStartsPopularComponent.Child.Start -> RootStartScreen(child.component)
        }
    }
}