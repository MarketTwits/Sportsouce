package com.markettwits.sportsouce.profile.authorized.root

import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.sportsouce.notification.api.NotificationApi
import com.markettwits.sportsouce.notification.api.NotificationComponent

import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.markettwits.sportsouce.club.root.RootClubComponent
import com.markettwits.sportsouce.edit_profile.root.RootEditProfileComponent
import com.markettwits.sportsouce.edit_profile.social_network.presentation.component.EditProfileSocialNetworkComponent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.component.AuthorizedProfileComponent
import com.markettwits.sportsouce.profile.members.member_root.component.RootMembersComponentBase
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.sportsouce.profile.registrations.presentation.root.RootRegistrationsComponent
import com.markettwits.sportsouce.settings.root.RootSettingsComponent
import com.markettwits.sportsouce.shop.orders.presentation.component.ShopUserOrdersComponent
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.root.RootStartScreenComponentBase
import com.markettwits.sportsouce.starts.favorites.presentation.component.StartsFavoritesComponent
import kotlinx.serialization.Serializable
import com.markettwits.sportsouce.profile.results.presentation.component.MyResultsComponent
import com.markettwits.sportsouce.start.presentation.result.component.StartMemberResultsComponent
import com.markettwits.sportsouce.profile.authorized.receipts.ReceiptsComponent
import com.markettwits.sportsouce.profile.authorized.receipts.ReceiptDocumentComponent

interface RootAuthorizedProfileComponent : BackHandlerOwner {
    fun popBackStack()


    val notifications: NotificationApi
    fun popToRoot()

    val childStack: Value<ChildStack<*, Child>>

    @Serializable
    sealed class Config {
        @Serializable
        data object Inbox : Config()

        @Serializable
        data object Members : Config()

        @Serializable
        data class Start(val startInput: StartScreenInput) : Config()

        @Serializable
        data object SocialNetwork : Config()

        @Serializable
        data class EditProfileMenu(val openSocialNetworkOnStart: Boolean = false) : Config()

        @Serializable
        data object AuthProfile : Config()

        @Serializable
        data object MyRegistries : Config()

        @Serializable
        data class Registration(val order: StartOrderInfo) : Config()

        @Serializable
        data object Settings : Config()

        @Serializable
        data object ShopUserOrders : Config()

        @Serializable
        data object PaidReceipts : Config()

        @Serializable
        data class Receipt(val id: Int) : Config()

        @Serializable
        data object Club : Config()

        @Serializable
        data object Favorites : Config()

        @Serializable
        data object MyResults : Config()

        @Serializable
        data class ResultProtocol(val startId: Int) : Config()
    }


    sealed class Child {
        data class Inbox(val component: NotificationComponent) : Child()

        data class ResultProtocol(val component: StartMemberResultsComponent) : Child()

        data class MyResults(val component: MyResultsComponent) : Child()

        data class Members(val component: RootMembersComponentBase) : Child()

        data class Start(val component: RootStartScreenComponentBase) : Child()

        data class SocialNetwork(val component: EditProfileSocialNetworkComponent) : Child()

        data class AuthProfile(val component: AuthorizedProfileComponent) : Child()

        data class MyRegistries(val component: RootRegistrationsComponent) : Child()

        data class EditProfileMenu(val component: RootEditProfileComponent) : Child()

        data class Settings(val component: RootSettingsComponent) : Child()

        data class ShopUserOrders(val component : ShopUserOrdersComponent) : Child()

        data class PaidReceipts(val component: ReceiptsComponent) : Child()

        data class Receipt(val component: ReceiptDocumentComponent) : Child()

        data class ClubDashboard(val component : RootClubComponent) : Child()

        data class StartsFavorites(val component: StartsFavoritesComponent) : Child()
    }

}
