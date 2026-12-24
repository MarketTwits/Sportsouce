package com.markettwits.sportsouce.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.foundation.layout.fillMaxSize
import com.markettwits.core_ui.items.seasonal.seasonalMotionInput
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.Alignment
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.selfupdater.components.notification.store.InAppNotificationStore
import com.markettwits.selfupdater.components.notification.screen.ComposableInAppNotification
import com.markettwits.sportsouce.review.root.RootReviewComponent
import com.markettwits.core_ui.items.theme.SauceMotion
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.router.slot.child
import com.arkivanov.decompose.router.stack.ChildStack
import com.markettwits.sportsouce.bottom_bar.components.BottomBarScaffold
import com.markettwits.sportsouce.profile.upcoming.UpcomingStartsScreen
import com.markettwits.sportsouce.review.root.RootReviewScreen
import com.markettwits.sportsouce.root_profile.RootProfileScreen
import com.markettwits.sportsouce.starts.root.RootStartsScreen
import com.markettwits.sportsouce.starts.favorites.presentation.components.StartCardDetailsHost

val LocalRetainFeedTab = staticCompositionLocalOf { false }

@Composable
fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val rootStack by component.childStack.subscribeAsState()
    val reviewStack = (rootStack.active.instance as? RootComponent.Child.Review)?.component?.let {
        it.childStack.subscribeAsState().value
    }
    val onReview = reviewStack?.active?.instance is RootReviewComponent.Child.Review
    val onUpdate = reviewStack?.active?.instance is RootReviewComponent.Child.Notification
    val profilePhotoUrl by component.profilePhotoUrl.collectAsState(initial = null)
    val notificationState by component.updateNotification.state.collectAsState()
    var retained by remember { mutableStateOf<InAppNotificationStore.State.ShownNotification?>(null) }
    val shown = notificationState as? InAppNotificationStore.State.ShownNotification
    SideEffect { if (shown != null) retained = shown }
    component.slotChild.child?.instance?.also {
        when (it) {
            is RootComponent.Navigation.BottomBar -> {
                val navigation by it.component.state.collectAsState()
                val tabOrder = remember(navigation.items) {
                    navigation.items.map { item -> BottomBarConfigurationMapper.map(item.bottomBarConfiguration) }
                }
                BottomBarScaffold(
                    modifier = modifier.seasonalMotionInput(),
                    component = it.component,
                    navigationVisible = !onUpdate,
                    profilePhotoUrl = profilePhotoUrl,
                    aboveNavigation = {
                        AnimatedVisibility(
                            visible = onReview && shown != null,
                            enter = expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(280, easing = SauceMotion.feedbackEasing)) +
                                slideInVertically(tween(280, easing = SauceMotion.feedbackEasing)) { it / 3 } + fadeIn(tween(220)),
                            exit = shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(220, easing = SauceMotion.feedbackEasing)) +
                                slideOutVertically(tween(220, easing = SauceMotion.feedbackEasing)) { it / 3 } + fadeOut(tween(160)),
                        ) {
                            (shown ?: retained)?.let { notice ->
                                ComposableInAppNotification(
                                    notificationRenderer = component.updateNotificationRenderer,
                                    notificationState = notice,
                                    onNotificationOpen = { value -> component.updateNotification.obtainEvent(InAppNotificationStore.Intent.OpenNotificationScreen(value)) },
                                    onNotificationHidden = { value -> component.updateNotification.obtainEvent(InAppNotificationStore.Intent.OnNotificationHidden(value)) },
                                )
                            }
                        }
                    },
                ) {
                    StartCardDetailsHost(component.startFavoritesRepository) {
                        NestedContent(component, rootStack, tabOrder, Modifier.fillMaxSize().clipToBounds())
                    }
                }
            }
        }
    }
}

@Composable
private fun NestedContent(
    component: RootComponent,
    stack: ChildStack<RootComponent.Configuration, RootComponent.Child>,
    tabOrder: List<RootComponent.Configuration>,
    modifier: Modifier,
) {
    val tabAnimation = remember(tabOrder) { rootTabAnimation<RootComponent.Child>(tabOrder) }
    Children(
        modifier = modifier,
        stack = stack,
        animation = if (LocalRetainFeedTab.current) {
            remember(component, tabOrder) { retainedTabAnimation(component, tabOrder) }
        } else sauceStackAnimation(
            component,
            component::popBackStack,
            fallbackAnimation = tabAnimation,
            enabled = stack.active.instance !is RootComponent.Child.Review,
        ),
    ) {
        when (val child = it.instance) {
            is RootComponent.Child.Starts -> RootStartsScreen(child.component)
            is RootComponent.Child.Profile -> RootProfileScreen(child.component)
            is RootComponent.Child.Review -> RootReviewScreen(child.component)
            is RootComponent.Child.MyStarts -> UpcomingStartsScreen(child.component)

        }
    }
}
