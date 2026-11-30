package com.markettwits.sportsouce.root_profile

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.sportsouce.auth.flow.api.root.RootAuthFlowScreen
import com.markettwits.sportsouce.profile.authorized.root.RootAuthorizedProfileScreen
import com.markettwits.sportsouce.unauthorized.presentation.screen.UnAuthorizedProfileScreen

@Composable
fun RootProfileScreen(component: RootProfileComponent) {
    val childStack by component.childStack.subscribeAsState()
    Children(
        stack = childStack,
        animation = sauceStackAnimation(component, component::popBackStack),
    ) {
        when (val child = it.instance) {
            is RootProfileComponent.Child.AuthProfile -> RootAuthorizedProfileScreen(component = child.component)
            is RootProfileComponent.Child.UnAuthProfile -> UnAuthorizedProfileScreen(component = child.component)
            is RootProfileComponent.Child.AuthFlow -> RootAuthFlowScreen(component = child.component)
        }
    }
}
