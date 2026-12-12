package com.markettwits.sportsouce.profile.authorized.root

import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.essenty.lifecycle.doOnDestroy
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.service.api.AuthDataSource

import com.markettwits.sportsouce.notification.api.NotificationApi

import com.arkivanov.decompose.ComponentContext
import com.markettwits.sportsouce.profile.results.presentation.component.MyResultsComponentBase
import com.markettwits.sportsouce.start.presentation.result.component.StartMemberResultsComponentBase
import com.arkivanov.decompose.router.stack.*
import com.arkivanov.decompose.value.Value
import com.markettwits.getOrCreateKoinScope
import com.markettwits.sportsouce.club.root.RootClubComponentBase
import com.markettwits.sportsouce.edit_profile.root.RootEditProfileComponentBase
import com.markettwits.sportsouce.edit_profile.social_network.presentation.component.EditProfileSocialNetworkComponentBase
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.component.AuthorizedProfileComponentBase
import com.markettwits.sportsouce.profile.authorized.root.RootAuthorizedProfileComponent.Child.*
import com.markettwits.sportsouce.profile.members.member_root.component.RootMembersComponentBase
import com.markettwits.sportsouce.profile.registrations.presentation.root.RootRegistrationsComponentBase
import com.markettwits.sportsouce.settings.root.RootSettingsComponentBase
import com.markettwits.sportsouce.shop.orders.presentation.component.ShopUserOrdersComponent
import com.markettwits.sportsouce.shop.orders.presentation.component.ShopUserOrdersComponentBase
import com.markettwits.sportsouce.start.presentation.start.component.StartScreenInput
import com.markettwits.sportsouce.start.root.RootStartScreenComponentBase
import com.markettwits.sportsouce.starts.favorites.di.createStartsFavoritesComponent
import com.markettwits.sportsouce.profile.authorized.receipts.ReceiptsComponent
import com.markettwits.sportsouce.profile.authorized.receipts.ReceiptDocumentComponent
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStoreFactory

abstract class RootAuthorizedProfileComponentAbstract(
    componentContext: ComponentContext,
    private val signOut: () -> Unit,
    private val updateStoreFactory: SelfUpdateStoreFactory,
    override val notifications: NotificationApi,
) : ComponentContext by componentContext, RootAuthorizedProfileComponent {

    private val scope = getOrCreateKoinScope(
        listOf(rootProfileModule)
    )

    private val componentScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        lifecycle.doOnResume { componentScope.launch { notifications.refreshUnreadCount() } }
        lifecycle.doOnDestroy { componentScope.cancel() }
        componentScope.launch(Dispatchers.Main) {
            val auth = scope.get<AuthDataSource>()
            auth.observeUser()
                .filter { it == null }
                .catch { /* A cache read failure does not invalidate a session. */ }
                .collect {
                    if (auth.cachedUserId().exceptionOrNull() is AuthException) signOut()
                }
        }
    }

    private val navigation = StackNavigation<RootAuthorizedProfileComponent.Config>()

    override fun popBackStack() {
        navigation.pop()
    }

    override val childStack: Value<ChildStack<*, RootAuthorizedProfileComponent.Child>> =
        childStack(
            source = navigation,
            serializer = RootAuthorizedProfileComponent.Config.serializer(),
            initialConfiguration = RootAuthorizedProfileComponent.Config.AuthProfile,
            handleBackButton = true,
            childFactory = ::childStack,
        )


    override fun popToRoot() {
        navigation.popTo(0)
    }

    private fun childStack(
        config: RootAuthorizedProfileComponent.Config,
        componentContext: ComponentContext,
    ): RootAuthorizedProfileComponent.Child = when (config) {
        RootAuthorizedProfileComponent.Config.Inbox -> Inbox(
            notifications.createComponent(componentContext, onBack = { navigation.pop() }, onOpenStart = { id ->
                navigation.pushNew(RootAuthorizedProfileComponent.Config.Start(StartScreenInput.Id(id)))
            })
        )

        is RootAuthorizedProfileComponent.Config.AuthProfile -> AuthProfile(
            AuthorizedProfileComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                event = { handleAuthorizedProfileEvent(it, navigation) }
            )
        )

        RootAuthorizedProfileComponent.Config.MyResults -> MyResults(
            MyResultsComponentBase(componentContext, back = { navigation.pop() }, openStart = { id ->
                navigation.pushNew(RootAuthorizedProfileComponent.Config.Start(StartScreenInput.Id(id)))
            }, openResult = { id -> navigation.pushNew(RootAuthorizedProfileComponent.Config.ResultProtocol(id)) })
        )

        is RootAuthorizedProfileComponent.Config.ResultProtocol -> ResultProtocol(
            StartMemberResultsComponentBase(componentContext, scope.get(), scope.get(), emptyList(), config.startId,
                goBack = { navigation.pop() })
        )

        is RootAuthorizedProfileComponent.Config.MyRegistries -> MyRegistries(
            component = RootRegistrationsComponentBase(
                context = componentContext,
                pop = navigation::pop
            )
        )

        is RootAuthorizedProfileComponent.Config.Registration -> MyRegistries(
            component = RootRegistrationsComponentBase(
                context = componentContext,
                pop = navigation::pop,
                initialOrder = config.order,
            )
        )

        is RootAuthorizedProfileComponent.Config.EditProfileMenu -> EditProfileMenu(
            RootEditProfileComponentBase(
                componentContext = componentContext,
                pop = navigation::pop,
                signOut = { signOut() },
                openSocialNetworkOnStart = config.openSocialNetworkOnStart
            )
        )

        is RootAuthorizedProfileComponent.Config.SocialNetwork -> SocialNetwork(
            EditProfileSocialNetworkComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                pop = navigation::pop
            )
        )

        is RootAuthorizedProfileComponent.Config.Start -> Start(
            RootStartScreenComponentBase(
                context = componentContext,
                input = config.startInput,
                pop = navigation::pop
            )
        )


        is RootAuthorizedProfileComponent.Config.Members -> Members(
            RootMembersComponentBase(
                componentContext = componentContext,
                pop = navigation::pop
            )
        )

        is RootAuthorizedProfileComponent.Config.Settings -> Settings(
            RootSettingsComponentBase(
                componentContext = componentContext,
                pop = navigation::pop,
                updateStoreFactory = updateStoreFactory,
            )
        )

        is RootAuthorizedProfileComponent.Config.ShopUserOrders -> ShopUserOrders(
            ShopUserOrdersComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                outputs = object : ShopUserOrdersComponent.Outputs {
                    override fun goBack() {
                        navigation.pop()
                    }
                }
            )
        )

        is RootAuthorizedProfileComponent.Config.PaidReceipts -> PaidReceipts(
            ReceiptsComponent(componentContext, scope.get(), back = { navigation.pop() },
                open = { navigation.pushNew(RootAuthorizedProfileComponent.Config.Receipt(it.id)) })
        )

        is RootAuthorizedProfileComponent.Config.Receipt -> Receipt(
            ReceiptDocumentComponent(componentContext, scope.get(), config.id, back = { navigation.pop() })
        )

        is RootAuthorizedProfileComponent.Config.Club -> ClubDashboard(
            RootClubComponentBase(
                componentContext = componentContext,
                pop = navigation::pop
            )
        )

        is RootAuthorizedProfileComponent.Config.Favorites -> StartsFavorites(
            scope.createStartsFavoritesComponent(
                componentContext = componentContext,
                output = {
                    navigation.pushNew(RootAuthorizedProfileComponent.Config.Start(StartScreenInput.Item(it)))
                },
                pop = navigation::pop
            )
        )
    }
}
