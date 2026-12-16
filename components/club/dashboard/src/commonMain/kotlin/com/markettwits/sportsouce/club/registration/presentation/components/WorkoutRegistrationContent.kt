package com.markettwits.sportsouce.club.registration.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.text.ClickableText
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.common.presentation.ClubActionButton
import com.markettwits.sportsouce.club.common.presentation.ClubActionTheme
import com.markettwits.sportsouce.club.common.presentation.clubDirectionAccent
import com.markettwits.sportsouce.club.registration.domain.RegistrationType
import com.markettwits.sportsouce.club.registration.domain.WorkoutRegistrationForm

@Composable
fun WorkoutRegistrationContent(modifier: Modifier = Modifier, form: WorkoutRegistrationForm,
    onValueChanged: (WorkoutRegistrationForm) -> Unit, isLoading: Boolean, errorMessage: String,
    onClickRegister: () -> Unit, onPhoneClick: (String) -> Unit, onLinkClick: (String) -> Unit) {
    val accent = form.type.accent ?: when (val type = form.type) {
        is RegistrationType.Workout -> clubDirectionAccent(type.workoutName)
        is RegistrationType.Schedule -> clubDirectionAccent(type.scheduleName)
        else -> null
    }
    ClubActionTheme(accent) {
        Column(
            modifier.fillMaxWidth().imePadding().sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            Text("Оставьте контакты — мы свяжемся с вами и поможем выбрать группу.",
                style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
            WorkoutRegistrationType(registrationType = form.type)
            WorkoutRegistrationFieldsContent(form = form, onValueChanged = { if (!isLoading) onValueChanged(it) })
            if (errorMessage.isNotBlank()) Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.danger.content)
            ClubActionButton("Записаться", onClickRegister, modifier = Modifier.fillMaxWidth(), enabled = !isLoading, loading = isLoading)
            ClickableText(text = "Вы можете позвонить +7 968 22 111 22 или написать нам https://t.me/sportsoyuznsk",
                onPhoneClick = onPhoneClick, onLinkClick = onLinkClick,
                style = MaterialTheme.typography.bodySmall.copy(color = SauceTheme.colors.textSecondary))
        }
    }
}
