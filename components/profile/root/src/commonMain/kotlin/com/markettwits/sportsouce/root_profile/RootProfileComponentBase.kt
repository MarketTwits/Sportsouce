package com.markettwits.sportsouce.root_profile

import com.markettwits.sportsouce.notification.api.NotificationApi

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.popTo
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsouce.auth.flow.api.root.RootAuthFlowComponentBase
import com.markettwits.sportsouce.profile.authorized.root.RootAuthorizedProfileComponentBase
import com.markettwits.sportsouce.unauthorized.di.unAuthorizedModule
import com.markettwits.sportsouce.unauthorized.presentation.component.UnAuthorizedProfileComponentBase
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStoreFactory

class RootProfileComponentBase(
    componentContext: ComponentContext,
    private val updateStoreFactory: SelfUpdateStoreFactory,
    private val notifications: NotificationApi,
    private val onSignedOut: () -> Unit = {},
) : ComponentContext by componentContext, RootProfileComponent {

    private val koinContext = instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }

    private val scope = koinContext.getOrCreateKoinScope(
        listOf(unAuthorizedModule)
    )
    private val navigation = StackNavigation<RootProfileComponent.Config>()

    override fun popBackStack() {
        navigation.pop()
    }

    override fun onTabHidden() {
        (childStack.value.active.instance as? RootProfileComponent.Child.UnAuthProfile)?.component?.onTabHidden()
    }

    override val childStack =
        childStack(
            source = navigation,
            serializer = RootProfileComponent.Config.serializer(),
            initialConfiguration = RootProfileComponent.Config.UnAuthProfile,
            handleBackButton = true,
            childFactory = ::child,
        )

    override fun popToRoot() {
        navigation.popTo(0) {
            (childStack.value.active.instance as? RootProfileComponent.Child.AuthProfile)?.component?.popToRoot()
        }
    }

    @OptIn(DelicateDecomposeApi::class)
    private fun child(
        config: RootProfileComponent.Config,
        componentContext: ComponentContext,
    ): RootProfileComponent.Child =
        when (config) {
            is RootProfileComponent.Config.AuthProfile -> RootProfileComponent.Child.AuthProfile(
                RootAuthorizedProfileComponentBase(
                    componentContext = componentContext,
                    updateStoreFactory = updateStoreFactory,
                    notifications = notifications,
                    signOut = {
                        notifications.clear()
                        onSignedOut()
                        navigation.replaceAll(RootProfileComponent.Config.UnAuthProfile)
                    }
                )
            )

            is RootProfileComponent.Config.UnAuthProfile -> RootProfileComponent.Child.UnAuthProfile(
                UnAuthorizedProfileComponentBase(
                    context = componentContext,
                    useCase = scope.get(),
                    welcomeRepository = scope.get(),
                    goSignIn = {
                        navigation.push(RootProfileComponent.Config.AuthFlow)
                    },
                    goAuthProfile = {
                        navigation.replaceCurrent(RootProfileComponent.Config.AuthProfile)
                    }
                )
            )

            is RootProfileComponent.Config.AuthFlow -> RootProfileComponent.Child.AuthFlow(
                RootAuthFlowComponentBase(
                    context = componentContext,
                    goProfile = { navigation.replaceAll(RootProfileComponent.Config.AuthProfile) },
                    goBack = { navigation.pop() }
                )
            )
        }
}
