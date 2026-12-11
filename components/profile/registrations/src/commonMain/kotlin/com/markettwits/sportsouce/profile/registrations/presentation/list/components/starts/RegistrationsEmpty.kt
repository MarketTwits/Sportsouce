package com.markettwits.sportsouce.profile.registrations.presentation.list.components.starts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
fun RegistrationsAbsolutelyEmpty(
    modifier: Modifier = Modifier,
    onFindRegistrations: (() -> Unit)? = null,
) {
    SauceListStateCard(
        title = "Здесь будут ваши спортивные достижения",
        description = "Участвуйте в спортивных стартах, марафонах и соревнованиях — все ваши регистрации сохранятся в истории. Найдите подходящие старты во вкладке «Старты».",
        icon = Icons.Default.EmojiEvents,
        primaryAction = onFindRegistrations?.let {
            SauceStateAction(
                label = "Найти мои регистрации",
                onClick = it,
            )
        },
        modifier = modifier,
    )
}
