package com.markettwits.sportsouce.edit_profile.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.*
import com.arkivanov.decompose.router.stack.*
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsouce.edit_profile.about.di.editProfileAboutModule
import com.markettwits.sportsouce.edit_profile.about.presentation.component.EditProfileAboutComponentBase
import com.markettwits.sportsouce.edit_profile.change_password.di.changePasswordModule
import com.markettwits.sportsouce.edit_profile.change_password.presentation.screen.ChangePasswordComponent
import com.markettwits.sportsouce.edit_profile.image.di.editProfileImageModule
import com.markettwits.sportsouce.edit_profile.image.presentation.component.EditProfileImageComponentBase
import com.markettwits.sportsouce.edit_profile.info.di.editProfileInfoModule
import com.markettwits.sportsouce.edit_profile.info.presentation.component.EditProfileInfoComponentBase
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponentBase
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuOutputProvide
import com.markettwits.sportsouce.edit_profile.sign_out.di.editProfileSignOutModule
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.component.EditProfileSignOutComponentBase
import com.markettwits.sportsouce.edit_profile.social_network.di.editProfileSocialNetworkModule
import com.markettwits.sportsouce.edit_profile.social_network.presentation.component.EditProfileSocialNetworkComponentBase
import com.markettwits.sportsouce.profile.cloud.di.sportSauceNetworkProfileModule
import com.markettwits.sportsouce.edit_profile.sizes.di.profileSizesModule
import com.markettwits.sportsouce.edit_profile.sizes.presentation.component.ProfileSizesComponentBase

class RootEditProfileComponentBase(
    componentContext: ComponentContext,
    private val pop: () -> Unit,
    private val signOut: () -> Unit,
    openSocialNetworkOnStart: Boolean = false,
) : RootEditProfileComponent,
    EditProfileMenuOutputProvide, ComponentContext by componentContext {
    private val koinContext = instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }

    private val scope = koinContext.getOrCreateKoinScope(
        listOf(
            sportSauceNetworkProfileModule,
            changePasswordModule,
            editProfileSocialNetworkModule,
            editProfileInfoModule,
            editProfileImageModule,
            editProfileAboutModule,
            editProfileSignOutModule,
            profileSizesModule,
        )
    )
    private val navigation = StackNavigation<RootEditProfileComponent.ConfigStack>()

    override fun popBackStack() {
        navigation.pop()
    }
    private val slotNavigation = SlotNavigation<RootEditProfileComponent.ConfigSlot>()

    override val childSlot: Value<ChildSlot<*, RootEditProfileComponent.ChildSlot>> = childSlot(
        source = slotNavigation,
        serializer = RootEditProfileComponent.ConfigSlot.serializer(),
        handleBackButton = true,
        childFactory = ::childSlot
    )
    override val childStack: Value<ChildStack<*, RootEditProfileComponent.ChildStack>> = childStack(
        source = navigation,
        serializer = RootEditProfileComponent.ConfigStack.serializer(),
        initialConfiguration = RootEditProfileComponent.ConfigStack.EditProfileMenu,
        handleBackButton = true,
        childFactory = ::child,
    )

    init {
        if (openSocialNetworkOnStart) {
            navigation.pushNew(RootEditProfileComponent.ConfigStack.SocialNetwork)
        }
    }

    private fun childSlot(
        configStack: RootEditProfileComponent.ConfigSlot,
        componentContext: ComponentContext
    ): RootEditProfileComponent.ChildSlot = when (configStack) {
        is RootEditProfileComponent.ConfigSlot.EditProfileAbout -> RootEditProfileComponent.ChildSlot.EditProfileAbout(
            EditProfileAboutComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                pop = slotNavigation::dismiss,
            )
        )

        is RootEditProfileComponent.ConfigSlot.EditProfileImage -> RootEditProfileComponent.ChildSlot.EditProfileImage(
            EditProfileImageComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                pop = slotNavigation::dismiss
            )
        )

        RootEditProfileComponent.ConfigSlot.EditProfileSignOut -> RootEditProfileComponent.ChildSlot.EditProfileSignOut(
            EditProfileSignOutComponentBase(
                componentContext = componentContext,
                storeFactory = scope.get(),
                dismiss = {
                    slotNavigation.dismiss()
                },
                signOut = {
                    slotNavigation.dismiss()
                    signOut()
                }
            ))
    }

    private fun child(
        configStack: RootEditProfileComponent.ConfigStack,
        componentContext: ComponentContext,
    ): RootEditProfileComponent.ChildStack =
        when (configStack) {
            RootEditProfileComponent.ConfigStack.Sizes -> RootEditProfileComponent.ChildStack.Sizes(
                ProfileSizesComponentBase(componentContext, scope.get(), navigation::pop)
            )
            is RootEditProfileComponent.ConfigStack.ChangePassword -> RootEditProfileComponent.ChildStack.ChangePassword(
                ChangePasswordComponent(
                    context = componentContext,
                    pop = navigation::pop,
                    storeFactory = scope.get()
                )
            )

            is RootEditProfileComponent.ConfigStack.EditProfileMenu -> RootEditProfileComponent.ChildStack.EditProfileMenu(
                EditProfileMenuComponentComponentBase(
                    componentContext = componentContext,
                    output = ::obtainOutPut
                )
            )

            is RootEditProfileComponent.ConfigStack.SocialNetwork -> RootEditProfileComponent.ChildStack.SocialNetwork(
                EditProfileSocialNetworkComponentBase(
                    componentContext = componentContext,
                    storeFactory = scope.get(),
                    pop = navigation::pop
                )
            )

            RootEditProfileComponent.ConfigStack.EditProfileInfo -> RootEditProfileComponent.ChildStack.EditProfileInfo(
                EditProfileInfoComponentBase(
                    componentContext = componentContext,
                    storeFactory = scope.get(),
                    pop = navigation::pop
                )
            )
        }

    override fun obtainOutPut(output: EditProfileMenuComponentComponent.OutPut) {
        when (output) {
            EditProfileMenuComponentComponent.OutPut.GoSizes -> navigation.pushNew(RootEditProfileComponent.ConfigStack.Sizes)
            is EditProfileMenuComponentComponent.OutPut.GoBack -> pop()
            is EditProfileMenuComponentComponent.OutPut.GoChangePassword -> navigation.pushNew(
                RootEditProfileComponent.ConfigStack.ChangePassword
            )

            is EditProfileMenuComponentComponent.OutPut.GoSocialNetwork -> navigation.pushNew(
                RootEditProfileComponent.ConfigStack.SocialNetwork
            )

            is EditProfileMenuComponentComponent.OutPut.GoChangeProfileInfo -> navigation.pushNew(
                RootEditProfileComponent.ConfigStack.EditProfileInfo
            )

            is EditProfileMenuComponentComponent.OutPut.GoProfileAbout -> slotNavigation.activate(
                RootEditProfileComponent.ConfigSlot.EditProfileAbout
            )

            is EditProfileMenuComponentComponent.OutPut.GoProfileImage -> slotNavigation.activate(
                RootEditProfileComponent.ConfigSlot.EditProfileImage
            )

            is EditProfileMenuComponentComponent.OutPut.GoSignOut -> slotNavigation.activate(
                RootEditProfileComponent.ConfigSlot.EditProfileSignOut
            )
        }
    }
}
