package com.markettwits.sportsouce.starts.root

import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import com.markettwits.sportsouce.notification.impl.presentation.screen.NotificationScreen

import com.markettwits.sportsouce.notification.impl.presentation.components.NotificationButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.extensions.compose.subscribeAsState

import androidx.compose.runtime.Composable
import com.markettwits.sportsouce.settings.root.RootSettingsScreen
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.start.search.root.RootStartsSearchScreen
import com.markettwits.sportsouce.starts.starts.presentation.screen.StartsScreen

@Composable
fun RootStartsScreen(component: RootStartsComponent) {
    val unread by component.notifications.unreadCount.collectAsState()
    PosterStackChildren(
        stack = component.configStack,
        owner = component,
        onBack = component::popBackStack,
        isList = { it is RootStartsComponent.Child.Starts },
        isDetail = { it is RootStartsComponent.Child.Start },
    ) {
        when (val child = it.instance) {
            is RootStartsComponent.Child.Start -> RootStartScreen(component = child.component)
            is RootStartsComponent.Child.Starts -> StartsScreen(component = child.component, toolbarActions = { NotificationButton(unread, component::openNotifications) })
            is RootStartsComponent.Child.Search -> RootStartsSearchScreen(component = child.component)
            is RootStartsComponent.Child.Inbox -> NotificationScreen(child.component)
            is RootStartsComponent.Child.Settings -> RootSettingsScreen(component = child.component)
        }
    }
}


@Composable
fun RootStartsComponent.canRetainFeed(): Boolean {
    val page = configStack.subscribeAsState().value.active.instance as? RootStartsComponent.Child.Starts
    return page != null && page.component.personalFilter.subscribeAsState().value.child == null
}
