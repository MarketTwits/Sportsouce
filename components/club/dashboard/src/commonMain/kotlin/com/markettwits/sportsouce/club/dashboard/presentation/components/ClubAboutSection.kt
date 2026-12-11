package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup

@Composable
internal fun ClubAboutSection(
    onPlanClick: () -> Unit,
    onClubBonusesClick: () -> Unit,
    onFaqClick: () -> Unit,
    questionCount: Int,
    onStatisticsClick: (() -> Unit)?,
) {
    val rowPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    val groupPadding = PaddingValues(6.dp)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SauceListGroup(
            title = "О клубе",
            titleStyle = MaterialTheme.typography.headlineSmall,
            contentPadding = groupPadding,
            dividerStartIndent = 48.dp,
        ) {
            item { SauceActionRow("Как начать", onPlanClick, icon = Icons.Outlined.Flag, contentPadding = rowPadding) }
            item { SauceActionRow("Возможности клуба", onClubBonusesClick, icon = Icons.Outlined.StarOutline, contentPadding = rowPadding) }
            if (onStatisticsClick != null) {
                item { SauceActionRow("Клуб в цифрах", onStatisticsClick, icon = Icons.AutoMirrored.Filled.ShowChart, contentPadding = rowPadding) }
            }
        }
        SauceListGroup(contentPadding = groupPadding) {
            item {
                SauceActionRow(
                    title = "Вопросы и ответы",
                    onClick = onFaqClick,
                    subtitle = "О тренировках и записи в клуб",
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    count = questionCount.takeIf { it > 0 }?.toString(),
                    contentPadding = rowPadding,
                )
            }
        }
    }
}
