package com.markettwits.sportsouce.club.subscription.screen

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.club.common.presentation.ClubPhoto
import com.markettwits.sportsouce.club.common.presentation.clubSport
import com.markettwits.sportsouce.club.common.presentation.coverAlignment
import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems

/** Preserve server names for custom groups, including different levels of the same sport. */
internal fun shortClubGroupName(name: String): String = when (name.trim().lowercase()) {
    "беговые тренировки" -> "Бег"
    "лыжные тренировки" -> "Лыжи"
    "тренировка по плаванию", "тренировки по плаванию" -> "Плавание"
    else -> name
}

@Composable
internal fun ClubPlanSelector(
    groups: List<SubscriptionItems>,
    index: Int,
    onSelect: (SubscriptionItems) -> Unit,
) {
    val labels = remember(groups) {
        val short = groups.map { shortClubGroupName(it.groupName) }
        if (short.distinct().size == groups.size) short else groups.map { it.groupName }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large)) {
        ClubPhoto(
            url = groups[index].imageUrl,
            animateChanges = true,
            alignment = clubSport(groups[index].groupName).coverAlignment,
            modifier = Modifier.fillMaxWidth().height((maxWidth * .6f).coerceIn(180.dp, 280.dp)),
        ) {
            SauceSegmentedTabs(
                labels = labels, selectedIndex = index, onSelected = { onSelect(groups[it]) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(SauceSpacing.medium),
                glass = true,
            )
        }
    }
}
