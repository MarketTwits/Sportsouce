package com.markettwits.sportsouce.profile

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsouce.notification.api.NotificationApi
import com.markettwits.sportsouce.notification.api.NotificationComponent
import com.markettwits.sportsouce.notification.api.store.NotificationStore
import com.markettwits.selfupdater.components.notification.di.notificationModule
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStoreFactory
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.component.AuthorizedProfileComponent
import com.markettwits.sportsouce.profile.authorized.root.RootAuthorizedProfileComponent
import com.markettwits.sportsouce.profile.authorized.root.RootAuthorizedProfileComponentBase
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderPaymentStatus
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderType
import com.markettwits.sportsouce.profile.registrations.presentation.detail.store.StartOrderStore
import com.markettwits.sportsouce.profile.registrations.presentation.root.RootRegistrationsComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileNavigationResetTest {
    @BeforeTest fun setMain() { Dispatchers.setMain(StandardTestDispatcher()) }
    @AfterTest fun resetMain() { Dispatchers.resetMain() }
    @Test fun resettingAuthorizedProfilePreservesItsDashboardAndDisposesThePreviousDestination() = runTest {
        withProfile { root, dashboard ->
            dashboard.component.obtainOutput(AuthorizedProfileComponent.Output.Notifications)
            val inbox = assertIs<RootAuthorizedProfileComponent.Child.Inbox>(root.childStack.value.active.instance)
            root.popToRoot()
            assertEquals(1, root.childStack.value.items.size)
            assertSame(dashboard, root.childStack.value.active.instance)
            root.popToRoot()
            assertSame(dashboard, root.childStack.value.active.instance)
            dashboard.component.obtainOutput(AuthorizedProfileComponent.Output.Notifications)
            assertNotSame(inbox.component, assertIs<RootAuthorizedProfileComponent.Child.Inbox>(root.childStack.value.active.instance).component)
        }
    }

    @Test fun registrationCardOpensItsOrderDetailsAndAllRegistrationsOpensTheList() = runTest {
        val order = StartOrderInfo(
            id = 53331, startId = 353, name = "Супер Спринт", image = "",
            dateStartPreview = "16 января 2027", dateStartCloud = "2027-01-16", promo = "",
            payment = StartOrderPaymentStatus.Free(), members = emptyList(),
            orderType = StartOrderType.Default, startTitle = "Индор триатлон", cost = "0",
        )

        withProfile { root, dashboard ->
            dashboard.component.obtainOutput(AuthorizedProfileComponent.Output.StartOrder(order))
            val registrations = assertIs<RootAuthorizedProfileComponent.Child.MyRegistries>(root.childStack.value.active.instance)
            val active = assertIs<RootRegistrationsComponent.ChildStack.Registration>(registrations.component.childStack.value.active.instance)
            assertEquals(order, active.component.state.value.startOrderInfo)

            runCurrent()
            active.component.obtainEvent(StartOrderStore.Intent.Dismiss)
            runCurrent()
            assertSame(dashboard, root.childStack.value.active.instance)

            dashboard.component.obtainOutput(AuthorizedProfileComponent.Output.AllRegistries)
            val history = assertIs<RootAuthorizedProfileComponent.Child.MyRegistries>(root.childStack.value.active.instance)
            assertIs<RootRegistrationsComponent.ChildStack.Registrations>(history.component.childStack.value.active.instance)
        }
    }

    private fun TestScope.withProfile(assertNavigation: (RootAuthorizedProfileComponent, RootAuthorizedProfileComponent.Child.AuthProfile) -> Unit) {
        val lifecycle = LifecycleRegistry()
        val dependencies = ComponentKoinContext()
        try {
            val factory = dependencies.getOrCreateKoinScope(listOf(notificationModule)).get<SelfUpdateStoreFactory>()
            val root = RootAuthorizedProfileComponentBase(DefaultComponentContext(lifecycle), factory, {}, object : NotificationApi {
                override val unreadCount = MutableStateFlow(0)
                override suspend fun refreshUnreadCount() = Unit
                override fun clear() = Unit
                override fun createComponent(context: ComponentContext, onBack: () -> Unit, onOpenStart: (Int) -> Unit) =
                    object : NotificationComponent {
                        override val state = MutableStateFlow(NotificationStore.State())
                        override val authSlot get() = error("The sign-in slot is not part of this test")
                        override fun obtainEvent(intent: NotificationStore.Intent) = Unit
                    }
            })
            val dashboard = assertIs<RootAuthorizedProfileComponent.Child.AuthProfile>(root.childStack.value.active.instance)
            assertNavigation(root, dashboard)
        } finally { lifecycle.destroy(); dependencies.onDestroy(); runCurrent() }
    }
}
