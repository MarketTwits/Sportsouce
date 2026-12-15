package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
internal fun StartsEmptyCard(page: Int, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val (title, description, illustration) = when (page) {
        1 -> Triple(
            "Ближайших стартов пока нет",
            "Здесь появятся старты, как только станут известны даты.",
            SauceEmptyIllustration.Calendar,
        )
        2 -> Triple(
            "Прошедших стартов пока нет",
            "Здесь можно будет найти завершённые соревнования.",
            SauceEmptyIllustration.Medal,
        )
        3 -> Triple(
            "Анонсов пока нет",
            "Здесь появятся первые новости о предстоящих стартах.",
            SauceEmptyIllustration.Announcement,
        )
        else -> Triple(
            "Здесь пока пусто",
            "Здесь появятся новые старты.",
            SauceEmptyIllustration.Trail,
        )
    }
    SauceEmptyState(
        modifier = modifier,
        illustration = illustration,
        title = title,
        description = description,
        primaryAction = SauceStateAction("Обновить", onRefresh, SauceButtonVariant.Primary),
    )
}
