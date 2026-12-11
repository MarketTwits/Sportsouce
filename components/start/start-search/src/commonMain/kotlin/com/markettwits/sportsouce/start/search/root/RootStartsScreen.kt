package com.markettwits.sportsouce.start.search.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.start.search.filter.presentation.screen.StartFilterScreen
import com.markettwits.sportsouce.start.search.filter.presentation.screen.StartFilterSidePanel
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.StartsSearchScreen

@Composable
fun RootStartsSearchScreen(component: RootStartsSearchComponent) {
    val childStack by component.childStack.subscribeAsState()
    val childSlot by component.childSlot.subscribeAsState()
    val filter = (childSlot.child?.instance as? RootStartsSearchComponent.ChildSlot.Filter)?.component

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hasSidePanel = maxWidth >= SauceSizes.wideFilterBreakpoint
        if (!hasSidePanel && filter != null) StartFilterScreen(component = filter)
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxSize()) {
                Children(
                    stack = childStack,
                    animation = sauceStackAnimation(component, component::popBackStack, enabled = filter == null),
                ) {
                    when (val child = it.instance) {
                        is RootStartsSearchComponent.ChildStack.Search -> StartsSearchScreen(component = child.component)
                        is RootStartsSearchComponent.ChildStack.Start -> RootStartScreen(child.component)
                    }
                }
            }
            if (hasSidePanel && filter != null) {
                StartFilterSidePanel(component = filter, modifier = Modifier.safeDrawingPadding())
            }
        }
    }
}
