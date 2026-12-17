package com.markettwits.sportsouce.auth.flow.api.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.*
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.di.forgotPasswordModule
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.component.ForgotPasswordComponentBase
import com.markettwits.sportsouce.auth.flow.internal.sign_in.di.signInModule
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.component.SignInScreenComponent
import com.markettwits.sportsouce.auth.flow.internal.sign_up.di.signUpModule
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.component.SignUpComponentBase


class RootAuthFlowComponentBase(
    context: ComponentContext,
    private val goProfile: () -> Unit,
    private val goBack: () -> Unit
) : RootAuthFlowComponent, ComponentContext by context {

    private val navigation = StackNavigation<RootAuthFlowComponent.Config>()

    override fun popBackStack() {
        val active = childStack.value.active.instance
        if (active is RootAuthFlowComponent.Child.SignUp) {
            active.component.obtainEvent(SignUpStore.Intent.OnClickBack)
        } else {
            navigation.pop()
        }
    }

    private fun returnToLogin(email: String?) {
        val login = childStack.value.backStack.lastOrNull()?.instance as? RootAuthFlowComponent.Child.SignIn
        if (email != null) login?.component?.obtainEvent(SignInStore.Intent.AccountCreated(email))
        navigation.pop()
    }

    private val koinContext = instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }

    private val scope = koinContext.getOrCreateKoinScope(
        listOf(signInModule, signUpModule, forgotPasswordModule)
    )

    override val childStack: Value<ChildStack<*, RootAuthFlowComponent.Child>> = childStack(
        source = navigation,
        serializer = RootAuthFlowComponent.Config.serializer(),
        handleBackButton = true,
        initialConfiguration = RootAuthFlowComponent.Config.SignIn,
        childFactory = ::child,
    )

    private fun child(
        config: RootAuthFlowComponent.Config,
        componentContext: ComponentContext,
    ): RootAuthFlowComponent.Child =
        when (config) {
            is RootAuthFlowComponent.Config.ForgotPassword -> RootAuthFlowComponent.Child.ForgotPassword(
                ForgotPasswordComponentBase(
                    initialEmail = config.email,
                    componentContext = componentContext,
                    storeFactory = scope.get(),
                    pop = navigation::pop
                )
            )

            is RootAuthFlowComponent.Config.SignIn -> RootAuthFlowComponent.Child.SignIn(
                SignInScreenComponent(
                    context = componentContext,
                    storeFactory = scope.get(),
                    toSignUp = { navigation.pushNew(RootAuthFlowComponent.Config.SignUp) },
                    toProfile = { goProfile() },
                    toBack = { goBack() },
                    toForgotPassword = {
                        navigation.pushNew(RootAuthFlowComponent.Config.ForgotPassword(it))
                    }
                )
            )

            is RootAuthFlowComponent.Config.SignUp -> RootAuthFlowComponent.Child.SignUp(
                SignUpComponentBase(
                    context = componentContext,
                    storeFactory = scope.get(),
                    registeredCredentialSaver = scope.get(),
                    pop = navigation::pop,
                    profile = { goProfile() },
                    signIn = ::returnToLogin
                )
            )
        }
}
