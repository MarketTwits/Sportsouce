package com.markettwits.sportsouce.review.root

import com.markettwits.core_ui.items.components.navigation.PosterStackChildren
import com.markettwits.sportsouce.notification.impl.presentation.screen.NotificationScreen

import com.markettwits.sportsouce.notification.impl.presentation.components.NotificationButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

import com.markettwits.sportsouce.starts.albums.root.RootStartsAlbumsScreen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.start.presentation.album.presentation.screen.StartAlbumScreen
import com.markettwits.selfupdater.components.selft_update.screen.SelfUpdateScreen
import com.markettwits.sportsouce.club.root.RootClubScreen
import com.markettwits.sportsouce.news.news_event.screen.NewsEventScreen
import com.markettwits.sportsouce.news.root.RootNewsScreen
import com.markettwits.sportsouce.review.review.presentation.screen.ReviewScreen
import com.markettwits.sportsouce.settings.root.RootSettingsScreen
import com.markettwits.sportsouce.shop.root.RootShopCatalogScreen
import com.markettwits.sportsouce.start.root.RootStartScreen
import com.markettwits.sportsouce.start.search.root.RootStartsSearchScreen
import com.markettwits.sportsouce.starts.popular.root.RootStartsPopularScreen
import com.markettwits.sportsouce.starts.random.root.presentation.RootRandomStartScreen

@Composable
fun RootReviewScreen(component: RootReviewComponent, notification: @Composable (Modifier) -> Unit = {}) {
    val unread by component.notifications.unreadCount.collectAsState()
    PosterStackChildren(
        stack = component.childStack,
        owner = component,
        onBack = component::popBackStack,
        isList = { it is RootReviewComponent.Child.Review },
        isDetail = { it is RootReviewComponent.Child.Start },
    ) {
        when (val child = it.instance) {
            is RootReviewComponent.Child.Review -> {
                ReviewScreen(
                    component = child.component,
                    notification = notification,
                    toolbarActions = { NotificationButton(unread, component::openNotifications) })
            }

            is RootReviewComponent.Child.Start -> RootStartScreen(child.component)
            is RootReviewComponent.Child.PhotoAlbum -> StartAlbumScreen(child.component)
            is RootReviewComponent.Child.Albums -> RootStartsAlbumsScreen(child.component)
            is RootReviewComponent.Child.Search -> RootStartsSearchScreen(component = child.component)
            is RootReviewComponent.Child.Random -> RootRandomStartScreen(component = child.component)
            //is RootReviewComponent.Child.Schedule -> RootStartsScheduleScreen(component = child.component)
            is RootReviewComponent.Child.Popular -> RootStartsPopularScreen(component = child.component)
            is RootReviewComponent.Child.News -> RootNewsScreen(component = child.component)
            is RootReviewComponent.Child.NewsEvent -> NewsEventScreen(component = child.component)
            is RootReviewComponent.Child.Notification -> SelfUpdateScreen(component = child.component)
            is RootReviewComponent.Child.Inbox -> NotificationScreen(child.component)
            is RootReviewComponent.Child.Settings -> RootSettingsScreen(component = child.component)
            is RootReviewComponent.Child.Club -> RootClubScreen(component = child.component)
            is RootReviewComponent.Child.Shop -> RootShopCatalogScreen(component = child.component)
        }
    }
}
