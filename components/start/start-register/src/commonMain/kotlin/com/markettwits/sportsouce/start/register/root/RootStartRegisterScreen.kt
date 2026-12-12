package com.markettwits.sportsouce.start.register.root

import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.screens.AlertDialogScreen
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.sportsouce.auth.flow.api.root.RootAuthFlowScreen
import com.markettwits.sportsouce.start.register.presentation.distances.screen.StartDistancesScreen
import com.markettwits.sportsouce.start.register.presentation.registration.member.screen.RegistrationMemberScreen
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.StartRegistrationPage
import com.markettwits.sportsouce.start.register.presentation.success.RegisterSuccessScreen

@Composable
fun RootStartRegisterScreen(component: RootStartRegister) {

    val childStack by component.childStack.subscribeAsState()

    val confirmDiscard by component.confirmDiscard.subscribeAsState()
    if (confirmDiscard) {
        AlertDialogScreen(
            title = "Выйти без сохранения?",
            text = "Введённые изменения будут потеряны.",
            onDismissRequest = { component.resolveDiscard(false) },
            onClickOk = { component.resolveDiscard(true) },
        )
    }

    com.arkivanov.decompose.extensions.compose.stack.Children(
        stack = childStack,
        animation = sauceStackAnimation(component, component::popBackStack),
    ) {
        when (val child = it.instance) {
            is RootStartRegister.Child.StartRegistrationSuccess -> RegisterSuccessScreen(component = child.component)
            is RootStartRegister.Child.StartRegistrationPage -> StartRegistrationPage(component = child.component)
            is RootStartRegister.Child.RegistrationMember -> RegistrationMemberScreen(component = child.component)
            is RootStartRegister.Child.AuthFlow -> RootAuthFlowScreen(component = child.component)
            is RootStartRegister.Child.StartRegistrationDistances -> StartDistancesScreen(component = child.component)
        }
    }
}
