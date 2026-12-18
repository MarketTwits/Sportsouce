package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.sportsouce.club.info.presentation.components.bottomsheet.MenuBottomSheetType

@Composable
internal fun ClubAboutSection(questionCount: Int, open: (MenuBottomSheetType) -> Unit) {
    SauceListGroup(title = "О клубе") {
        item {
            SauceActionRow("Как начать", { open(MenuBottomSheetType.Plan) }, icon = SauceIcons.Flag)
        }
        item {
            SauceActionRow("Возможности клуба", { open(MenuBottomSheetType.ClubBonuses) }, icon = SauceIcons.Star)
        }
        item {
            SauceActionRow("Клуб в цифрах", { open(MenuBottomSheetType.Statistics) }, icon = SauceIcons.ChartLine)
        }
        item {
            SauceActionRow(
                title = "Вопросы и ответы",
                onClick = { open(MenuBottomSheetType.Faq) },
                icon = SauceIcons.Help,
                count = questionCount.takeIf { it > 0 }?.toString(),
            )
        }
    }
}
