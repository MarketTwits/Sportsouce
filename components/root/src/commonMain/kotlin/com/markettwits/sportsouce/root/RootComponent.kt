package com.markettwits.sportsouce.root

import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.markettwits.sportsouce.bottom_bar.component.component.BottomBarComponent
import com.markettwits.sportsouce.profile.upcoming.UpcomingStartsComponent
import com.markettwits.sportsouce.review.root.RootReviewComponent
import com.markettwits.sportsouce.root_profile.RootProfileComponent
import com.markettwits.sportsouce.starts.root.RootStartsComponentBase
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import kotlinx.serialization.Serializable
import kotlinx.coroutines.flow.Flow
import com.markettwits.selfupdater.components.notification.component.InAppNotificationComponent
import com.markettwits.sportsouce.inappnotification.api.InAppNotificationRenderer

interface RootComponent : BackHandlerOwner {
    fun popBackStack()


    val updateNotification: InAppNotificationComponent
    val updateNotificationRenderer: InAppNotificationRenderer
    val profilePhotoUrl: Flow<String?>
    val startFavoritesRepository: StartFavoritesRepository

    val childStack: Value<ChildStack<Configuration, Child>>

    val slotChild: Value<ChildSlot<*, Navigation>>

    @Serializable
    sealed class Configuration {
        @Serializable
        data object Starts : Configuration()
        @Serializable
        data object Review : Configuration()
        @Serializable
        data object MyStarts : Configuration()
        @Serializable
        data object Profile : Configuration()
    }

    sealed class Child {
        data class Starts(val component: RootStartsComponentBase) : Child()
        data class Profile(val component: RootProfileComponent) : Child()
        data class Review(val component : RootReviewComponent) : Child()
        data class MyStarts(val component: UpcomingStartsComponent) : Child()
    }

    @Serializable
    sealed class SlotConfiguration {
        @Serializable
        data object BottomBar : SlotConfiguration()
    }

    sealed interface Navigation {
        data class BottomBar(val component: BottomBarComponent) : Navigation
    }
}
