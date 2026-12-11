package com.markettwits.sportsouce.settings.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.selfupdater.components.selft_update.screen.SelfUpdateScreen
import com.markettwits.sportsouce.settings.internal.change_theme.components.ChangeThemeScreen
import com.markettwits.sportsouce.settings.internal.data_cache.DataAndCacheScreen
import com.markettwits.sportsouce.settings.internal.settings_menu.screen.SettingsScreen

@Composable
fun RootSettingsScreen(component: RootSettingsComponent) {
    val childStack by component.childStack.subscribeAsState()
    val childSlot by component.childSlot.subscribeAsState()
    var themeOrigin by remember { mutableStateOf<Offset?>(null) }
    val iconInset = with(LocalDensity.current) { (SauceSpacing.small + SauceSizes.icon / 2).toPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    childSlot.child?.instance?.also { child ->
        when (child) {
            is RootSettingsComponent.SlotChild.ChangeTheme -> ChangeThemeScreen(
                component = child.component,
                originInWindow = themeOrigin,
            )
        }
    }

    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = childStack,
        animation = sauceStackAnimation(component, component::popBackStack, enabled = childSlot.child == null)
    ) {
        when (val child = it.instance) {
            is RootSettingsComponent.StackChild.SettingsMenu -> SettingsScreen(
                component = child.component,
                themeRowModifier = Modifier.onGloballyPositioned { row ->
                    val iconX = if (isRtl) row.size.width - iconInset else iconInset
                    themeOrigin = row.localToWindow(Offset(iconX, row.size.height / 2f))
                },
            )
            is RootSettingsComponent.StackChild.DataAndCache -> DataAndCacheScreen(child.settings, component::popBackStack)
            is RootSettingsComponent.StackChild.SelfUpdate -> SelfUpdateScreen(component = child.component)
        }
    }
}