package com.markettwits.sportsouce.settings.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.selfupdater.components.selft_update.screen.SelfUpdateScreen
import com.markettwits.sportsouce.settings.internal.change_theme.components.ChangeThemeScreen
import com.markettwits.sportsouce.settings.internal.data_cache.DataAndCacheScreen
import com.markettwits.sportsouce.settings.internal.settings_menu.screen.SettingsScreen

@Composable
fun RootSettingsScreen(component: RootSettingsComponent) {
    val childStack by component.childStack.subscribeAsState()
    val childSlot by component.childSlot.subscribeAsState()

    childSlot.child?.instance?.also { child ->
        when (child) {
            is RootSettingsComponent.SlotChild.ChangeTheme -> ChangeThemeScreen(
                component = child.component
            )
        }
    }

    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = childStack,
        animation = sauceStackAnimation(component, component::popBackStack, enabled = childSlot.child == null)
    ) {
        when (val child = it.instance) {
            is RootSettingsComponent.StackChild.SettingsMenu -> SettingsScreen(component = child.component)
            is RootSettingsComponent.StackChild.DataAndCache -> DataAndCacheScreen(child.settings, component::popBackStack)
            is RootSettingsComponent.StackChild.SelfUpdate -> SelfUpdateScreen(component = child.component)
        }
    }
}