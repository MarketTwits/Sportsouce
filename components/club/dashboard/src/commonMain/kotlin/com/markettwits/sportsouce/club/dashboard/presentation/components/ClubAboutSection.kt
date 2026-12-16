package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.sportsouce.club.info.presentation.components.bottomsheet.MenuBottomSheetType

@Composable
internal fun ClubAboutSection(questionCount: Int, open: (MenuBottomSheetType) -> Unit) {
    SauceListGroup(title = "О клубе") {
        item {
            SauceActionRow("Как начать", { open(MenuBottomSheetType.Plan) }, icon = Icons.Outlined.Flag)
        }
        item {
            SauceActionRow("Возможности клуба", { open(MenuBottomSheetType.ClubBonuses) }, icon = Icons.Outlined.StarOutline)
        }
        item {
            SauceActionRow("Клуб в цифрах", { open(MenuBottomSheetType.Statistics) }, icon = Icons.AutoMirrored.Filled.ShowChart)
        }
        item {
            SauceActionRow(
                title = "Вопросы и ответы",
                onClick = { open(MenuBottomSheetType.Faq) },
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                count = questionCount.takeIf { it > 0 }?.toString(),
            )
        }
    }
}
