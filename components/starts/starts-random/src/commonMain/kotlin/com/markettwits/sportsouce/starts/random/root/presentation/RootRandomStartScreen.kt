package com.markettwits.sportsouce.starts.random.root.presentation

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.starts.random.presentation.StartRandomScreen

@Composable
fun RootRandomStartScreen(component : RootStartRandomComponent) {
    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = component.childStack,
        animation = sauceStackAnimation(component, component::popBackStack),
    ) {
        when (val child = it.instance) {
            is RootStartRandomComponent.Child.Random -> StartRandomScreen(component = child.component)
            is RootStartRandomComponent.Child.Start -> RootStartScreen(child.component)
        }
    }
}