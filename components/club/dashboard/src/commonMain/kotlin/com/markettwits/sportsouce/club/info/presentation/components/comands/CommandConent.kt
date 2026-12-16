package com.markettwits.sportsouce.club.info.presentation.components.comands

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.sportsouce.club.common.presentation.ClubActionButton
import com.markettwits.sportsouce.club.common.presentation.ClubActionTheme
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.common.presentation.clubAccent
import com.markettwits.sportsouce.club.info.domain.models.Trainer
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoDescription
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoHeader
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoList

@Composable
internal fun CommandContent(
    modifier: Modifier = Modifier,
    trainers: List<Trainer>,
    selectedTrainerId: Int? = null,
    onRegisterClick: (Trainer) -> Unit = {},
) {
    ClubInfoList(
        items = trainers,
        itemId = { it.id },
        modifier = modifier,
        selectedId = selectedTrainerId,
        emptyContent = {
            ClubNotice("Тренеры пока не добавлены", "Информация появится здесь позже.", illustration = SauceEmptyIllustration.People)
        },
    ) { trainer, openPhoto ->
        ClubActionTheme(trainer.clubAccent) {
            ClubInfoHeader(
                trainer.fullName(), trainer.imageUrl, openPhoto,
                highlighted = trainer.id == selectedTrainerId, portrait = true,
            ) {
                if (trainer.kindOfSports.isNotEmpty()) {
                    Text(
                        trainer.kindOfSports.joinToString(" · "),
                        style = MaterialTheme.typography.labelLarge,
                        color = SauceTheme.colors.action,
                    )
                }
            }
            ClubInfoDescription(trainer.description)
            if (trainer.registrationEnabled) {
                ClubActionButton("Записаться", { onRegisterClick(trainer) })
            } else if (!trainer.isAcceptingRequests) {
                SauceStatusBadge("Набор временно закрыт", showIndicator = false)
            }
        }
    }
}
