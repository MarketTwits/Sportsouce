package com.markettwits.sportsouce.profile.members.members_list.presentation.components.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState

@Composable
fun MembersEmptyCard(modifier: Modifier = Modifier) {
    SauceEmptyState(
        modifier = modifier,
        title = "У вас ещё нет участников",
        description = "Добавьте данные близких или команды, чтобы использовать их при регистрации на старты.",
        illustration = SauceEmptyIllustration.People,
    )
}
