package com.markettwits.sportsouce.profile.authorized.authorized.presentation.screen

import androidx.compose.runtime.*
import com.markettwits.sportsouce.profile.authorized.authorized.domain.statistics
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileLoadingContent
import com.markettwits.intent.composable.rememberIntentActionByPlatform
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.component.AuthorizedProfileComponent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable.ProfileScreenContent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput


@Composable
fun AuthorizedProfileScreen(component: AuthorizedProfileComponent, unreadNotifications: Int = 0) {

    val state by component.state.collectAsState()

    val intentAction = rememberIntentActionByPlatform()

    state.user?.let { user ->
        ProfileScreenContent(
            statistics = remember(user, state.sports) { user.statistics(state.sports) },
            summary = state.summary,
            isRefreshing = state.isRefreshing,
            refreshError = state.error,
            userName = user.userInfo.name,
            userPhoneNumber = user.userInfo.phoneNumber,
            userRegistrationsCount = user.activity.userRegistry.size,
            userRegistrations = user.activity.userRegistry,
            recentStarts = state.recentStarts,
            pendingRequests = user.activity.pendingRequests,
            onRemoveRecent = { component.obtainEvent(AuthorizedProfileStore.Intent.RemoveRecent(it)) },
            onClearRecent = { component.obtainEvent(AuthorizedProfileStore.Intent.ClearRecent) },
            userImageUrl = user.userInfo.photo,
            socialNetwork = user.socialNetwork,
            onClickStarts = {
                component.obtainOutput(AuthorizedProfileComponent.Output.AllRegistries)
            },
            onClickMembers = {
                component.obtainOutput(AuthorizedProfileComponent.Output.Members)
            },
            onClickOrders = {
                component.obtainOutput(AuthorizedProfileComponent.Output.UserOrders)
            },
            onClickReceipts = {
                component.obtainOutput(AuthorizedProfileComponent.Output.PaidReceipts)
            },
            onClickEditProfile = {
                component.obtainOutput(AuthorizedProfileComponent.Output.EditProfile)
            },
            unreadNotifications = unreadNotifications,
            onClickNotifications = { component.obtainOutput(AuthorizedProfileComponent.Output.Notifications) },
            onClickResults = { component.obtainOutput(AuthorizedProfileComponent.Output.MyResults) },
            onClickFavorites = {
                component.obtainOutput(AuthorizedProfileComponent.Output.Favorites)
            },
            onClickClub = {
                component.obtainOutput(AuthorizedProfileComponent.Output.Club)
            },
            onClickSettings = {
                component.obtainOutput(AuthorizedProfileComponent.Output.Settings)
            },
            onRefresh = {
                component.obtainEvent(AuthorizedProfileStore.Intent.Retry)
            },
            onClickRegistration = { registration ->
                component.obtainOutput(
                    AuthorizedProfileComponent.Output.StartOrder(registration)
                )
            },
            onClickRecentStart = { start ->
                component.obtainOutput(
                    AuthorizedProfileComponent.Output.Start(
                        StartScreenInput.Item(start)
                    )
                )
            },
            onSocialNetworkClick = { url ->
                intentAction.openWebPage(url)
            },
            onAddSocialNetwork = {
                component.obtainOutput(AuthorizedProfileComponent.Output.SocialNetwork)
            }
        )
    }
    if (state.isLoading && state.user == null && state.error == null) {
        ProfileLoadingContent()
    }
    if (state.error != null && state.user == null) {
        state.error!!.SauceErrorScreen(onClickRetry = {
            component.obtainEvent(AuthorizedProfileStore.Intent.Retry)
        })
    }
}
