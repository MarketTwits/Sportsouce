package com.markettwits.sportsouce.profile.registrations.presentation.list.components.starts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
fun RegistrationsAbsolutelyEmpty(
    modifier: Modifier = Modifier,
    onFindRegistrations: (() -> Unit)? = null,
) {
    SauceEmptyState(
        title = "Здесь будут ваши спортивные достижения",
        description = "Уже записались на старт? Найдите свою регистрацию, чтобы добавить её в список.",
        illustration = SauceEmptyIllustration.Medal,
        primaryAction = onFindRegistrations?.let {
            SauceStateAction(
                label = "Найти мои регистрации",
                onClick = it,
            )
        },
        modifier = modifier,
    )
}
