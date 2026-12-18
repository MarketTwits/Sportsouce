package com.markettwits.sportsouce.root

import com.markettwits.sportsouce.notification.api.NotificationApi
import com.markettwits.sportsouce.notification.impl.di.userNotificationModule
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.essenty.lifecycle.doOnDestroy
import kotlinx.coroutines.*

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.stack.*
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsauce.deeplink.model.Deeplink
import com.markettwits.sportsouce.auth.service.api.CachedProfilePhoto
import com.markettwits.sportsouce.auth.service.api.authDataSourceModule
import com.markettwits.sportsouce.bottom_bar.component.component.BottomBarComponentBase
import com.markettwits.sportsouce.bottom_bar.component.component.BottomBarComponentHandle
import com.markettwits.sportsouce.bottom_bar.di.bottomBarModule
import com.markettwits.sportsouce.bottom_bar.model.BottomBarConfiguration
import com.markettwits.sportsouce.profile.upcoming.UpcomingStartsComponent
import com.markettwits.sportsouce.review.root.RootReviewComponentBase
import com.markettwits.sportsouce.root_profile.RootProfileComponentBase
import com.markettwits.sportsouce.starts.root.RootStartsComponentBase
import com.markettwits.sportsouce.starts.favorites.di.startsFavoritesModule
import com.markettwits.sportsouce.starts.favorites.domain.StartFavoritesRepository
import com.markettwits.selfupdater.components.notification.component.InAppNotificationComponentBase
import com.markettwits.selfupdater.components.notification.di.notificationModule
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStoreFactory
import com.markettwits.sportsouce.inappnotification.api.InAppNotificationRenderer

class RootComponentBase(
    componentContext: ComponentContext,
) : ComponentContext by componentContext, RootComponent {

    private val scope = instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }.getOrCreateKoinScope(
        listOf(bottomBarModule, notificationModule, userNotificationModule, authDataSourceModule, startsFavoritesModule)
    )

    override val profilePhotoUrl = scope.get<CachedProfilePhoto>().url
    override val startFavoritesRepository: StartFavoritesRepository by lazy { scope.get() }

    private val notifications: NotificationApi = scope.get()
    private val notificationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    init {
        lifecycle.doOnResume { notificationScope.launch { notifications.refreshUnreadCount() } }
        lifecycle.doOnDestroy { notificationScope.cancel() }
    }

    private val updateStoreFactory: SelfUpdateStoreFactory = scope.get()

    private val stackNavigation = StackNavigation<RootComponent.Configuration>()

    override fun popBackStack() {
        stackNavigation.navigate { stack ->
            if (stack.size <= 1 || stack.last() == RootComponent.Configuration.Review) stack
            else listOf(stack.last()) + stack.dropLast(1)
        }
    }

    private val slotNavigation = SlotNavigation<RootComponent.SlotConfiguration>()

    override val childStack: Value<ChildStack<RootComponent.Configuration, RootComponent.Child>> = childStack(
        source = stackNavigation,
        serializer = RootComponent.Configuration.serializer(),
        initialStack = { getInitialStack() },
        childFactory = ::createChild,
    )

    init {
        // Only a switch between tabs ends a visit. Sign-in and app suspension keep the same photo.
        var profile: RootComponent.Child.Profile? = null
        val subscription = childStack.subscribe { stack ->
            val active = stack.active.instance as? RootComponent.Child.Profile
            if (active == null) profile?.component?.onTabHidden()
            profile = active
        }
        lifecycle.doOnDestroy { subscription.cancel() }
    }

    private fun getInitialStack(): List<RootComponent.Configuration> {
        return listOf(RootComponent.Configuration.Review)
    }

    override val updateNotification = InAppNotificationComponentBase(
        componentContext = componentContext,
        notificationStorage = scope.get(),
        storeFactory = scope.get(),
        openFullScreen = { version ->
            stackNavigation.bringToFront(RootComponent.Configuration.Review)
            (childStack.value.active.instance as? RootComponent.Child.Review)?.component?.openUpdate(version)
        },
    )
    override val updateNotificationRenderer: InAppNotificationRenderer = scope.get()

    override val slotChild: Value<ChildSlot<*, RootComponent.Navigation>> = childSlot(
        source = slotNavigation,
        serializer = RootComponent.SlotConfiguration.serializer(),
        initialConfiguration = { RootComponent.SlotConfiguration.BottomBar },
        childFactory = ::createBottomBar
    )

    private fun createChild(
        configuration: RootComponent.Configuration,
        componentContext: ComponentContext
    ): RootComponent.Child =
        when (configuration) {
            is RootComponent.Configuration.Starts -> RootComponent.Child.Starts(
                RootStartsComponentBase(
                    componentContext = componentContext,
                    deeplink = null,
                    updateStoreFactory = updateStoreFactory,
                    notifications = notifications,
                )
            )

            is RootComponent.Configuration.Profile -> RootComponent.Child.Profile(
                RootProfileComponentBase(
                    componentContext = componentContext,
                    updateStoreFactory = updateStoreFactory,
                    notifications = notifications,
                    onSignedOut = {
                        childStack.value.items.forEach { child ->
                            (child.instance as? RootComponent.Child.MyStarts)?.component?.clearSession()
                        }
                    },
                )
            )

            is RootComponent.Configuration.Review -> RootComponent.Child.Review(
                RootReviewComponentBase(
                    context = componentContext,
                    updateStoreFactory = updateStoreFactory,
                    notifications = notifications,
                )
            )

            is RootComponent.Configuration.MyStarts -> RootComponent.Child.MyStarts(
                UpcomingStartsComponent(
                    context = componentContext,
                    notifications = notifications,
                    updateStoreFactory = updateStoreFactory,
                    openStarts = {
                        stackNavigation.bringToFront(RootComponent.Configuration.Starts) {
                            (childStack.value.active.instance as? RootComponent.Child.Starts)?.component?.popToRoot()
                        }
                    },
                )
            )
        }

    fun handleDeeplink(deeplink: Deeplink.SportSauce) {
        val targetConfiguration = when (deeplink) {
            is Deeplink.Starts.StartsList -> RootComponent.Configuration.Starts
            is Deeplink.Starts.StartDetail -> RootComponent.Configuration.Starts
            is Deeplink.News.NewsDetail -> RootComponent.Configuration.Review
            is Deeplink.Clubs.ClubsList -> RootComponent.Configuration.Review
            is Deeplink.Shop.ShopRoot -> RootComponent.Configuration.Review
            is Deeplink.Shop.ShopProduct -> RootComponent.Configuration.Review
        }

        val currentConfiguration = childStack.value.active.configuration

        if (currentConfiguration != targetConfiguration) {
            stackNavigation.navigate { stack ->
                stack.filterNot { it == targetConfiguration } + targetConfiguration
            }
        }

        when (deeplink) {
            is Deeplink.Starts -> {
                val currentChild = childStack.value.active.instance
                if (currentChild is RootComponent.Child.Starts) {
                    currentChild.component.handleDeeplink(deeplink)
                }
            }

            is Deeplink.News -> {
                val currentChild = childStack.value.active.instance
                if (currentChild is RootComponent.Child.Review) {
                    currentChild.component.handleDeeplink(deeplink)
                }
            }

            is Deeplink.Clubs -> {
                val currentChild = childStack.value.active.instance
                if (currentChild is RootComponent.Child.Review) {
                    currentChild.component.handleDeeplink(deeplink)
                }
            }

            is Deeplink.Shop -> {
                val currentChild = childStack.value.active.instance
                if (currentChild is RootComponent.Child.Review) {
                    currentChild.component.handleDeeplink(deeplink)
                }
            }
        }
    }

    private fun createBottomBar(
        configuration: RootComponent.SlotConfiguration,
        componentContext: ComponentContext
    ): RootComponent.Navigation =
        when (configuration) {
            RootComponent.SlotConfiguration.BottomBar -> RootComponent.Navigation.BottomBar(
                BottomBarComponentBase(
                    componentContext = componentContext,
                    navigationComponentHandle = object : BottomBarComponentHandle {
                        override fun navigateTo(bottomBarConfiguration: BottomBarConfiguration) {
                            val target = BottomBarConfigurationMapper.map(bottomBarConfiguration)
                            val active = childStack.value.active
                            if (active.configuration == target) {
                                when (val child = active.instance) {
                                    is RootComponent.Child.Starts -> child.component.popToRoot()
                                    is RootComponent.Child.Review -> child.component.popToRoot()
                                    is RootComponent.Child.Profile -> child.component.popToRoot()
                                    is RootComponent.Child.MyStarts -> child.component.popToRoot()
                                }
                            } else {
                                stackNavigation.bringToFront(target)
                            }
                        }

                        override fun getActiveConfiguration(observer: (BottomBarConfiguration) -> Unit) {
                            childStack.subscribe {
                                observer(
                                    BottomBarConfigurationMapper.map(it.active.configuration)
                                )
                            }
                        }
                    },
                    bottomBarStorage = scope.get(),
                )
            )
        }
}
