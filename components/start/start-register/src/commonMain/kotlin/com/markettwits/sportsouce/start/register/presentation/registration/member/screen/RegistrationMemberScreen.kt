package com.markettwits.sportsouce.start.register.presentation.registration.member.screen

import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.markettwits.core_ui.items.screens.AdaptivePane
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.sportsouce.start.register.presentation.registration.member.component.RegistrationMemberComponent
import com.markettwits.sportsouce.start.register.presentation.registration.member.components.MemberContinueButton
import com.markettwits.sportsouce.start.register.presentation.registration.member.components.MemberScreenContent
import com.markettwits.sportsouce.start.register.presentation.registration.member.components.isMemberFormValid
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isPresentInProfileMembers
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isValidEmail
import com.markettwits.sportsouce.start.register.presentation.registration.member.domain.isValidPhone
import com.markettwits.sportsouce.start.register.presentation.registration.member.store.RegistrationMemberStore

@Composable
fun RegistrationMemberScreen(
    modifier: Modifier = Modifier,
    component: RegistrationMemberComponent,
) {
    val state by component.model.collectAsState()
    val isFormValid = isMemberFormValid(
        statement = state.value,
        contactPerson = state.value.contactPerson
    )
    val isInProfile = state.value.isPresentInProfileMembers(state.members)
    val isAddToProfileEnabled =
        isFormValid && !isInProfile && !state.isAddMemberLoading
    var showRequiredErrors by rememberSaveable(state.userNumber) { mutableStateOf(false) }
    val snackBarHostState = remember { SnackbarHostState() }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AdaptivePane(fillHeight = false) {
                MemberContinueButton(
                    modifier = Modifier.navigationBarsPadding().imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = isFormValid && state.isSelectedTeamAvailable,
                    onClickContinue = { component.obtainEvent(RegistrationMemberStore.Intent.OnClickContinue) },
                    onClickDisabled = {
                        showRequiredErrors = true
                        component.obtainEvent(RegistrationMemberStore.Intent.OnClickContinue)
                    },
                )
            }
        },
        topBar = {
            TopBarWithClip(title = "Регистрация") {
                component.obtainEvent(RegistrationMemberStore.Intent.Pop)
            }
        },
        snackbarHost = { SauceSnackbarHost(snackBarHostState) }
    ) {
        MemberScreenContent(
            modifier = Modifier.padding(it).consumeWindowInsets(it),
            userNumber = state.userNumber,
            showRequiredErrors = showRequiredErrors,
            statement = state.value,
            members = state.members,
            membersLoading = state.membersLoading,
            membersError = state.membersError ?: if (!state.membersLoading && !state.isSelectedTeamAvailable)
                "Участник команды больше недоступен. Обновите список или выберите другого участника." else null,
            onRetryMembers = { component.obtainEvent(RegistrationMemberStore.Intent.RetryMembers) },
            onMemberSelected = { component.obtainEvent(RegistrationMemberStore.Intent.SelectMember(it)) },
            onValueChanged = {
                component.obtainEvent(RegistrationMemberStore.Intent.ChangeFiled(it))
            },
            isAddToProfileEnabled = isAddToProfileEnabled,
            onClickAddToProfile = {
                component.obtainEvent(RegistrationMemberStore.Intent.OnClickAddToProfile)
            },
        )
        EventEffect(
            event = state.event,
            onConsumed = {
                component.obtainEvent(RegistrationMemberStore.Intent.OnConsumedEvent)
            },
        ) {
            snackBarHostState.showSauceSnackbar(it)
        }
        if (state.isSuggestAddDialogVisible) {
            AlertDialog(
                onDismissRequest = {
                    component.obtainEvent(RegistrationMemberStore.Intent.OnDismissSuggestAddDialog)
                },
                containerColor = MaterialTheme.colorScheme.primary,
                title = {
                    Text(
                        text = "Добавить участника в профиль?",
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight)
                    )
                },
                text = {
                    Text(
                        text = "Этот участник ещё не сохранён в вашем профиле. Добавить его перед продолжением?",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    SauceButton("Добавить", fillWidth = false,
                        onClick = { component.obtainEvent(RegistrationMemberStore.Intent.OnConfirmSuggestAddDialog) })
                },
                dismissButton = {
                    SauceButton("Продолжить без добавления", fillWidth = false,
                        variant = SauceButtonVariant.Text,
                        onClick = { component.obtainEvent(RegistrationMemberStore.Intent.OnContinueWithoutAdd) })
                },
            )
        }
        if (state.isAddMemberDialogVisible) {
            val shouldRequestContacts =
                !state.addMemberEmail.trim().isValidEmail() || !state.addMemberPhone.trim().isValidPhone()
            AddMemberToProfileDialog(
                relationType = state.addMemberRelationType,
                email = state.addMemberEmail,
                phone = state.addMemberPhone,
                shouldRequestContacts = shouldRequestContacts,
                showValidation = state.isAddMemberValidationVisible,
                dialogErrorMessage = state.addMemberDialogErrorMessage,
                isLoading = state.isAddMemberLoading,
                onDismiss = {
                    component.obtainEvent(RegistrationMemberStore.Intent.OnDismissAddMemberDialog)
                },
                onRelationTypeChanged = {
                    component.obtainEvent(
                        RegistrationMemberStore.Intent.OnChangeAddMemberRelationType(it)
                    )
                },
                onEmailChanged = {
                    component.obtainEvent(RegistrationMemberStore.Intent.OnChangeAddMemberEmail(it))
                },
                onPhoneChanged = {
                    component.obtainEvent(RegistrationMemberStore.Intent.OnChangeAddMemberPhone(it))
                },
                onConfirm = {
                    component.obtainEvent(RegistrationMemberStore.Intent.OnConfirmAddMemberToProfile)
                }
            )
        }
    }
}
