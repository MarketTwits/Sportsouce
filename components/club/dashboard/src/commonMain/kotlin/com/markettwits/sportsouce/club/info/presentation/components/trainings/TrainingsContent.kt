package com.markettwits.sportsouce.club.info.presentation.components.trainings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.sportsouce.club.common.presentation.ClubActionButton
import com.markettwits.sportsouce.club.common.presentation.ClubActionTheme
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.common.presentation.clubAccent
import com.markettwits.sportsouce.club.common.presentation.ClubSport
import com.markettwits.sportsouce.club.common.presentation.ClubSportIcon
import com.markettwits.sportsouce.club.common.presentation.coverAlignment
import com.markettwits.sportsouce.club.common.presentation.discipline
import com.markettwits.sportsouce.club.info.domain.models.Training
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoDescription
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoHeader
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoList

@Composable
internal fun TrainingsContent(
    modifier: Modifier = Modifier,
    trainings: List<Training>,
    selectedTrainingId: Int? = null,
    onRegisterClick: (Training) -> Unit = {},
) {
    ClubInfoList(
        items = trainings,
        itemId = { it.id },
        modifier = modifier,
        selectedId = selectedTrainingId,
        emptyContent = {
            ClubNotice("Тренировок пока нет", "Расписание направлений появится здесь позже.", illustration = SauceEmptyIllustration.Calendar)
        },
    ) { training, openPhoto ->
        ClubActionTheme(training.clubAccent) {
            ClubInfoHeader(
                training.type, training.imageUrl, openPhoto,
                highlighted = training.id == selectedTrainingId,
                photoAlignment = when (val sport = training.discipline) {
                    ClubSport.Strength -> Alignment.TopCenter
                    else -> sport.coverAlignment
                },
                placeholder = { ClubSportIcon(training) },
            ) {
                if (training.imageUrl.isBlank()) ClubInfoDescription(training.htmlDescription)
            }
            if (training.imageUrl.isNotBlank()) ClubInfoDescription(training.htmlDescription)
            if (training.canRegister) {
                ClubActionButton("Записаться", { onRegisterClick(training) })
            }
        }
    }
}
